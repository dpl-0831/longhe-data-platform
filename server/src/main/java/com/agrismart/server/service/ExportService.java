package com.agrismart.server.service;

import com.agrismart.server.common.ApiException;
import com.agrismart.server.common.PageResult;
import com.agrismart.server.common.Sorts;
import com.agrismart.server.dto.Requests;
import com.agrismart.server.export.ExportFileWriter;
import com.agrismart.server.export.ExportFileWriter.ExportFile;
import com.agrismart.server.model.ExportTask;
import com.agrismart.server.store.InMemoryStore;
import jakarta.annotation.PreDestroy;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.Executors;import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

@Service
public class ExportService {

    private static final Set<String> TYPES = Set.of("FARM_LEDGER", "INVENTORY", "BATCH");
    private static final Set<String> FORMATS = Set.of("XLSX", "CSV");

    private final InMemoryStore store;
    private final IdempotencyService idempotency;
    private final ExportFileWriter writer;
    private final ScheduledExecutorService scheduler = Executors.newScheduledThreadPool(2);

    public ExportService(InMemoryStore store, IdempotencyService idempotency, ExportFileWriter writer) {
        this.store = store;
        this.idempotency = idempotency;
        this.writer = writer;
    }

    public ExportTask createTask(Requests.ExportTaskCreate request, String idempotencyKey, String username) {
        return idempotency.execute("export-tasks", idempotencyKey, () -> {
            if (!TYPES.contains(request.type())) {
                throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, 42201,
                        "type 只能是 FARM_LEDGER/INVENTORY/BATCH");
            }
            if (!FORMATS.contains(request.format())) {
                throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, 42201, "format 只能是 XLSX/CSV");
            }
            validateDate(request.startDate(), "startDate");
            validateDate(request.endDate(), "endDate");
            if (request.startDate().compareTo(request.endDate()) > 0) {
                throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, 42201, "开始日期不能晚于结束日期");
            }
            long days = ChronoUnit.DAYS.between(LocalDate.parse(request.startDate()), LocalDate.parse(request.endDate()));
            if (days > 366) {
                throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, 42201, "导出时间跨度不能超过 1 年");
            }
            long active = store.exportTasks.stream()
                    .filter(t -> username.equals(t.createdBy))
                    .filter(t -> "排队中".equals(t.status) || "导出中".equals(t.status))
                    .count();
            if (active >= 3) {
                throw new ApiException(HttpStatus.TOO_MANY_REQUESTS, 42900, "同时最多 3 个导出任务，请等待现有任务完成");
            }

            Instant now = Instant.now();
            ExportTask task = new ExportTask();
            task.exportNo = store.nextNo("EXP", store.exportSeq);
            task.name = request.name().trim();
            task.type = request.type();
            task.startDate = request.startDate();
            task.endDate = request.endDate();
            task.format = request.format();
            task.filters = request.filters() == null ? new LinkedHashMap<>() : new LinkedHashMap<>(request.filters());
            task.status = "排队中";
            task.progress = 0;
            task.fileName = "";
            task.contentType = "";
            task.createdBy = username;
            task.createdAt = now.toString();
            task.completedAt = "";
            task.expiresAt = now.plus(7, ChronoUnit.DAYS).toString();
            store.exportTasks.add(0, task);
            schedule(task);
            return task;
        });
    }

    public PageResult<Map<String, Object>> listTasks(String status, String type, String sort,
                                                     int page, int size) {
        Map<String, java.util.function.Function<ExportTask, Comparable>> sortable = Map.of(
                "createdAt", t -> t.createdAt,
                "exportNo", t -> t.exportNo,
                "status", t -> t.status);
        List<Map<String, Object>> list = store.exportTasks.stream()
                .filter(t -> status == null || status.isBlank() || status.equals(t.status))
                .filter(t -> type == null || type.isBlank() || type.equals(t.type))
                .sorted(Sorts.apply(sort, sortable,
                        (a, b) -> b.createdAt.compareTo(a.createdAt)))
                .map(this::view)
                .toList();
        return PageResult.of(list, page, size);
    }

    public Map<String, Object> getTask(String exportNo) {
        return view(requireTask(exportNo));
    }

    public ExportDownload download(String exportNo) {
        ExportTask task = requireTask(exportNo);
        if (!"已完成".equals(task.status)) {
            throw new ApiException(HttpStatus.CONFLICT, 40903, "任务尚未完成，请稍后再试");
        }
        if (task.filePath == null || task.filePath.isBlank()) {
            throw new ApiException(HttpStatus.NOT_FOUND, 40401, "导出文件不存在");
        }
        try {
            if (Instant.now().isAfter(Instant.parse(task.expiresAt))) {
                throw new ApiException(HttpStatus.NOT_FOUND, 40401, "导出文件已过期，请重新导出");
            }
        } catch (DateTimeParseException ex) {
            throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, 50000, "导出文件有效期数据异常");
        }
        Path path = Path.of(task.filePath);
        if (!Files.exists(path)) {
            throw new ApiException(HttpStatus.NOT_FOUND, 40401, "导出文件不存在或已被清理");
        }
        String ext = "CSV".equals(task.format) ? "csv" : "xlsx";
        return new ExportDownload(task.exportNo + "." + ext, task.fileName, task.contentType, path);
    }

    private void schedule(ExportTask task) {
        scheduler.schedule(() -> {
            if ("排队中".equals(task.status)) {
                task.status = "导出中";
                task.progress = 30;
            }
        }, 250, TimeUnit.MILLISECONDS);
        scheduler.schedule(() -> {
            if ("导出中".equals(task.status)) {
                task.progress = 70;
            }
        }, 500, TimeUnit.MILLISECONDS);
        scheduler.schedule(() -> generate(task), 800, TimeUnit.MILLISECONDS);
    }

    private void generate(ExportTask task) {
        if (!"导出中".equals(task.status)) return;
        try {
            ExportFile file = writer.write(task);
            task.fileName = file.fileName();
            task.filePath = file.path().toString();
            task.contentType = file.contentType();
            task.progress = 100;
            task.status = "已完成";
            task.completedAt = Instant.now().toString();
        } catch (Exception ex) {
            task.status = "失败";
            task.progress = 0;
            task.error = ex.getMessage();
        }
    }

    private Map<String, Object> view(ExportTask task) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("exportNo", task.exportNo);
        map.put("name", task.name);
        map.put("type", task.type);
        map.put("startDate", task.startDate);
        map.put("endDate", task.endDate);
        map.put("format", task.format);
        map.put("filters", task.filters);
        map.put("status", task.status);
        map.put("progress", task.progress);
        map.put("fileName", task.fileName);
        map.put("contentType", task.contentType);
        map.put("createdBy", task.createdBy);
        map.put("createdAt", task.createdAt);
        map.put("completedAt", task.completedAt);
        map.put("expiresAt", task.expiresAt);
        map.put("canDownload", "已完成".equals(task.status));
        if (task.error != null) map.put("error", task.error);
        return map;
    }

    private ExportTask requireTask(String exportNo) {
        return store.exportTasks.stream()
                .filter(t -> t.exportNo.equals(exportNo))
                .findFirst()
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, 40401, "导出任务不存在"));
    }

    private void validateDate(String value, String field) {
        try {
            LocalDate.parse(value);
        } catch (DateTimeParseException ex) {
            throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, 42201,
                    field + " 必须是 yyyy-MM-dd 格式的有效日期");
        }
    }

    @PreDestroy
    public void shutdown() {
        scheduler.shutdownNow();
    }

    public record ExportDownload(String downloadName, String fileName, String contentType, Path path) {
    }
}

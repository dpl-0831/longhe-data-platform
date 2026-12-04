package com.agrismart.server.export;

import com.agrismart.server.model.Batch;
import com.agrismart.server.model.ExportTask;
import com.agrismart.server.model.InventoryRecord;
import com.agrismart.server.model.LedgerRecord;
import com.agrismart.server.store.InMemoryStore;
import jakarta.annotation.PostConstruct;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.FillPatternType;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.IndexedColors;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * 导出文件生成：CSV 使用 UTF-8 BOM，XLSX 使用 Apache POI。
 */
@Component
public class ExportFileWriter {

    private final InMemoryStore store;

    @Value("${app.export-dir:./storage/exports}")
    private String exportDir;

    private Path directory;

    public ExportFileWriter(InMemoryStore store) {
        this.store = store;
    }

    @PostConstruct
    public void init() throws IOException {
        directory = Path.of(exportDir).toAbsolutePath().normalize();
        Files.createDirectories(directory);
    }

    public ExportFile write(ExportTask task) throws IOException {
        Data data = dataset(task);
        String base = safeName(task.name);
        if ("CSV".equals(task.format)) {
            String fileName = base + ".csv";
            Path path = directory.resolve(task.exportNo + ".csv");
            Files.writeString(path, toCsv(data.headers, data.rows), StandardCharsets.UTF_8);
            return new ExportFile(fileName, path, "text/csv; charset=utf-8");
        }
        String fileName = base + ".xlsx";
        Path path = directory.resolve(task.exportNo + ".xlsx");
        writeXlsx(path, task.name, data.headers, data.rows);
        return new ExportFile(fileName, path,
                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
    }

    private Data dataset(ExportTask task) {
        if ("INVENTORY".equals(task.type)) return inventoryData(task);
        if ("BATCH".equals(task.type)) return batchData(task);
        return ledgerData(task);
    }

    private Data ledgerData(ExportTask task) {
        List<String> headers = List.of("台账编号", "计划编号", "地块", "作物", "作业类型", "作业内容",
                "执行人", "作业日期", "农资", "用量", "单位", "备注");
        String parcelId = filterValue(task, "parcelId");
        List<List<Object>> rows = new ArrayList<>();
        for (LedgerRecord r : store.ledger) {
            if (!within(r.workDate, task)) continue;
            if (parcelId != null && !parcelId.equals(r.parcelId)) continue;
            rows.add(List.of(r.recordNo, r.planNo, r.parcelName, r.crop, r.workType, r.content,
                    r.operator, r.workDate, r.material, r.quantity, r.unit, r.remark));
        }
        return new Data(headers, rows);
    }

    private Data inventoryData(ExportTask task) {
        List<String> headers = List.of("流水号", "类型", "农资编号", "农资名称", "数量", "单位",
                "批次号", "供应商/领用人", "操作人", "库存余量", "时间", "备注");
        String parcelId = filterValue(task, "parcelId");
        List<List<Object>> rows = new ArrayList<>();
        for (InventoryRecord r : store.inventoryRecords) {
            String date = r.createdAt.substring(0, 10);
            if (!within(date, task)) continue;
            if (parcelId != null && !parcelId.equals(r.parcelId)) continue;
            rows.add(List.of(r.recordNo, "IN".equals(r.type) ? "入库" : "出库", r.materialId,
                    r.materialName, r.qty, r.unit, r.batchNo == null || r.batchNo.isBlank() ? "-" : r.batchNo,
                    r.party, r.operator, r.remaining, r.createdAt, r.remark));
        }
        return new Data(headers, rows);
    }

    private Data batchData(ExportTask task) {
        List<String> headers = List.of("批次号", "产品", "地块", "采收日期", "采收数量", "单位",
                "登记人", "检测状态", "溯源码", "批次状态");
        String parcelId = filterValue(task, "parcelId");
        List<List<Object>> rows = new ArrayList<>();
        for (Batch b : store.batches) {
            if (!within(b.harvestDate, task)) continue;
            if (parcelId != null && !parcelId.equals(b.parcelId)) continue;
            var lab = store.latestLabTest(b.batchNo);
            rows.add(List.of(b.batchNo, b.product, b.parcelName, b.harvestDate, b.harvestQty,
                    b.unit, b.operator, lab == null ? "待检测" : lab.result,
                    b.traceCode == null ? "-" : b.traceCode, b.status));
        }
        return new Data(headers, rows);
    }

    private boolean within(String date, ExportTask task) {
        return date != null && date.compareTo(task.startDate) >= 0 && date.compareTo(task.endDate) <= 0;
    }

    private String filterValue(ExportTask task, String key) {
        Map<String, Object> filters = task.filters;
        Object value = filters == null ? null : filters.get(key);
        return value == null ? null : String.valueOf(value);
    }

    private String toCsv(List<String> headers, List<List<Object>> rows) {
        StringBuilder sb = new StringBuilder("\uFEFF");
        sb.append(csvLine(headers)).append("\r\n");
        for (List<Object> row : rows) {
            sb.append(csvLine(row)).append("\r\n");
        }
        return sb.toString();
    }

    private String csvLine(List<?> values) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < values.size(); i++) {
            if (i > 0) sb.append(',');
            String text = values.get(i) == null ? "" : String.valueOf(values.get(i));
            sb.append('"').append(text.replace("\"", "\"\"")).append('"');
        }
        return sb.toString();
    }

    private void writeXlsx(Path path, String sheetName, List<String> headers, List<List<Object>> rows)
            throws IOException {
        try (XSSFWorkbook workbook = new XSSFWorkbook();
             FileOutputStream out = new FileOutputStream(path.toFile())) {
            Sheet sheet = workbook.createSheet(safeSheetName(sheetName));
            CellStyle headerStyle = workbook.createCellStyle();
            Font font = workbook.createFont();
            font.setBold(true);
            headerStyle.setFont(font);
            headerStyle.setFillForegroundColor(IndexedColors.GREY_25_PERCENT.getIndex());
            headerStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);

            Row headerRow = sheet.createRow(0);
            for (int i = 0; i < headers.size(); i++) {
                Cell cell = headerRow.createCell(i);
                cell.setCellValue(headers.get(i));
                cell.setCellStyle(headerStyle);
                sheet.setColumnWidth(i, Math.min(60, headers.get(i).length() * 2 + 8) * 256);
            }
            for (int r = 0; r < rows.size(); r++) {
                Row row = sheet.createRow(r + 1);
                List<Object> values = rows.get(r);
                for (int c = 0; c < values.size(); c++) {
                    Cell cell = row.createCell(c);
                    Object value = values.get(c);
                    if (value instanceof Number number) {
                        cell.setCellValue(number.doubleValue());
                    } else {
                        cell.setCellValue(value == null ? "" : String.valueOf(value));
                    }
                }
            }
            workbook.write(out);
        }
    }

    /**
     * Excel 工作表名限制：不能包含 : \ / ? * [ ] 等字符，且最长 31 个字符。
     */
    private String safeSheetName(String name) {
        String value = name == null ? "" : name;
        value = value.replaceAll("[\\\\/:*?\"<>|\\[\\]]", "_").trim();
        while (value.startsWith("'")) {
            value = value.substring(1);
        }
        while (value.endsWith("'")) {
            value = value.substring(0, value.length() - 1);
        }
        if (value.isBlank()) {
            value = "导出数据";
        }
        return value.length() > 31 ? value.substring(0, 31) : value;
    }

    private String safeName(String name) {
        String value = name == null || name.isBlank() ? "导出数据" : name;
        value = value.replaceAll("[\\\\/:*?\"<>|]", "_").trim();
        return value.length() > 80 ? value.substring(0, 80) : value;
    }

    private record Data(List<String> headers, List<List<Object>> rows) {
    }

    public record ExportFile(String fileName, Path path, String contentType) {
    }
}

package com.agrismart.server.service;

import com.agrismart.server.common.ApiException;
import com.agrismart.server.common.PageResult;
import com.agrismart.server.common.Sorts;
import com.agrismart.server.dto.Requests;
import com.agrismart.server.model.Batch;
import com.agrismart.server.model.LabTest;
import com.agrismart.server.model.Parcel;
import com.agrismart.server.model.Staff;
import com.agrismart.server.model.TraceConfig;
import com.agrismart.server.store.InMemoryStore;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

@Service
public class TraceService {

    private final InMemoryStore store;
    private final IdempotencyService idempotency;

    public TraceService(InMemoryStore store, IdempotencyService idempotency) {
        this.store = store;
        this.idempotency = idempotency;
    }

    public PageResult<Map<String, Object>> listBatches(String status, String product, String parcelId,
                                                        String keyword, String sort, int page, int size) {
        Map<String, Function<Batch, Comparable>> sortable = Map.of(
                "harvestDate", b -> b.harvestDate,
                "createdAt", b -> b.createdAt,
                "batchNo", b -> b.batchNo,
                "status", b -> b.status);
        List<Map<String, Object>> list = store.batches.stream()
                .filter(b -> status == null || status.isBlank() || status.equals(b.status))
                .filter(b -> product == null || product.isBlank() || product.equals(b.product))
                .filter(b -> parcelId == null || parcelId.isBlank() || parcelId.equals(b.parcelId))
                .filter(b -> keyword == null || keyword.isBlank()
                        || (b.batchNo + b.product + b.parcelName).contains(keyword))
                .sorted(Sorts.apply(sort, sortable,
                        Comparator.comparing((Batch b) -> b.harvestDate).reversed()))
                .map(this::view)
                .toList();
        return PageResult.of(list, page, size);
    }

    public Batch createBatch(Requests.BatchCreate request, String idempotencyKey) {
        return idempotency.execute("batches", idempotencyKey, () -> {
            validateDate(request.harvestDate(), "harvestDate");
            if (request.harvestDate().compareTo(LocalDate.now().toString()) > 0) {
                throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, 42201, "采收日期不能晚于今天");
            }
            String batchNo = request.batchNo().trim();
            if (store.findBatch(batchNo) != null) {
                throw new ApiException(HttpStatus.CONFLICT, 40902, "批次号已存在");
            }
            Parcel parcel = store.findParcel(request.parcelId());
            if (parcel == null) {
                throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, 42201, "地块不存在");
            }
            Staff operator = store.findStaff(request.operator());
            if (operator == null) {
                throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, 42201, "登记人不存在");
            }

            Batch batch = new Batch();
            batch.batchNo = batchNo;
            batch.product = request.product().trim();
            batch.parcelId = parcel.parcelId;
            batch.parcelName = parcel.name;
            batch.harvestDate = request.harvestDate();
            batch.harvestQty = request.harvestQty();
            batch.unit = request.unit();
            batch.operator = operator.staffId;
            batch.photos = request.photos() == null ? List.of() : request.photos();
            batch.status = "待检测";
            batch.traceCode = null;
            batch.createdAt = Instant.now().toString();
            store.batches.add(0, batch);
            return batch;
        });
    }

    public Map<String, Object> getBatch(String batchNo) {
        Batch batch = requireBatch(batchNo);
        return view(batch);
    }

    public LabTest createLabTest(Requests.LabTestCreate request) {
        Batch batch = requireBatch(request.batchNo());
        validateDate(request.testDate(), "testDate");
        if (!"合格".equals(request.result()) && !"不合格".equals(request.result())) {
            throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, 42201, "检测结果只能是合格或不合格");
        }

        LabTest test = new LabTest();
        test.testNo = store.nextNo("LAB", store.labSeq);
        test.batchNo = batch.batchNo;
        test.item = request.item() == null || request.item().isBlank() ? "农残检测" : request.item();
        test.result = request.result();
        test.value = request.value() == null ? "" : request.value();
        test.standard = request.standard() == null ? "" : request.standard();
        test.agency = request.agency().trim();
        test.testDate = request.testDate();
        test.reportUrl = request.reportUrl() == null ? "" : request.reportUrl();
        store.labTests.add(0, test);

        batch.status = request.result();
        if ("不合格".equals(request.result())) {
            batch.traceCode = null;
        }
        return test;
    }

    public Map<String, Object> createTraceCode(Requests.TraceCodeCreate request) {
        Batch batch = requireBatch(request.batchNo());
        if (batch.traceCode == null) {
            if (!"合格".equals(batch.status)) {
                throw new ApiException(HttpStatus.CONFLICT, 40903, "批次检测合格后才能生成溯源码");
            }
            batch.traceCode = store.nextNo("TC", store.traceSeq);
        }
        TraceConfig config = findConfig(batch.batchNo);
        batch.status = config != null && config.published ? "已发布" : "待发布";

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("batchNo", batch.batchNo);
        result.put("traceCode", batch.traceCode);
        result.put("status", batch.status);
        return result;
    }

    public Map<String, Object> saveTraceConfig(String batchNo, Requests.TraceConfigSave request) {
        Batch batch = requireBatch(batchNo);
        TraceConfig config = findConfig(batchNo);
        if (config == null) {
            config = new TraceConfig();
            config.batchNo = batchNo;
            store.traceConfigs.add(config);
        }
        config.images = request.images() == null ? List.of() : request.images();
        config.video = request.video() == null ? "" : request.video();
        config.description = request.description().trim();
        config.company = request.company() == null || request.company().isBlank()
                ? "智慧农业综合管理平台" : request.company();
        config.published = request.published() == null || request.published();
        config.updatedAt = Instant.now().toString();

        if (batch.traceCode != null) {
            batch.status = config.published ? "已发布" : "待发布";
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("batchNo", config.batchNo);
        result.put("images", config.images);
        result.put("video", config.video);
        result.put("description", config.description);
        result.put("company", config.company);
        result.put("published", config.published);
        result.put("updatedAt", config.updatedAt);
        result.put("status", batch.status);
        result.put("traceCode", batch.traceCode);
        return result;
    }

    public Map<String, Object> h5Trace(String code) {
        Batch batch = store.batches.stream()
                .filter(b -> code.equals(b.traceCode) || code.equals(b.batchNo))
                .findFirst().orElse(null);
        TraceConfig config = batch == null ? null : findConfig(batch.batchNo);
        if (batch == null || batch.traceCode == null || config == null || !config.published) {
            throw new ApiException(HttpStatus.NOT_FOUND, 40402, "溯源码无效或尚未发布");
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("product", batch.product);
        result.put("batchNo", batch.batchNo);
        result.put("parcelName", batch.parcelName);
        result.put("harvestDate", batch.harvestDate);
        result.put("harvestQty", batch.harvestQty);
        result.put("unit", batch.unit);
        result.put("labTest", store.latestLabTest(batch.batchNo));
        Map<String, Object> traceConfig = new LinkedHashMap<>();
        traceConfig.put("images", config.images);
        traceConfig.put("video", config.video);
        traceConfig.put("description", config.description);
        result.put("traceConfig", traceConfig);
        result.put("company", config.company);
        return result;
    }

    private Map<String, Object> view(Batch batch) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("batchNo", batch.batchNo);
        map.put("product", batch.product);
        map.put("parcelId", batch.parcelId);
        map.put("parcelName", batch.parcelName);
        map.put("harvestDate", batch.harvestDate);
        map.put("harvestQty", batch.harvestQty);
        map.put("unit", batch.unit);
        map.put("operator", batch.operator);
        map.put("photos", batch.photos);
        map.put("status", batch.status);
        map.put("traceCode", batch.traceCode);
        map.put("createdAt", batch.createdAt);
        map.put("labTest", store.latestLabTest(batch.batchNo));
        map.put("traceConfig", findConfig(batch.batchNo));
        return map;
    }

    private TraceConfig findConfig(String batchNo) {
        return store.traceConfigs.stream()
                .filter(c -> c.batchNo.equals(batchNo))
                .findFirst().orElse(null);
    }

    private Batch requireBatch(String batchNo) {
        Batch batch = store.findBatch(batchNo);
        if (batch == null) {
            throw new ApiException(HttpStatus.NOT_FOUND, 40401, "采收批次不存在");
        }
        return batch;
    }

    private void validateDate(String value, String field) {
        try {
            LocalDate.parse(value);
        } catch (DateTimeParseException ex) {
            throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, 42201,
                    field + " 必须是 yyyy-MM-dd 格式的有效日期");
        }
    }
}

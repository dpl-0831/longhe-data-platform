package com.agrismart.server.controller;

import com.agrismart.server.common.ApiResponse;
import com.agrismart.server.common.PageResult;
import com.agrismart.server.dto.Requests;
import com.agrismart.server.model.Batch;
import com.agrismart.server.model.LabTest;
import com.agrismart.server.service.TraceService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/v1")
public class TraceController {

    private final TraceService service;

    public TraceController(TraceService service) {
        this.service = service;
    }

    @GetMapping("/batches")
    public ApiResponse<PageResult<Map<String, Object>>> listBatches(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String product,
            @RequestParam(required = false) String parcelId,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String sort,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size) {
        return ApiResponse.ok(service.listBatches(status, product, parcelId, keyword, sort, page, size));
    }

    @PostMapping("/batches")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<Batch> createBatch(@Valid @RequestBody Requests.BatchCreate request,
                                          @RequestHeader(value = "Idempotency-Key", required = false) String key) {
        return ApiResponse.ok(service.createBatch(request, key), "批次登记成功");
    }

    @GetMapping("/batches/{batchNo}")
    public ApiResponse<Map<String, Object>> getBatch(@PathVariable String batchNo) {
        return ApiResponse.ok(service.getBatch(batchNo));
    }

    @PostMapping("/lab-tests")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<LabTest> createLabTest(@Valid @RequestBody Requests.LabTestCreate request) {
        return ApiResponse.ok(service.createLabTest(request), "检测结果已录入");
    }

    @PostMapping("/trace-codes")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<Map<String, Object>> createTraceCode(
            @Valid @RequestBody Requests.TraceCodeCreate request) {
        return ApiResponse.ok(service.createTraceCode(request), "溯源码生成成功");
    }

    @PutMapping("/trace-config/{batchNo}")
    public ApiResponse<Map<String, Object>> saveTraceConfig(
            @PathVariable String batchNo,
            @Valid @RequestBody Requests.TraceConfigSave request) {
        return ApiResponse.ok(service.saveTraceConfig(batchNo, request), "溯源配置保存成功");
    }

    /**
     * H5 扫码查询：免登录，拦截器已排除 /api/v1/trace/**。
     */
    @GetMapping("/trace/{code}")
    public ApiResponse<Map<String, Object>> h5Trace(@PathVariable String code) {
        return ApiResponse.ok(service.h5Trace(code));
    }
}

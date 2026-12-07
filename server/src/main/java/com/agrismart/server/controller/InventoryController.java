package com.agrismart.server.controller;

import com.agrismart.server.common.ApiResponse;
import com.agrismart.server.common.PageResult;
import com.agrismart.server.dto.Requests;
import com.agrismart.server.model.InventoryRecord;
import com.agrismart.server.model.Material;
import com.agrismart.server.model.PesticideRecord;
import com.agrismart.server.service.InventoryService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1")
public class InventoryController {

    private final InventoryService service;

    public InventoryController(InventoryService service) {
        this.service = service;
    }

    @GetMapping("/materials")
    public ApiResponse<PageResult<Material>> listMaterials(
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String sort,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size) {
        return ApiResponse.ok(service.listMaterials(category, keyword, sort, page, size));
    }

    @PostMapping("/inventory-records")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<InventoryRecord> createRecord(
            @Valid @RequestBody Requests.Inventory request,
            @RequestHeader(value = "Idempotency-Key", required = false) String key) {
        InventoryRecord record = service.createRecord(request, key);
        return ApiResponse.ok(record, "IN".equalsIgnoreCase(record.type) ? "入库成功" : "出库成功");
    }

    @GetMapping("/inventory-records")
    public ApiResponse<PageResult<InventoryRecord>> listRecords(
            @RequestParam(required = false) String type,
            @RequestParam(required = false) String materialId,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate,
            @RequestParam(required = false) String sort,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size) {
        return ApiResponse.ok(service.listRecords(type, materialId, keyword, startDate, endDate, sort, page, size));
    }

    @GetMapping("/pesticide-ledger")
    public ApiResponse<PageResult<PesticideRecord>> listPesticide(
            @RequestParam(required = false) String materialId,
            @RequestParam(required = false) String parcelId,
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate,
            @RequestParam(required = false) String sort,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size) {
        return ApiResponse.ok(service.listPesticide(materialId, parcelId, startDate, endDate, sort, page, size));
    }
}

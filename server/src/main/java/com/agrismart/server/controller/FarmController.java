package com.agrismart.server.controller;

import com.agrismart.server.common.ApiResponse;
import com.agrismart.server.common.PageResult;
import com.agrismart.server.dto.Requests;
import com.agrismart.server.model.LedgerRecord;
import com.agrismart.server.model.Plan;
import com.agrismart.server.model.Staff;
import com.agrismart.server.model.Task;
import com.agrismart.server.service.FarmService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/v1")
public class FarmController {

    private final FarmService service;

    public FarmController(FarmService service) {
        this.service = service;
    }

    @GetMapping("/plans")
    public ApiResponse<PageResult<Plan>> listPlans(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String parcelId,
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate,
            @RequestParam(required = false) String sort,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size) {
        return ApiResponse.ok(service.listPlans(status, keyword, parcelId, startDate, endDate, sort, page, size));
    }

    @GetMapping("/plans/{planNo}")
    public ApiResponse<Plan> getPlan(@PathVariable String planNo) {
        return ApiResponse.ok(service.getPlan(planNo));
    }

    @PostMapping("/plans")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<Plan> createPlan(@Valid @RequestBody Requests.PlanCreate request,
                                        @RequestHeader(value = "Idempotency-Key", required = false) String key) {
        return ApiResponse.ok(service.createPlan(request, key), "创建成功");
    }

    @PutMapping("/plans/{planNo}")
    public ApiResponse<Plan> updatePlan(@PathVariable String planNo,
                                        @Valid @RequestBody Requests.PlanUpdate request) {
        return ApiResponse.ok(service.updatePlan(planNo, request), "修改成功");
    }

    @PostMapping("/plans/{planNo}/dispatch")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<Task> dispatchPlan(@PathVariable String planNo) {
        return ApiResponse.ok(service.dispatchPlan(planNo), "计划已下达");
    }

    @GetMapping("/tasks")
    public ApiResponse<PageResult<Task>> listTasks(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String workerId,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String sort,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size) {
        return ApiResponse.ok(service.listTasks(status, workerId, keyword, sort, page, size));
    }

    @PostMapping("/tasks/{taskNo}/assign")
    public ApiResponse<Task> assignTask(@PathVariable String taskNo,
                                        @Valid @RequestBody Requests.Assign request) {
        return ApiResponse.ok(service.assignTask(taskNo, request), "派发成功");
    }

    @PostMapping("/tasks/{taskNo}/complete")
    public ApiResponse<Map<String, Object>> completeTask(@PathVariable String taskNo,
                                                         @RequestBody Requests.Complete request) {
        return ApiResponse.ok(service.completeTask(taskNo, request), "工单已完成");
    }

    @GetMapping("/ledger")
    public ApiResponse<PageResult<LedgerRecord>> listLedger(
            @RequestParam(required = false) String parcelId,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate,
            @RequestParam(required = false) String sort,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size) {
        return ApiResponse.ok(service.listLedger(parcelId, keyword, startDate, endDate, sort, page, size));
    }

    @GetMapping("/staff")
    public ApiResponse<PageResult<Staff>> listStaff(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String post,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String sort,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size) {
        return ApiResponse.ok(service.listStaff(status, post, keyword, sort, page, size));
    }
}

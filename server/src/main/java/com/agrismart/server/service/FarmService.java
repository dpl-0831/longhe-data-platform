package com.agrismart.server.service;

import com.agrismart.server.common.ApiException;
import com.agrismart.server.common.PageResult;
import com.agrismart.server.common.Sorts;
import com.agrismart.server.dto.Requests;
import com.agrismart.server.model.LedgerRecord;
import com.agrismart.server.model.Parcel;
import com.agrismart.server.model.Plan;
import com.agrismart.server.model.Staff;
import com.agrismart.server.model.Task;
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
public class FarmService {

    private final InMemoryStore store;
    private final IdempotencyService idempotency;

    public FarmService(InMemoryStore store, IdempotencyService idempotency) {
        this.store = store;
        this.idempotency = idempotency;
    }

    public PageResult<Plan> listPlans(String status, String keyword, String parcelId,
                                      String startDate, String endDate, String sort, int page, int size) {
        if (startDate != null && !startDate.isBlank()) validateDate(startDate, "startDate");
        if (endDate != null && !endDate.isBlank()) validateDate(endDate, "endDate");
        validateRange(startDate, endDate);
        Map<String, Function<Plan, Comparable>> sortable = Map.of(
                "planDate", p -> p.planDate,
                "createdAt", p -> p.createdAt,
                "planNo", p -> p.planNo,
                "status", p -> p.status);
        List<Plan> list = store.plans.stream()
                .filter(p -> status == null || status.isBlank() || status.equals(p.status))
                .filter(p -> parcelId == null || parcelId.isBlank() || parcelId.equals(p.parcelId))
                .filter(p -> keyword == null || keyword.isBlank()
                        || (p.planNo + p.name).contains(keyword))
                .filter(p -> startDate == null || startDate.isBlank() || p.planDate.compareTo(startDate) >= 0)
                .filter(p -> endDate == null || endDate.isBlank() || p.planDate.compareTo(endDate) <= 0)
                .sorted(Sorts.apply(sort, sortable,
                        Comparator.comparing((Plan p) -> p.planDate).reversed()))
                .toList();
        return PageResult.of(list, page, size);
    }

    public Plan getPlan(String planNo) {
        return requirePlan(planNo);
    }

    public Plan createPlan(Requests.PlanCreate request, String idempotencyKey) {
        return idempotency.execute("plans", idempotencyKey, () -> {
            validateDate(request.planDate(), "planDate");
            Parcel parcel = requireParcel(request.parcelId());
            Staff worker = requireWorker(request.workerId());

            Plan plan = new Plan();
            plan.planNo = store.nextNo("PLAN", store.planSeq);
            plan.name = request.name().trim();
            plan.parcelId = parcel.parcelId;
            plan.parcelName = parcel.name;
            plan.planDate = request.planDate();
            plan.workerId = worker.staffId;
            plan.workerName = worker.name;
            plan.content = request.content().trim();
            plan.priority = request.priority() == null || request.priority().isBlank() ? "中" : request.priority();
            plan.status = "待执行";
            plan.remark = request.remark() == null ? "" : request.remark();
            plan.version = 1;
            plan.createdAt = Instant.now().toString();
            plan.updatedAt = plan.createdAt;
            store.plans.add(0, plan);
            return plan;
        });
    }

    public Plan updatePlan(String planNo, Requests.PlanUpdate request) {
        Plan plan = requirePlan(planNo);
        if ("已完成".equals(plan.status)) {
            throw new ApiException(HttpStatus.CONFLICT, 40903, "已完成的计划不允许修改");
        }
        if (request.version() != null && request.version() != plan.version) {
            throw new ApiException(HttpStatus.CONFLICT, 40903, "计划已被修改，请刷新后重试");
        }
        if (request.planDate() != null) validateDate(request.planDate(), "planDate");
        if (request.parcelId() != null) {
            Parcel parcel = requireParcel(request.parcelId());
            plan.parcelId = parcel.parcelId;
            plan.parcelName = parcel.name;
        }
        if (request.workerId() != null) {
            Staff worker = requireWorker(request.workerId());
            plan.workerId = worker.staffId;
            plan.workerName = worker.name;
        }
        if (request.name() != null) plan.name = request.name();
        if (request.planDate() != null) plan.planDate = request.planDate();
        if (request.content() != null) plan.content = request.content();
        if (request.priority() != null) plan.priority = request.priority();
        if (request.remark() != null) plan.remark = request.remark();
        plan.version += 1;
        plan.updatedAt = Instant.now().toString();
        return plan;
    }

    public Task dispatchPlan(String planNo) {
        Plan plan = requirePlan(planNo);
        if ("已完成".equals(plan.status)) {
            throw new ApiException(HttpStatus.CONFLICT, 40903, "已完成的计划不能再次下达");
        }
        boolean exists = store.tasks.stream()
                .anyMatch(t -> t.planNo.equals(plan.planNo) && !"已完成".equals(t.status));
        if (exists) {
            throw new ApiException(HttpStatus.CONFLICT, 40903, "该计划已下达，存在未完成工单");
        }

        Task task = new Task();
        task.taskNo = store.nextNo("TASK", store.taskSeq);
        task.planNo = plan.planNo;
        task.name = plan.name;
        task.parcelId = plan.parcelId;
        task.parcelName = plan.parcelName;
        task.workerId = plan.workerId;
        task.workerName = plan.workerName;
        task.deadline = plan.planDate;
        task.status = "待派发";
        task.completedAt = "";
        task.remark = "";
        task.createdAt = Instant.now().toString();
        store.tasks.add(0, task);

        plan.status = "执行中";
        plan.updatedAt = Instant.now().toString();
        return task;
    }

    public PageResult<Task> listTasks(String status, String workerId, String keyword, String sort,
                                      int page, int size) {
        Map<String, Function<Task, Comparable>> sortable = Map.of(
                "createdAt", t -> t.createdAt,
                "deadline", t -> t.deadline,
                "taskNo", t -> t.taskNo,
                "status", t -> t.status);
        List<Task> list = store.tasks.stream()
                .filter(t -> status == null || status.isBlank() || status.equals(t.status))
                .filter(t -> workerId == null || workerId.isBlank() || workerId.equals(t.workerId))
                .filter(t -> keyword == null || keyword.isBlank()
                        || (t.taskNo + t.name).contains(keyword))
                .sorted(Sorts.apply(sort, sortable,
                        Comparator.comparing((Task t) -> t.createdAt).reversed()))
                .toList();
        return PageResult.of(list, page, size);
    }

    public Task assignTask(String taskNo, Requests.Assign request) {
        Task task = requireTask(taskNo);
        if ("已完成".equals(task.status)) {
            throw new ApiException(HttpStatus.CONFLICT, 40903, "已完成的工单不能改派");
        }
        Staff worker = requireWorker(request.workerId());
        if (request.deadline() != null && !request.deadline().isBlank()) {
            validateDate(request.deadline(), "deadline");
            task.deadline = request.deadline();
        }
        task.workerId = worker.staffId;
        task.workerName = worker.name;
        task.status = "已派发";
        if (request.remark() != null) task.remark = request.remark();
        return task;
    }

    public Map<String, Object> completeTask(String taskNo, Requests.Complete request) {
        Task task = requireTask(taskNo);
        if ("已完成".equals(task.status)) {
            throw new ApiException(HttpStatus.CONFLICT, 40903, "工单已完成，请勿重复提交");
        }
        double quantity = request.quantity() == null ? 0 : request.quantity();
        if (!Double.isFinite(quantity) || quantity < 0) {
            throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, 42201, "quantity 必须是非负数字");
        }

        String now = Instant.now().toString();
        task.status = "已完成";
        task.completedAt = now;
        if (request.remark() != null) task.remark = request.remark();

        Plan plan = store.plans.stream().filter(p -> p.planNo.equals(task.planNo)).findFirst().orElse(null);
        Parcel parcel = store.findParcel(task.parcelId);
        LedgerRecord record = new LedgerRecord();
        record.recordNo = store.nextNo("LEDGER", store.ledgerSeq);
        record.planNo = task.planNo;
        record.taskNo = task.taskNo;
        record.parcelId = task.parcelId;
        record.parcelName = task.parcelName;
        record.crop = parcel == null ? "" : parcel.crop;
        record.workType = request.workType() == null || request.workType().isBlank() ? "农事作业" : request.workType();
        record.content = request.content() != null ? request.content()
                : (plan != null ? plan.content : task.name);
        record.operator = task.workerName;
        record.workDate = LocalDate.now().toString();
        record.material = request.material() == null ? "" : request.material();
        record.quantity = quantity;
        record.unit = request.unit() == null ? "" : request.unit();
        record.remark = request.remark() == null ? "" : request.remark();
        record.photos = request.photos() == null ? List.of() : request.photos();
        store.ledger.add(0, record);

        if (plan != null) {
            boolean unfinished = store.tasks.stream()
                    .anyMatch(t -> t.planNo.equals(plan.planNo) && !"已完成".equals(t.status));
            if (!unfinished) {
                plan.status = "已完成";
                plan.updatedAt = now;
            }
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("task", task);
        result.put("ledgerRecord", record);
        return result;
    }

    public PageResult<LedgerRecord> listLedger(String parcelId, String keyword, String startDate,
                                               String endDate, String sort, int page, int size) {
        if (startDate != null && !startDate.isBlank()) validateDate(startDate, "startDate");
        if (endDate != null && !endDate.isBlank()) validateDate(endDate, "endDate");
        validateRange(startDate, endDate);
        Map<String, Function<LedgerRecord, Comparable>> sortable = Map.of(
                "workDate", r -> r.workDate,
                "recordNo", r -> r.recordNo,
                "operator", r -> r.operator);
        List<LedgerRecord> list = store.ledger.stream()
                .filter(r -> parcelId == null || parcelId.isBlank() || parcelId.equals(r.parcelId))
                .filter(r -> keyword == null || keyword.isBlank()
                        || (r.recordNo + r.parcelName + r.content).contains(keyword))
                .filter(r -> startDate == null || startDate.isBlank() || r.workDate.compareTo(startDate) >= 0)
                .filter(r -> endDate == null || endDate.isBlank() || r.workDate.compareTo(endDate) <= 0)
                .sorted(Sorts.apply(sort, sortable,
                        Comparator.comparing((LedgerRecord r) -> r.workDate).reversed()))
                .toList();
        return PageResult.of(list, page, size);
    }

    public PageResult<Staff> listStaff(String status, String post, String keyword, String sort,
                                       int page, int size) {
        Map<String, Function<Staff, Comparable>> sortable = Map.of(
                "staffId", s -> s.staffId,
                "name", s -> s.name,
                "status", s -> s.status,
                "post", s -> s.post);
        List<Staff> list = store.staff.stream()
                .filter(s -> status == null || status.isBlank() || status.equals(s.status))
                .filter(s -> post == null || post.isBlank() || post.equals(s.post))
                .filter(s -> keyword == null || keyword.isBlank()
                        || (s.staffId + s.name).contains(keyword))
                .sorted(Sorts.apply(sort, sortable, Comparator.comparing(s -> s.staffId)))
                .toList();
        return PageResult.of(list, page, size);
    }

    private Plan requirePlan(String planNo) {
        return store.plans.stream().filter(p -> p.planNo.equals(planNo)).findFirst()
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, 40401, "农事计划不存在"));
    }

    private Task requireTask(String taskNo) {
        return store.tasks.stream().filter(t -> t.taskNo.equals(taskNo)).findFirst()
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, 40401, "农事工单不存在"));
    }

    private Parcel requireParcel(String parcelId) {
        Parcel parcel = store.findParcel(parcelId);
        if (parcel == null) {
            throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, 42201, "地块不存在");
        }
        return parcel;
    }

    private Staff requireWorker(String staffId) {
        Staff worker = store.findStaff(staffId);
        if (worker == null || !"在职".equals(worker.status)) {
            throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, 42201, "执行人不存在或已离职");
        }
        return worker;
    }

    private void validateDate(String value, String field) {
        try {
            LocalDate.parse(value);
        } catch (DateTimeParseException ex) {
            throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, 42201,
                    field + " 必须是 yyyy-MM-dd 格式的有效日期");
        }
    }

    private void validateRange(String startDate, String endDate) {
        if (startDate != null && !startDate.isBlank()
                && endDate != null && !endDate.isBlank()
                && startDate.compareTo(endDate) > 0) {
            throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, 42201, "开始日期不能晚于结束日期");
        }
    }
}

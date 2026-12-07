package com.agrismart.server.service;

import com.agrismart.server.common.ApiException;
import com.agrismart.server.common.PageResult;
import com.agrismart.server.common.Sorts;
import com.agrismart.server.dto.Requests;
import com.agrismart.server.model.InventoryRecord;
import com.agrismart.server.model.Material;
import com.agrismart.server.model.Parcel;
import com.agrismart.server.model.PesticideRecord;
import com.agrismart.server.store.InMemoryStore;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

@Service
public class InventoryService {

    private final InMemoryStore store;
    private final IdempotencyService idempotency;

    public InventoryService(InMemoryStore store, IdempotencyService idempotency) {
        this.store = store;
        this.idempotency = idempotency;
    }

    public PageResult<Material> listMaterials(String category, String keyword, String sort,
                                              int page, int size) {
        Map<String, Function<Material, Comparable>> sortable = Map.of(
                "materialId", m -> m.materialId,
                "name", m -> m.name,
                "stock", m -> m.stock,
                "category", m -> m.category);
        List<Material> list = store.materials.stream()
                .filter(m -> category == null || category.isBlank() || category.equals(m.category))
                .filter(m -> keyword == null || keyword.isBlank()
                        || (m.materialId + m.name).contains(keyword))
                .sorted(Sorts.apply(sort, sortable, Comparator.comparing(m -> m.materialId)))
                .toList();
        return PageResult.of(list, page, size);
    }

    public synchronized InventoryRecord createRecord(Requests.Inventory request, String idempotencyKey) {
        return idempotency.execute("inventory", idempotencyKey, () -> {
            String type = request.type().toUpperCase();
            if (!"IN".equals(type) && !"OUT".equals(type)) {
                throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, 42201, "type 只能是 IN 或 OUT");
            }
            Material material = store.findMaterial(request.materialId());
            if (material == null) {
                throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, 42201, "农资不存在");
            }
            double qty = request.qty();
            if (!Double.isFinite(qty) || qty <= 0) {
                throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, 42201, "数量必须大于 0");
            }
            if (!material.unit.equals(request.unit())) {
                throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, 42201,
                        "单位必须为 " + material.unit);
            }
            if ("IN".equals(type) && (request.batchNo() == null || request.batchNo().isBlank())) {
                throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, 42201, "入库必须填写农资批次号");
            }

            Parcel parcel = null;
            if (request.parcelId() != null && !request.parcelId().isBlank()) {
                parcel = store.findParcel(request.parcelId());
                if (parcel == null) {
                    throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, 42201, "地块不存在");
                }
            }

            if ("OUT".equals(type)) {
                if (material.stock < qty) {
                    throw new ApiException(HttpStatus.CONFLICT, 40901,
                            "库存不足，当前可用库存 " + material.stock + material.unit);
                }
                material.stock -= qty;
            } else {
                material.stock += qty;
            }

            String now = Instant.now().toString();
            InventoryRecord record = new InventoryRecord();
            record.recordNo = store.nextNo("INV", store.inventorySeq);
            record.type = type;
            record.materialId = material.materialId;
            record.materialName = material.name;
            record.qty = qty;
            record.unit = material.unit;
            record.batchNo = "IN".equals(type) ? request.batchNo().trim() : "";
            record.party = request.party().trim();
            record.operator = "演示用户";
            record.remaining = material.stock;
            record.parcelId = parcel == null ? "" : parcel.parcelId;
            record.remark = request.remark() == null ? "" : request.remark();
            record.createdAt = now;
            store.inventoryRecords.add(0, record);

            if ("OUT".equals(type) && "农药".equals(material.category)) {
                PesticideRecord pr = new PesticideRecord();
                pr.recordNo = store.nextNo("PEST", store.pesticideSeq);
                pr.materialId = material.materialId;
                pr.materialName = material.name;
                pr.parcelId = parcel == null ? "" : parcel.parcelId;
                pr.parcelName = parcel == null ? "未指定地块" : parcel.name;
                pr.crop = parcel == null ? "" : parcel.crop;
                pr.qty = qty;
                pr.unit = material.unit;
                pr.operator = record.operator;
                pr.useDate = LocalDate.now().toString();
                pr.safeInterval = material.safeInterval == null ? 7 : material.safeInterval;
                pr.remark = record.remark;
                store.pesticideLedger.add(0, pr);
            }
            return record;
        });
    }

    public PageResult<InventoryRecord> listRecords(String type, String materialId, String keyword,
                                                    String startDate, String endDate, String sort,
                                                    int page, int size) {
        if (startDate != null && !startDate.isBlank()) validateDate(startDate, "startDate");
        if (endDate != null && !endDate.isBlank()) validateDate(endDate, "endDate");
        validateRange(startDate, endDate);
        String normalizedType = type == null ? null : type.toUpperCase();
        Map<String, Function<InventoryRecord, Comparable>> sortable = Map.of(
                "createdAt", r -> r.createdAt,
                "recordNo", r -> r.recordNo,
                "qty", r -> r.qty,
                "type", r -> r.type);
        List<InventoryRecord> list = store.inventoryRecords.stream()
                .filter(r -> normalizedType == null || normalizedType.isBlank() || normalizedType.equals(r.type))
                .filter(r -> materialId == null || materialId.isBlank() || materialId.equals(r.materialId))
                .filter(r -> keyword == null || keyword.isBlank()
                        || (r.recordNo + r.materialName + r.party).contains(keyword))
                .filter(r -> startDate == null || startDate.isBlank()
                        || r.createdAt.substring(0, 10).compareTo(startDate) >= 0)
                .filter(r -> endDate == null || endDate.isBlank()
                        || r.createdAt.substring(0, 10).compareTo(endDate) <= 0)
                .sorted(Sorts.apply(sort, sortable,
                        Comparator.comparing((InventoryRecord r) -> r.createdAt).reversed()))
                .toList();
        return PageResult.of(list, page, size);
    }

    public PageResult<PesticideRecord> listPesticide(String materialId, String parcelId,
                                                      String startDate, String endDate, String sort,
                                                      int page, int size) {
        if (startDate != null && !startDate.isBlank()) validateDate(startDate, "startDate");
        if (endDate != null && !endDate.isBlank()) validateDate(endDate, "endDate");
        validateRange(startDate, endDate);
        Map<String, Function<PesticideRecord, Comparable>> sortable = Map.of(
                "useDate", r -> r.useDate,
                "recordNo", r -> r.recordNo,
                "qty", r -> r.qty);
        List<PesticideRecord> list = store.pesticideLedger.stream()
                .filter(r -> materialId == null || materialId.isBlank() || materialId.equals(r.materialId))
                .filter(r -> parcelId == null || parcelId.isBlank() || parcelId.equals(r.parcelId))
                .filter(r -> startDate == null || startDate.isBlank() || r.useDate.compareTo(startDate) >= 0)
                .filter(r -> endDate == null || endDate.isBlank() || r.useDate.compareTo(endDate) <= 0)
                .sorted(Sorts.apply(sort, sortable,
                        Comparator.comparing((PesticideRecord r) -> r.useDate).reversed()))
                .toList();
        return PageResult.of(list, page, size);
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

package com.agrismart.server.store;

import com.agrismart.server.model.*;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * 内存数据源（演示用）。重启后恢复种子数据。
 * 接入正式数据库时，保持字段结构，将这里替换为 Repository/Mapper。
 */
@Component
public class InMemoryStore {

    public final List<Parcel> parcels = new CopyOnWriteArrayList<>();
    public final List<Staff> staff = new CopyOnWriteArrayList<>();
    public final List<Plan> plans = new CopyOnWriteArrayList<>();
    public final List<Task> tasks = new CopyOnWriteArrayList<>();
    public final List<LedgerRecord> ledger = new CopyOnWriteArrayList<>();
    public final List<Material> materials = new CopyOnWriteArrayList<>();
    public final List<InventoryRecord> inventoryRecords = new CopyOnWriteArrayList<>();
    public final List<PesticideRecord> pesticideLedger = new CopyOnWriteArrayList<>();
    public final List<Batch> batches = new CopyOnWriteArrayList<>();
    public final List<LabTest> labTests = new CopyOnWriteArrayList<>();
    public final List<TraceConfig> traceConfigs = new CopyOnWriteArrayList<>();
    public final List<ExportTask> exportTasks = new CopyOnWriteArrayList<>();

    public final AtomicInteger planSeq = new AtomicInteger(3);
    public final AtomicInteger taskSeq = new AtomicInteger(2);
    public final AtomicInteger ledgerSeq = new AtomicInteger(2);
    public final AtomicInteger inventorySeq = new AtomicInteger(2);
    public final AtomicInteger batchSeq = new AtomicInteger(3);
    public final AtomicInteger traceSeq = new AtomicInteger(1);
    public final AtomicInteger labSeq = new AtomicInteger(2);
    public final AtomicInteger exportSeq = new AtomicInteger(0);
    public final AtomicInteger pesticideSeq = new AtomicInteger(1);

    public InMemoryStore() {
        seedParcels();
        seedStaff();
        seedPlans();
        seedTasksAndLedger();
        seedMaterialsAndInventory();
        seedBatches();
    }

    public String nextNo(String prefix, AtomicInteger counter) {
        String ymd = LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE);
        return prefix + "-" + ymd + "-" + String.format("%03d", counter.incrementAndGet());
    }

    public Parcel findParcel(String parcelId) {
        return parcels.stream().filter(p -> p.parcelId.equals(parcelId)).findFirst().orElse(null);
    }

    public Staff findStaff(String staffId) {
        return staff.stream().filter(s -> s.staffId.equals(staffId)).findFirst().orElse(null);
    }

    public Material findMaterial(String materialId) {
        return materials.stream().filter(m -> m.materialId.equals(materialId)).findFirst().orElse(null);
    }

    public Batch findBatch(String batchNo) {
        return batches.stream().filter(b -> b.batchNo.equals(batchNo)).findFirst().orElse(null);
    }

    public LabTest latestLabTest(String batchNo) {
        return labTests.stream()
                .filter(t -> t.batchNo.equals(batchNo))
                .max((a, b) -> a.testDate.compareTo(b.testDate))
                .orElse(null);
    }

    private static String at(String time) {
        return "2026-12-02T" + time + "+08:00";
    }

    private void seedParcels() {
        parcels.add(parcel("PARCEL-001", "一号温室大棚", "示范一号园区", "番茄", 2.5));
        parcels.add(parcel("PARCEL-002", "二号温室大棚", "示范一号园区", "黄瓜", 2.0));
        parcels.add(parcel("PARCEL-003", "二号露天菜地", "示范一号园区", "白菜", 3.2));
        parcels.add(parcel("PARCEL-004", "草莓育苗棚", "二号示范园", "草莓", 1.8));
        parcels.add(parcel("PARCEL-005", "大田地块3号", "二号示范园", "水稻", 8.0));
        parcels.add(parcel("PARCEL-006", "果园地块1号", "二号示范园", "柑橘", 5.5));
    }

    private Parcel parcel(String id, String name, String park, String crop, double area) {
        Parcel p = new Parcel();
        p.parcelId = id;
        p.name = name;
        p.park = park;
        p.crop = crop;
        p.area = area;
        return p;
    }

    private void seedStaff() {
        staff.add(staff("STAFF-001", "张农户", "农户", "13812340001", "在职", List.of("PARCEL-001")));
        staff.add(staff("STAFF-002", "李农户", "农户", "13912340002", "在职", List.of("PARCEL-003")));
        staff.add(staff("STAFF-003", "张大山", "农户", "13812340003", "在职", List.of("PARCEL-001", "PARCEL-003")));
        staff.add(staff("STAFF-004", "王工人", "工人", "13712340004", "在职", List.of("PARCEL-002")));
        staff.add(staff("STAFF-005", "赵工人", "工人", "13612340005", "在职", List.of("PARCEL-004")));
        staff.add(staff("STAFF-006", "孙技术员", "技术员", "13512340006", "在职", List.of("PARCEL-005")));
        staff.add(staff("STAFF-007", "周农户", "农户", "13412340007", "离职", List.of()));
        staff.add(staff("STAFF-008", "吴大棚", "工人", "13312340008", "在职", List.of("PARCEL-001")));
    }

    private Staff staff(String id, String name, String post, String phone, String status, List<String> parcels) {
        Staff s = new Staff();
        s.staffId = id;
        s.name = name;
        s.post = post;
        s.phone = phone;
        s.status = status;
        s.parcelIds = parcels;
        return s;
    }

    private void seedPlans() {
        plans.add(plan("PLAN-20261202-001", "一号大棚番茄追肥", "PARCEL-001", "一号温室大棚",
                "2026-12-05", "STAFF-003", "张大山", "追施复合肥 15kg", "中", "待执行", "避开中午高温时段", 1,
                at("09:30:00"), at("09:30:00")));
        plans.add(plan("PLAN-20260505-001", "番茄病虫害防治", "PARCEL-001", "一号温室大棚",
                "2026-05-20", "STAFF-004", "王工人", "喷施吡虫啉，注意安全间隔期", "高", "执行中", "", 1,
                at("08:00:00"), at("10:00:00")));
        plans.add(plan("PLAN-20260505-002", "草莓采收", "PARCEL-004", "草莓育苗棚",
                "2026-05-05", "STAFF-005", "赵工人", "成熟果实采收、分级装箱", "中", "已完成", "", 2,
                at("07:30:00"), at("16:20:00")));
    }

    private Plan plan(String no, String name, String parcelId, String parcelName, String planDate,
                      String workerId, String workerName, String content, String priority,
                      String status, String remark, int version, String createdAt, String updatedAt) {
        Plan p = new Plan();
        p.planNo = no;
        p.name = name;
        p.parcelId = parcelId;
        p.parcelName = parcelName;
        p.planDate = planDate;
        p.workerId = workerId;
        p.workerName = workerName;
        p.content = content;
        p.priority = priority;
        p.status = status;
        p.remark = remark;
        p.version = version;
        p.createdAt = createdAt;
        p.updatedAt = updatedAt;
        return p;
    }

    private void seedTasksAndLedger() {
        Task t1 = new Task();
        t1.taskNo = "TASK-20260505-001";
        t1.planNo = "PLAN-20260505-001";
        t1.name = "番茄病虫害防治";
        t1.parcelId = "PARCEL-001";
        t1.parcelName = "一号温室大棚";
        t1.workerId = "STAFF-004";
        t1.workerName = "王工人";
        t1.deadline = "2026-05-08";
        t1.status = "待派发";
        t1.completedAt = "";
        t1.remark = "";
        t1.createdAt = at("08:10:00");
        tasks.add(t1);

        Task t2 = new Task();
        t2.taskNo = "TASK-20260505-002";
        t2.planNo = "PLAN-20260505-002";
        t2.name = "草莓采收";
        t2.parcelId = "PARCEL-004";
        t2.parcelName = "草莓育苗棚";
        t2.workerId = "STAFF-005";
        t2.workerName = "赵工人";
        t2.deadline = "2026-05-05";
        t2.status = "已完成";
        t2.completedAt = "2026-05-05T16:20:00+08:00";
        t2.remark = "已完成分级装箱";
        t2.createdAt = at("07:40:00");
        tasks.add(t2);

        LedgerRecord l1 = new LedgerRecord();
        l1.recordNo = "LEDGER-20260505-001";
        l1.planNo = "PLAN-20260505-002";
        l1.taskNo = "TASK-20260505-002";
        l1.parcelId = "PARCEL-004";
        l1.parcelName = "草莓育苗棚";
        l1.crop = "草莓";
        l1.workType = "采收";
        l1.content = "成熟果实采收、分级装箱";
        l1.operator = "赵工人";
        l1.workDate = "2026-05-05";
        l1.material = "";
        l1.quantity = 620;
        l1.unit = "kg";
        l1.remark = "";
        ledger.add(l1);

        LedgerRecord l2 = new LedgerRecord();
        l2.recordNo = "LEDGER-20260410-001";
        l2.planNo = "PLAN-20260410-001";
        l2.taskNo = "TASK-20260410-001";
        l2.parcelId = "PARCEL-001";
        l2.parcelName = "一号温室大棚";
        l2.crop = "番茄";
        l2.workType = "施肥";
        l2.content = "番茄苗期追肥";
        l2.operator = "张农户";
        l2.workDate = "2026-04-10";
        l2.material = "复合肥";
        l2.quantity = 20;
        l2.unit = "kg";
        l2.remark = "";
        ledger.add(l2);
    }

    private void seedMaterialsAndInventory() {
        materials.add(material("MAT-001", "番茄种子", "种子", "100g/袋", "袋", 120, 30, null));
        materials.add(material("MAT-002", "尿素", "化肥", "50kg/袋", "kg", 80, 20, null));
        materials.add(material("MAT-003", "复合肥", "化肥", "25kg/袋", "kg", 70, 50, null));
        materials.add(material("MAT-004", "吡虫啉", "农药", "500ml/瓶", "ml", 1200, 300, 7));
        materials.add(material("MAT-005", "多菌灵", "农药", "1kg/袋", "g", 600, 200, 10));
        materials.add(material("MAT-006", "黑色地膜", "地膜", "1.2m×500m", "卷", 30, 8, null));

        InventoryRecord r1 = new InventoryRecord();
        r1.recordNo = "INV-20260520-001";
        r1.type = "OUT";
        r1.materialId = "MAT-004";
        r1.materialName = "吡虫啉";
        r1.qty = 300;
        r1.unit = "ml";
        r1.batchNo = "";
        r1.party = "王工人";
        r1.operator = "刘念";
        r1.remaining = 1200;
        r1.parcelId = "PARCEL-001";
        r1.remark = "番茄病虫害防治";
        r1.createdAt = "2026-05-20T09:00:00+08:00";
        inventoryRecords.add(r1);

        InventoryRecord r2 = new InventoryRecord();
        r2.recordNo = "INV-20260515-001";
        r2.type = "IN";
        r2.materialId = "MAT-003";
        r2.materialName = "复合肥";
        r2.qty = 30;
        r2.unit = "kg";
        r2.batchNo = "MAT-20260501-01";
        r2.party = "农资商贸公司";
        r2.operator = "刘念";
        r2.remaining = 70;
        r2.parcelId = "";
        r2.remark = "采购入库";
        r2.createdAt = "2026-05-15T14:30:00+08:00";
        inventoryRecords.add(r2);

        PesticideRecord pr = new PesticideRecord();
        pr.recordNo = "PEST-20260520-001";
        pr.materialId = "MAT-004";
        pr.materialName = "吡虫啉";
        pr.parcelId = "PARCEL-001";
        pr.parcelName = "一号温室大棚";
        pr.crop = "番茄";
        pr.qty = 300;
        pr.unit = "ml";
        pr.operator = "王工人";
        pr.useDate = "2026-05-20";
        pr.safeInterval = 7;
        pr.remark = "防治蚜虫";
        pesticideLedger.add(pr);
    }

    private Material material(String id, String name, String category, String spec, String unit,
                              double stock, double threshold, Integer safeInterval) {
        Material m = new Material();
        m.materialId = id;
        m.name = name;
        m.category = category;
        m.spec = spec;
        m.unit = unit;
        m.stock = stock;
        m.threshold = threshold;
        m.safeInterval = safeInterval;
        return m;
    }

    private void seedBatches() {
        Batch b1 = batch("PC-20260505-001", "番茄", "PARCEL-001", "一号温室大棚", "2026-05-05", 200,
                "kg", "STAFF-003", "已发布", "TC-20260505-001", "2026-05-05T10:00:00+08:00");
        b1.photos = List.of("https://oss.example.com/batch/001.jpg");
        batches.add(b1);

        Batch b2 = batch("PC-20260520-002", "草莓", "PARCEL-004", "草莓育苗棚", "2026-05-20", 620,
                "kg", "STAFF-005", "合格", null, "2026-05-20T09:00:00+08:00");
        b2.photos = List.of("https://oss.example.com/batch/002.jpg");
        batches.add(b2);

        batches.add(batch("PC-20260601-003", "黄瓜", "PARCEL-002", "二号温室大棚", "2026-06-01", 980,
                "kg", "STAFF-004", "待检测", null, "2026-06-01T08:30:00+08:00"));

        labTests.add(lab("LAB-20260506-001", "PC-20260505-001", "有机磷类农药残留", "合格",
                "0.02 mg/kg", "≤0.5 mg/kg", "园区检测室", "2026-05-06"));
        labTests.add(lab("LAB-20260521-001", "PC-20260520-002", "菊酯类农药残留", "合格",
                "0.01 mg/kg", "≤0.3 mg/kg", "园区检测室", "2026-05-21"));

        TraceConfig c = new TraceConfig();
        c.batchNo = "PC-20260505-001";
        c.images = List.of("https://oss.example.com/trace/001.jpg");
        c.video = "";
        c.description = "绿色种植，全程可追溯";
        c.company = "智慧农业综合管理平台";
        c.published = true;
        c.updatedAt = "2026-05-06T10:00:00+08:00";
        traceConfigs.add(c);
    }

    private Batch batch(String no, String product, String parcelId, String parcelName, String harvestDate,
                        double harvestQty, String unit, String operator, String status, String traceCode,
                        String createdAt) {
        Batch b = new Batch();
        b.batchNo = no;
        b.product = product;
        b.parcelId = parcelId;
        b.parcelName = parcelName;
        b.harvestDate = harvestDate;
        b.harvestQty = harvestQty;
        b.unit = unit;
        b.operator = operator;
        b.status = status;
        b.traceCode = traceCode;
        b.createdAt = createdAt;
        return b;
    }

    private LabTest lab(String no, String batchNo, String item, String result, String value,
                        String standard, String agency, String testDate) {
        LabTest t = new LabTest();
        t.testNo = no;
        t.batchNo = batchNo;
        t.item = item;
        t.result = result;
        t.value = value;
        t.standard = standard;
        t.agency = agency;
        t.testDate = testDate;
        t.reportUrl = "";
        return t;
    }
}

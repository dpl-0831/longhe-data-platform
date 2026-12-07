-- 智慧农业综合管理平台：未完成业务模块演示数据
-- 覆盖：生产农事（计划/员工/农药台账）、农资库存、质量溯源、告警规则与处置、GIS 图层、导出任务、业务附件
-- 依赖：先执行 seed_auth.sql、seed_dashboard.sql、seed_iot_system.sql
-- 执行方式：mysql -uroot -p agrismart < db/seed_business.sql
-- 说明：全部按主键幂等写入，可重复执行。

USE agrismart;

SET @admin = (SELECT id FROM sys_user WHERE username = 'admin');
SET @zy = (SELECT id FROM sys_user WHERE username = 'zy');
SET @zhangsan = (SELECT id FROM sys_user WHERE username = 'zhangsan');
SET @liwei = (SELECT id FROM sys_user WHERE username = 'liwei');
SET @park = (SELECT id FROM farm_park WHERE name = '示范一号园区');
SET @p1 = (SELECT id FROM farm_parcel WHERE code = 'DK-001');
SET @p2 = (SELECT id FROM farm_parcel WHERE code = 'DK-002');
SET @p3 = (SELECT id FROM farm_parcel WHERE code = 'DK-003');

-- ---------------------------------------------------------------------------
-- 1. 员工档案（对应农场人员管理页面）
-- ---------------------------------------------------------------------------
INSERT INTO farm_staff (id, tenant_id, no, name, post, park_id, phone, month_hours, status)
VALUES (1, 'default', 'YG-001', '张大山', '农户', @park, '13800000003', 96.5, 'active'),
       (2, 'default', 'YG-002', '王秀兰', '工人', @park, '13800000011', 88.0, 'active'),
       (3, 'default', 'YG-003', '李伟', '技术员', @park, '13800000005', 104.0, 'active'),
       (4, 'default', 'YG-004', '刘洋', '工人', @park, '13800000006', 72.5, 'active'),
       (5, 'default', 'YG-005', '陈小虎', '工人', @park, '13800000012', 0.0, 'resigned')
ON DUPLICATE KEY UPDATE name = VALUES(name), post = VALUES(post), park_id = VALUES(park_id),
                        phone = VALUES(phone), month_hours = VALUES(month_hours),
                        status = VALUES(status);

-- ---------------------------------------------------------------------------
-- 2. 农事计划（pending/doing/done 全覆盖）
-- ---------------------------------------------------------------------------
INSERT INTO farm_plan
    (id, tenant_id, name, type, parcel_id, crop, plan_date, owner_id, status, material, frequency, remark)
VALUES (1, 'default', '一号棚番茄播种计划', '播种', @p1, '番茄', '2026-12-05', @zhangsan, 'done',
        '番茄种子-金棚1号', 'once', '已完成播种，出苗正常'),
       (2, 'default', '一号棚番茄追肥', '施肥', @p1, '番茄', '2026-12-06', @zhangsan, 'doing',
        '水溶肥-高钾型', 'weekly', '每周一次，随滴灌追施'),
       (3, 'default', '二号棚黄瓜打药', '打药', @p2, '黄瓜', '2026-12-08', @zy, 'pending',
        '高效氯氟氰菊酯', 'once', '防治蚜虫，注意安全间隔期'),
       (4, 'default', '三号田水稻除草', '除草', @p3, '水稻', '2026-12-09', @zy, 'pending',
        '稻田除草剂', 'once', '人工与药剂结合'),
       (5, 'default', '二号棚黄瓜采收', '采收', @p2, '黄瓜', '2026-12-10', @zhangsan, 'pending',
        NULL, 'weekly', '按成熟度分批采收'),
       (6, 'default', '三号田水稻施肥', '施肥', @p3, '水稻', '2026-11-28', @zy, 'done',
        '复合肥-15-15-15', 'once', '已完成撒施')
ON DUPLICATE KEY UPDATE name = VALUES(name), type = VALUES(type), parcel_id = VALUES(parcel_id),
                        crop = VALUES(crop), plan_date = VALUES(plan_date),
                        owner_id = VALUES(owner_id), status = VALUES(status),
                        material = VALUES(material), frequency = VALUES(frequency),
                        remark = VALUES(remark);

-- 现有农事工单回填执行人：统一挂到员工档案「张大山(YG-001)」，保证人员页与工单页一致
UPDATE farm_task
   SET worker_id = 1
 WHERE worker_id IS NULL OR worker_id <> 1;

-- ---------------------------------------------------------------------------
-- 3. 农药使用台账
-- ---------------------------------------------------------------------------
INSERT INTO farm_pesticide_usage
    (id, tenant_id, drug_name, reg_no, parcel_id, crop, used_at, dose, interval_days, recycled, operator_id)
VALUES (1, 'default', '高效氯氟氰菊酯', 'PD20180001', @p2, '黄瓜', '2026-11-20', '40ml/亩', 7, 1, @zhangsan),
       (2, 'default', '吡虫啉', 'PD20190012', @p1, '番茄', '2026-11-25', '20g/亩', 10, 1, @zhangsan),
       (3, 'default', '苯醚甲环唑', 'PD20200035', @p1, '番茄', '2026-12-01', '30ml/亩', 14, 0, @zhangsan),
       (4, 'default', '稻田除草剂', 'PD20210008', @p3, '水稻', '2026-12-09', '60ml/亩', 21, 0, @zy)
ON DUPLICATE KEY UPDATE drug_name = VALUES(drug_name), reg_no = VALUES(reg_no),
                        parcel_id = VALUES(parcel_id), crop = VALUES(crop),
                        used_at = VALUES(used_at), dose = VALUES(dose),
                        interval_days = VALUES(interval_days), recycled = VALUES(recycled),
                        operator_id = VALUES(operator_id);

-- ---------------------------------------------------------------------------
-- 4. 农资库存（含 1 条低库存预警）
-- ---------------------------------------------------------------------------
INSERT INTO inv_material (id, tenant_id, name, category, spec, unit, stock, threshold)
VALUES (1, 'default', '番茄种子-金棚1号', '种子', '1000粒/袋', '袋', 18, 10),
       (2, 'default', '复合肥-15-15-15', '化肥', '25kg/袋', '袋', 42, 20),
       (3, 'default', '水溶肥-高钾型', '化肥', '5kg/袋', '袋', 26, 15),
       (4, 'default', '高效氯氟氰菊酯', '农药', '500ml/瓶', '瓶', 3, 8),
       (5, 'default', '吡虫啉', '农药', '100g/袋', '袋', 12, 6),
       (6, 'default', '黑色地膜', '地膜', '1.2m×800m/卷', '卷', 7, 4)
ON DUPLICATE KEY UPDATE name = VALUES(name), category = VALUES(category), spec = VALUES(spec),
                        unit = VALUES(unit), stock = VALUES(stock), threshold = VALUES(threshold);

-- ---------------------------------------------------------------------------
-- 5. 出入库记录
-- ---------------------------------------------------------------------------
INSERT INTO inv_record (id, tenant_id, type, material_id, qty, party, operator_id, created_at)
VALUES (1, 'default', 'in', 1, 20, '绿丰种业', @zy, '2026-11-18 09:00:00'),
       (2, 'default', 'in', 2, 50, '沃土农资', @zy, '2026-11-18 09:30:00'),
       (3, 'default', 'out', 2, 8, '一号棚追肥', @zhangsan, '2026-11-28 08:10:00'),
       (4, 'default', 'in', 4, 10, '农技服务站', @zy, '2026-11-19 10:00:00'),
       (5, 'default', 'out', 4, 7, '二号棚蚜虫防治', @zhangsan, '2026-11-20 07:50:00'),
       (6, 'default', 'in', 6, 10, '农资批发部', @zy, '2026-11-21 14:20:00'),
       (7, 'default', 'out', 6, 3, '一号棚覆膜', @zhangsan, '2026-11-22 08:30:00'),
       (8, 'default', 'in', 3, 30, '沃土农资', @zy, '2026-11-25 09:40:00')
ON DUPLICATE KEY UPDATE type = VALUES(type), material_id = VALUES(material_id), qty = VALUES(qty),
                        party = VALUES(party), operator_id = VALUES(operator_id),
                        created_at = VALUES(created_at);

-- ---------------------------------------------------------------------------
-- 6. 采收批次
-- ---------------------------------------------------------------------------
INSERT INTO trace_batch
    (id, tenant_id, batch_no, parcel_id, crop, harvest_date, yield_amount, grade, lab_status, created_at)
VALUES (1, 'default', 'PC-20261201-001', @p1, '番茄', '2026-12-01', 320.00, '一级', 'tested', '2026-12-01 16:00:00'),
       (2, 'default', 'PC-20261202-001', @p2, '黄瓜', '2026-12-02', 260.00, '特级', 'tested', '2026-12-02 15:30:00'),
       (3, 'default', 'PC-20261203-001', @p3, '水稻', '2026-12-03', 1500.00, '二级', 'untested', '2026-12-03 17:10:00')
ON DUPLICATE KEY UPDATE parcel_id = VALUES(parcel_id), crop = VALUES(crop),
                        harvest_date = VALUES(harvest_date), yield_amount = VALUES(yield_amount),
                        grade = VALUES(grade), lab_status = VALUES(lab_status),
                        created_at = VALUES(created_at);

-- ---------------------------------------------------------------------------
-- 7. 农残检测记录
-- ---------------------------------------------------------------------------
INSERT INTO trace_lab_test
    (id, tenant_id, batch_id, item, result, value, standard, tester, test_date)
VALUES (1, 'default', 1, '敌敌畏残留', '合格', '0.01mg/kg', '≤0.2mg/kg', '市农产品检测中心', '2026-12-01'),
       (2, 'default', 1, '毒死蜱残留', '合格', '未检出', '≤0.05mg/kg', '市农产品检测中心', '2026-12-01'),
       (3, 'default', 2, '吡虫啉残留', '合格', '0.03mg/kg', '≤0.5mg/kg', '市农产品检测中心', '2026-12-02'),
       (4, 'default', 3, '重金属铅', '待检测', NULL, '≤0.2mg/kg', '待送检', '2026-12-03')
ON DUPLICATE KEY UPDATE batch_id = VALUES(batch_id), item = VALUES(item), result = VALUES(result),
                        value = VALUES(value), standard = VALUES(standard),
                        tester = VALUES(tester), test_date = VALUES(test_date);

-- ---------------------------------------------------------------------------
-- 8. 溯源生长记录
-- ---------------------------------------------------------------------------
INSERT INTO trace_record (id, tenant_id, batch_id, record_date, content)
VALUES (1, 'default', 1, '2026-10-08', '番茄定植，株距 35cm，滴灌定根水'),
       (2, 'default', 1, '2026-10-25', '第一次追施水溶肥，整枝打杈'),
       (3, 'default', 1, '2026-11-20', '生物防治蚜虫，悬挂黄板 30 张'),
       (4, 'default', 1, '2026-12-01', '分批采收，采后预冷装箱'),
       (5, 'default', 2, '2026-10-15', '黄瓜育苗移栽，覆盖地膜'),
       (6, 'default', 2, '2026-11-18', '追施高钾水溶肥，绑蔓引蔓'),
       (7, 'default', 2, '2026-12-02', '清晨采收，分级装筐'),
       (8, 'default', 3, '2026-11-10', '水稻灌浆期，保持浅水层')
ON DUPLICATE KEY UPDATE batch_id = VALUES(batch_id), record_date = VALUES(record_date),
                        content = VALUES(content);

-- ---------------------------------------------------------------------------
-- 9. 溯源展示配置
-- ---------------------------------------------------------------------------
INSERT INTO trace_config (id, tenant_id, batch_id, show_items, updated_at)
VALUES (1, 'default', 1, '["batch","parcel","records","lab","environment"]', '2026-12-02 09:00:00'),
       (2, 'default', 2, '["batch","parcel","records","lab"]', '2026-12-03 09:00:00')
ON DUPLICATE KEY UPDATE show_items = VALUES(show_items), updated_at = VALUES(updated_at);

-- ---------------------------------------------------------------------------
-- 10. 溯源二维码
-- ---------------------------------------------------------------------------
INSERT INTO trace_qrcode (id, tenant_id, code, batch_id, created_at, scan_count)
VALUES (1, 'default', 'PC-20261201-001-0001', 1, '2026-12-02 09:10:00', 128),
       (2, 'default', 'PC-20261202-001-0001', 2, '2026-12-03 09:15:00', 76),
       (3, 'default', 'PC-20261202-001-0002', 2, '2026-12-03 09:15:00', 41)
ON DUPLICATE KEY UPDATE batch_id = VALUES(batch_id), created_at = VALUES(created_at),
                        scan_count = VALUES(scan_count);

-- ---------------------------------------------------------------------------
-- 11. 溯源扫码快照
-- ---------------------------------------------------------------------------
INSERT INTO trace_snapshot (id, tenant_id, batch_no, snapshot, published_at)
VALUES (1, 'default', 'PC-20261201-001',
        '{"product":"番茄","parcel":"DK-001 一号温室大棚","park":"示范一号园区","grade":"一级","lab":"合格"}',
        '2026-12-02 10:00:00'),
       (2, 'default', 'PC-20261202-001',
        '{"product":"黄瓜","parcel":"DK-002 二号温室大棚","park":"示范一号园区","grade":"特级","lab":"合格"}',
        '2026-12-03 10:00:00')
ON DUPLICATE KEY UPDATE snapshot = VALUES(snapshot), published_at = VALUES(published_at);

-- ---------------------------------------------------------------------------
-- 12. 告警规则与条件
-- ---------------------------------------------------------------------------
INSERT INTO alert_rule (id, tenant_id, name, level, logic, enabled)
VALUES (1, 'default', '大棚高温告警', 'urgent', 'AND', 1),
       (2, 'default', '土壤湿度过低', 'serious', 'AND', 1),
       (3, 'default', '设备离线告警', 'serious', 'OR', 1),
       (4, 'default', '农资库存不足', 'info', 'AND', 1)
ON DUPLICATE KEY UPDATE name = VALUES(name), level = VALUES(level),
                        logic = VALUES(logic), enabled = VALUES(enabled);

INSERT INTO alert_rule_condition (id, tenant_id, rule_id, metric, op, value, unit)
VALUES (1, 'default', 1, '空气温度', '>=', 35.00, '℃'),
       (2, 'default', 1, '空气湿度', '<=', 30.00, '%'),
       (3, 'default', 2, '土壤湿度', '<=', 20.00, '%'),
       (4, 'default', 3, '设备在线状态', '=', 0.00, 'min'),
       (5, 'default', 3, '心跳间隔', '>', 10.00, 'min'),
       (6, 'default', 4, '库存数量', '<=', 5.00, '袋')
ON DUPLICATE KEY UPDATE rule_id = VALUES(rule_id), metric = VALUES(metric),
                        op = VALUES(op), value = VALUES(value), unit = VALUES(unit);

-- ---------------------------------------------------------------------------
-- 13. 告警处置时间线（覆盖未处理 / 已归档）
-- ---------------------------------------------------------------------------
INSERT INTO alert_step (id, tenant_id, alert_id, text, time, done)
VALUES (1, 'default', 1, '告警产生：一号大棚温度 36.8℃ 超过阈值', '2026-12-04 09:24:00', 1),
       (2, 'default', 1, '认领告警', NULL, 0),
       (3, 'default', 1, '派单现场处理', NULL, 0),
       (4, 'default', 1, '填写处理意见并归档', NULL, 0),
       (5, 'default', 2, '告警产生：二号大棚土壤湿度 18% 低于阈值', '2026-12-04 10:05:00', 1),
       (6, 'default', 2, '认领告警', NULL, 0),
       (7, 'default', 2, '派单现场处理', NULL, 0),
       (8, 'default', 2, '填写处理意见并归档', NULL, 0),
       (9, 'default', 3, '告警产生：二号棚光照传感器离线', '2026-12-04 08:10:00', 1),
       (10, 'default', 3, '园区主管王管理认领', '2026-12-04 08:25:00', 1),
       (11, 'default', 3, '派单给维修人员李伟', '2026-12-04 08:40:00', 1),
       (12, 'default', 3, '处理完成：重新插拔电源并检查线路，设备恢复在线', '2026-12-04 09:30:00', 1),
       (13, 'default', 3, '填写处理意见并归档', '2026-12-04 09:45:00', 1),
       (14, 'default', 4, '告警产生：三号田气象站风速数据异常', '2026-12-04 11:30:00', 1),
       (15, 'default', 4, '认领告警', NULL, 0),
       (16, 'default', 4, '派单现场处理', NULL, 0)
ON DUPLICATE KEY UPDATE alert_id = VALUES(alert_id), text = VALUES(text),
                        time = VALUES(time), done = VALUES(done);

-- ---------------------------------------------------------------------------
-- 14. GIS 图层配置
-- ---------------------------------------------------------------------------
INSERT INTO iot_gis_layer (id, tenant_id, user_id, name, category, visible, opacity)
VALUES (1, 'default', @admin, '园区地块边界', 'parcel', 1, 1.00),
       (2, 'default', @admin, '物联设备点位', 'device', 1, 0.90),
       (3, 'default', @admin, '视频监控点位', 'camera', 1, 0.90),
       (4, 'default', @admin, '土壤养分分布', 'soil', 0, 0.60)
ON DUPLICATE KEY UPDATE user_id = VALUES(user_id), name = VALUES(name),
                        category = VALUES(category), visible = VALUES(visible),
                        opacity = VALUES(opacity);

-- ---------------------------------------------------------------------------
-- 15. 数据导出任务
-- ---------------------------------------------------------------------------
INSERT INTO iot_export_task
    (id, tenant_id, name, type, range_start, range_end, format, status, progress, file_path, created_by, created_at)
VALUES (1, 'default', '2026年11月设备运行报表', '设备列表', '2026-11-01 00:00:00', '2026-11-30 23:59:59',
        'xlsx', 'done', 100, 'exports/device-202611.xlsx', @admin, '2026-12-04 08:00:00'),
       (2, 'default', '12月设备告警明细', '告警记录', '2026-12-01 00:00:00', '2026-12-31 23:59:59',
        'csv', 'done', 100, 'exports/alert-202612.csv', @zy, '2026-12-05 09:20:00'),
       (3, 'default', '农事台账导出', '农事台账', '2026-11-01 00:00:00', '2026-12-31 23:59:59',
        'xlsx', 'running', 45, NULL, @zy, '2026-12-06 10:00:00')
ON DUPLICATE KEY UPDATE name = VALUES(name), type = VALUES(type),
                        range_start = VALUES(range_start), range_end = VALUES(range_end),
                        format = VALUES(format), status = VALUES(status),
                        progress = VALUES(progress), file_path = VALUES(file_path),
                        created_by = VALUES(created_by), created_at = VALUES(created_at);

-- ---------------------------------------------------------------------------
-- 16. 业务附件（打卡照片 / 检测报告 / 维修照片）
-- ---------------------------------------------------------------------------
INSERT INTO sys_file (id, tenant_id, name, url, size, content_type, biz_type, uploader_id, created_at)
VALUES (1, 'default', '番茄整枝打卡照片.jpg',
        'http://localhost:8080/api/uploads/demo/task-clockin-001.jpg', 245760, 'image/jpeg', 'task', @zhangsan, '2026-12-04 08:35:00'),
       (2, 'default', '番茄农残检测报告.pdf',
        'http://localhost:8080/api/uploads/demo/lab-report-001.pdf', 512000, 'application/pdf', 'lab', @zy, '2026-12-01 16:30:00'),
       (3, 'default', '滴灌控制器维修照片.jpg',
        'http://localhost:8080/api/uploads/demo/repair-001.jpg', 327680, 'image/jpeg', 'repair', @liwei, '2026-12-03 14:10:00'),
       (4, 'default', '黄瓜采收现场照片.jpg',
        'http://localhost:8080/api/uploads/demo/trace-001.jpg', 278528, 'image/jpeg', 'trace', @zhangsan, '2026-12-02 15:00:00')
ON DUPLICATE KEY UPDATE name = VALUES(name), url = VALUES(url), size = VALUES(size),
                        content_type = VALUES(content_type), biz_type = VALUES(biz_type),
                        uploader_id = VALUES(uploader_id), created_at = VALUES(created_at);

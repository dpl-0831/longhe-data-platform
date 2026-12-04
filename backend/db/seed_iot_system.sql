-- 设备与物联、系统管理模块演示数据
-- 依赖：先执行 seed_auth.sql 与 seed_dashboard.sql
-- 执行方式：mysql -uroot -p < db/seed_iot_system.sql
-- 说明：脚本可重复执行，除菜单与字典项外均按主键/唯一键更新。

USE agrismart;

SET @admin = (SELECT id FROM sys_user WHERE username = 'admin');
SET @zy = (SELECT id FROM sys_user WHERE username = 'zy');
SET @zhangsan = (SELECT id FROM sys_user WHERE username = 'zhangsan');
SET @jianguan = (SELECT id FROM sys_user WHERE username = 'jianguan');

-- ---------------------------------------------------------------------------
-- 1. 维修人员账号（供派单选择，密码与 admin 一致：admin123）
-- ---------------------------------------------------------------------------
INSERT INTO sys_user (tenant_id, username, password, name, phone, enabled)
SELECT 'default', 'liwei', password, '李伟', '13800000005', 1
  FROM sys_user WHERE username = 'admin'
ON DUPLICATE KEY UPDATE name = VALUES(name), phone = VALUES(phone), enabled = VALUES(enabled);

INSERT INTO sys_user_role (tenant_id, user_id, role_id)
SELECT 'default', u.id, r.id
  FROM sys_user u JOIN sys_role r ON r.code = 'farmer'
 WHERE u.username = 'liwei'
ON DUPLICATE KEY UPDATE tenant_id = VALUES(tenant_id);

SET @liwei = (SELECT id FROM sys_user WHERE username = 'liwei');

-- ---------------------------------------------------------------------------
-- 2. 设备分组与设备归属
-- ---------------------------------------------------------------------------
INSERT INTO iot_device_group (id, tenant_id, name, parcel_id, device_type, sort)
VALUES (1, 'default', '1号大棚-环境组',
        (SELECT id FROM farm_parcel WHERE code = 'DK-001'), 'sensor', 1),
       (2, 'default', '2号大棚-环境组',
        (SELECT id FROM farm_parcel WHERE code = 'DK-002'), 'sensor', 2)
ON DUPLICATE KEY UPDATE name = VALUES(name), parcel_id = VALUES(parcel_id),
                        device_type = VALUES(device_type), sort = VALUES(sort);

UPDATE iot_device SET group_id = 1 WHERE code IN ('DEV-1001', 'DEV-1002', 'DEV-1004');
UPDATE iot_device SET group_id = 2 WHERE code IN ('DEV-1003', 'DEV-1005', 'DEV-1006');

-- ---------------------------------------------------------------------------
-- 3. 联动策略（高温自动放风）
-- ---------------------------------------------------------------------------
INSERT INTO iot_strategy
    (id, tenant_id, name, trigger_metric, trigger_operator, trigger_value,
     action_device_id, action_command, action_params, enabled)
VALUES (1, 'default', '高温自动放风', 'temperature', '>=', 32.00,
        (SELECT id FROM iot_device WHERE code = 'DEV-1004'), 'open-valve',
        '{"duration": 10}', 1)
ON DUPLICATE KEY UPDATE name = VALUES(name), trigger_metric = VALUES(trigger_metric),
                        trigger_operator = VALUES(trigger_operator),
                        trigger_value = VALUES(trigger_value),
                        action_device_id = VALUES(action_device_id),
                        action_command = VALUES(action_command), enabled = VALUES(enabled);

-- ---------------------------------------------------------------------------
-- 4. 摄像头分组与摄像头（7 在线 / 2 离线）
-- ---------------------------------------------------------------------------
INSERT INTO iot_camera_group (id, tenant_id, name, park_id)
VALUES (1, 'default', '1 号大棚', (SELECT id FROM farm_park WHERE name = '示范一号园区')),
       (2, 'default', '2 号大棚', (SELECT id FROM farm_park WHERE name = '示范一号园区'))
ON DUPLICATE KEY UPDATE name = VALUES(name), park_id = VALUES(park_id);

INSERT INTO iot_camera (id, tenant_id, name, group_id, online, rtsp_url)
VALUES (1, 'default', '东侧摄像头', 1, 1, 'rtsp://demo.agrismart.cn/cam/1'),
       (2, 'default', '西侧摄像头', 1, 1, 'rtsp://demo.agrismart.cn/cam/2'),
       (3, 'default', '入口摄像头', 1, 1, 'rtsp://demo.agrismart.cn/cam/3'),
       (4, 'default', '苗床摄像头', 1, 1, 'rtsp://demo.agrismart.cn/cam/4'),
       (5, 'default', '东侧摄像头', 2, 1, 'rtsp://demo.agrismart.cn/cam/5'),
       (6, 'default', '西侧摄像头', 2, 1, 'rtsp://demo.agrismart.cn/cam/6'),
       (7, 'default', '作业通道摄像头', 2, 1, 'rtsp://demo.agrismart.cn/cam/7'),
       (8, 'default', '南侧摄像头', 2, 0, 'rtsp://demo.agrismart.cn/cam/8'),
       (9, 'default', '北侧摄像头', 2, 0, 'rtsp://demo.agrismart.cn/cam/9')
ON DUPLICATE KEY UPDATE name = VALUES(name), group_id = VALUES(group_id),
                        online = VALUES(online), rtsp_url = VALUES(rtsp_url);

-- ---------------------------------------------------------------------------
-- 5. 维修工单（覆盖 pending/assigned/repairing/verifying/done）
-- ---------------------------------------------------------------------------
INSERT INTO iot_repair_order
    (id, tenant_id, code, device_id, parcel_id, fault_desc, level, status,
     reporter_id, assignee_id, assigned_at, accepted_at, fault_reason, repair_desc,
     parts_used, labor_hours, photos, result, finished_at, verify_by, verify_at, verify_opinion)
VALUES
  (1, 'default', 'RO-20261201-001', (SELECT id FROM iot_device WHERE code = 'DEV-1005'),
   (SELECT id FROM farm_parcel WHERE code = 'DK-002'), '光照传感器数据持续中断', 'normal', 'pending',
   @zy, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL),
  (2, 'default', 'RO-20261202-001', (SELECT id FROM iot_device WHERE code = 'DEV-1006'),
   (SELECT id FROM farm_parcel WHERE code = 'DK-003'), '气象站风速数据异常跳变', 'urgent', 'assigned',
   @zy, @liwei, NOW() - INTERVAL 1 DAY, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL),
  (3, 'default', 'RO-20261203-001', (SELECT id FROM iot_device WHERE code = 'DEV-1004'),
   (SELECT id FROM farm_parcel WHERE code = 'DK-001'), '滴灌控制器阀门无法关闭', 'normal', 'repairing',
   @zhangsan, @liwei, NOW() - INTERVAL 1 DAY, NOW() - INTERVAL 20 HOUR,
   NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL),
  (4, 'default', 'RO-20261203-002', (SELECT id FROM iot_device WHERE code = 'DEV-1001'),
   (SELECT id FROM farm_parcel WHERE code = 'DK-001'), '温湿度传感器读数漂移', 'normal', 'verifying',
   @zy, @liwei, NOW() - INTERVAL 2 DAY, NOW() - INTERVAL 1 DAY,
   '探头老化导致读数偏差', '更换温湿度探头并重新校准', '["温湿度探头 ×1"]', 1.5,
   '["https://cdn.agrismart.cn/repair/001.jpg"]', '已修复', NOW() - INTERVAL 6 HOUR,
   NULL, NULL, NULL),
  (5, 'default', 'RO-20261128-001', (SELECT id FROM iot_device WHERE code = 'DEV-1002'),
   (SELECT id FROM farm_parcel WHERE code = 'DK-001'), '土壤传感器通讯故障', 'urgent', 'done',
   @zhangsan, @liwei, NOW() - INTERVAL 5 DAY, NOW() - INTERVAL 4 DAY,
   'RS485 接线松动', '重新压接通讯线并做防水处理', '["防水接头 ×2"]', 2.0,
   '["https://cdn.agrismart.cn/repair/002.jpg"]', '已修复', NOW() - INTERVAL 3 DAY,
   @zy, NOW() - INTERVAL 2 DAY, '现场照片与描述一致')
ON DUPLICATE KEY UPDATE device_id = VALUES(device_id), fault_desc = VALUES(fault_desc),
                        level = VALUES(level), status = VALUES(status),
                        reporter_id = VALUES(reporter_id), assignee_id = VALUES(assignee_id),
                        assigned_at = VALUES(assigned_at), accepted_at = VALUES(accepted_at),
                        fault_reason = VALUES(fault_reason), repair_desc = VALUES(repair_desc),
                        parts_used = VALUES(parts_used), labor_hours = VALUES(labor_hours),
                        photos = VALUES(photos), result = VALUES(result),
                        finished_at = VALUES(finished_at), verify_by = VALUES(verify_by),
                        verify_at = VALUES(verify_at), verify_opinion = VALUES(verify_opinion);

-- ---------------------------------------------------------------------------
-- 6. 控制指令记录
-- ---------------------------------------------------------------------------
INSERT INTO iot_command
    (id, tenant_id, device_id, command, params, status, operator_id, request_id,
     created_at, sent_at, acked_at)
VALUES
  (101, 'default', (SELECT id FROM iot_device WHERE code = 'DEV-1004'), 'stop',
   '{"reason": "高温预警处置", "source": "web"}', 'acked', @zy,
   'seed-cmd-101', NOW() - INTERVAL 3 HOUR, NOW() - INTERVAL 3 HOUR, NOW() - INTERVAL 3 HOUR),
  (102, 'default', (SELECT id FROM iot_device WHERE code = 'DEV-1004'), 'start',
   '{"reason": "温度回落恢复灌溉", "source": "strategy"}', 'acked', @admin,
   'seed-cmd-102', NOW() - INTERVAL 2 HOUR, NOW() - INTERVAL 2 HOUR, NOW() - INTERVAL 2 HOUR),
  (103, 'default', (SELECT id FROM iot_device WHERE code = 'DEV-1005'), 'restart',
   '{"reason": "数据中断重启", "source": "web"}', 'failed', @zy,
   'seed-cmd-103', NOW() - INTERVAL 1 HOUR, NOW() - INTERVAL 1 HOUR, NULL),
  (104, 'default', (SELECT id FROM iot_device WHERE code = 'DEV-1001'), 'start',
   '{"reason": "巡检启动", "source": "app"}', 'sent', @liwei,
   'seed-cmd-104', NOW() - INTERVAL 30 MINUTE, NOW() - INTERVAL 30 MINUTE, NULL)
ON DUPLICATE KEY UPDATE command = VALUES(command), params = VALUES(params),
                        status = VALUES(status), operator_id = VALUES(operator_id),
                        created_at = VALUES(created_at), sent_at = VALUES(sent_at),
                        acked_at = VALUES(acked_at);

-- ---------------------------------------------------------------------------
-- 7. 菜单权限（角色固定四类，仅调整菜单）
-- ---------------------------------------------------------------------------
DELETE FROM sys_role_menu;
DELETE FROM sys_menu;

INSERT INTO sys_menu (id, tenant_id, parent_id, label, path, sort) VALUES
  (1, 'default', NULL, '设备管理', 'device', 10),
  (2, 'default', 1, '维修工单', 'device:repairs', 11),
  (3, 'default', NULL, '视频监控', 'monitor', 12),
  (4, 'default', NULL, '生产农事', 'farm', 20),
  (5, 'default', 4, '农事工单', 'farm:tasks', 21),
  (6, 'default', NULL, '告警管理', 'alert', 30),
  (7, 'default', 6, '告警列表', 'alert:list', 31),
  (8, 'default', NULL, '农资管理', 'inventory', 40),
  (9, 'default', NULL, '质量溯源', 'trace', 50),
  (10, 'default', 4, '农事计划', 'plan', 22),
  (11, 'default', 8, '农资档案', 'material', 41),
  (12, 'default', NULL, '系统管理', 'system', 60),
  (13, 'default', 12, '用户管理', 'system:users', 61),
  (14, 'default', 12, '角色权限', 'system:roles', 62),
  (15, 'default', 12, '操作日志', 'system:logs', 63),
  (16, 'default', 12, '数据字典', 'system:dicts', 64),
  (17, 'default', 12, '第三方配置', 'system:third', 65),
  (18, 'default', 12, '系统参数', 'system:configs', 66);

INSERT INTO sys_role_menu (tenant_id, role_id, menu_id)
SELECT 'default', r.id, m.id FROM sys_role r CROSS JOIN sys_menu m WHERE r.code = 'super_admin';

INSERT INTO sys_role_menu (tenant_id, role_id, menu_id)
SELECT 'default', r.id, m.id
  FROM sys_role r JOIN sys_menu m
 WHERE r.code = 'park_manager'
   AND m.path IN ('device', 'device:repairs', 'monitor', 'farm', 'farm:tasks', 'plan',
                  'alert', 'alert:list', 'inventory', 'material', 'trace');

INSERT INTO sys_role_menu (tenant_id, role_id, menu_id)
SELECT 'default', r.id, m.id
  FROM sys_role r JOIN sys_menu m
 WHERE r.code = 'farmer'
   AND m.path IN ('monitor', 'farm', 'farm:tasks', 'plan');

INSERT INTO sys_role_menu (tenant_id, role_id, menu_id)
SELECT 'default', r.id, m.id
  FROM sys_role r JOIN sys_menu m
 WHERE r.code = 'regulator'
   AND m.path IN ('alert', 'alert:list', 'inventory', 'material', 'trace');

-- ---------------------------------------------------------------------------
-- 8. 数据字典
-- ---------------------------------------------------------------------------
INSERT INTO sys_dict_type (tenant_id, name, code)
VALUES ('default', '作物类型', 'crop'),
       ('default', '设备类型', 'device_type')
ON DUPLICATE KEY UPDATE name = VALUES(name);

SET @cropType = (SELECT id FROM sys_dict_type WHERE code = 'crop');
SET @deviceType = (SELECT id FROM sys_dict_type WHERE code = 'device_type');

DELETE FROM sys_dict_item WHERE type_id IN (@cropType, @deviceType);

INSERT INTO sys_dict_item (tenant_id, type_id, label, value, sort, enabled) VALUES
  ('default', @cropType, '水稻', 'rice', 1, 1),
  ('default', @cropType, '玉米', 'corn', 2, 1),
  ('default', @cropType, '番茄', 'tomato', 3, 1),
  ('default', @cropType, '黄瓜', 'cucumber', 4, 1),
  ('default', @deviceType, '环境传感器', 'env_sensor', 1, 1),
  ('default', @deviceType, '灌溉设备', 'irrigation', 2, 1),
  ('default', @deviceType, '安防设备', 'security', 3, 1),
  ('default', @deviceType, '执行设备', 'actuator', 4, 1);

-- ---------------------------------------------------------------------------
-- 9. 第三方配置
-- ---------------------------------------------------------------------------
INSERT INTO third_party_config
    (tenant_id, name, type, base_url, app_key, app_secret, enabled, remark)
VALUES
  ('default', '高德地图', 'map', 'https://restapi.amap.com',
   'amap-key-2026', 'amap-secret-2026', 1, '园区地图与逆地理编码'),
  ('default', '阿里云短信', 'sms', 'https://dysmsapi.aliyuncs.com',
   'sms-key-2026', 'sms-secret-2026', 1, '告警短信通知'),
  ('default', '气象数据服务', 'weather', 'https://api.weather.com.cn',
   'weather-key-2026', 'weather-secret-2026', 1, '园区气象预报'),
  ('default', '农业农村局监管平台', 'regulator', 'https://regulator.agri.gov.cn',
   'reg-key-2026', 'reg-secret-2026', 0, '监管数据上报')
ON DUPLICATE KEY UPDATE type = VALUES(type), base_url = VALUES(base_url),
                        app_key = VALUES(app_key), app_secret = VALUES(app_secret),
                        enabled = VALUES(enabled), remark = VALUES(remark);

-- ---------------------------------------------------------------------------
-- 10. 系统参数
-- ---------------------------------------------------------------------------
INSERT INTO sys_config (tenant_id, config_key, config_value, value_type, description)
VALUES
  ('default', 'device.offline.minutes', '15', 'number', '设备离线阈值（分钟）'),
  ('default', 'alert.urgent.threshold', '35', 'number', '告警升级温度阈值（℃）'),
  ('default', 'export.max.rows', '10000', 'number', '单次导出最大行数'),
  ('default', 'login.max.failures', '5', 'number', '连续登录失败锁定阈值')
ON DUPLICATE KEY UPDATE config_value = VALUES(config_value),
                        value_type = VALUES(value_type),
                        description = VALUES(description);

-- ---------------------------------------------------------------------------
-- 11. 操作日志
-- ---------------------------------------------------------------------------
INSERT INTO sys_log
    (id, tenant_id, operator_id, ip, module, content, duration_ms, status, created_at)
VALUES
  (1, 'default', @admin, '192.168.1.102', '系统管理',
   '新增用户「李娜」并分配角色「普通农户」', 326, 'success', NOW() - INTERVAL 2 DAY),
  (2, 'default', @zy, '192.168.1.108', '设备与物联',
   '派发维修工单 RO-20261202-001 给李伟', 128, 'success', NOW() - INTERVAL 1 DAY),
  (3, 'default', @zy, '192.168.1.108', '设备与物联',
   '远程关闭设备 DEV-1004', 96, 'success', NOW() - INTERVAL 3 HOUR),
  (4, 'default', @admin, '192.168.1.102', '系统管理',
   '调整角色「园区主管」菜单权限，共 11 项', 88, 'success', NOW() - INTERVAL 6 HOUR),
  (5, 'default', @admin, '192.168.1.102', '系统管理',
   '保存字典「crop」共 4 项', 64, 'success', NOW() - INTERVAL 8 HOUR),
  (6, 'default', @zy, '192.168.1.108', '系统管理',
   '保存第三方配置「高德地图」', 112, 'success', NOW() - INTERVAL 12 HOUR),
  (7, 'default', @admin, '192.168.1.102', '认证与权限',
   '用户 admin 登录平台', 45, 'success', NOW() - INTERVAL 1 DAY),
  (8, 'default', @jianguan, '192.168.1.120', '认证与权限',
   '用户 jianguan 登录失败：密码错误', 38, 'fail', NOW() - INTERVAL 1 DAY),
  (9, 'default', @admin, '192.168.1.102', '系统管理',
   '修改系统参数「device.offline.minutes」', 52, 'success', NOW() - INTERVAL 2 DAY),
  (10, 'default', @zy, '192.168.1.108', '设备与物联',
   '新增设备 DEV-1009 土壤 pH 检测仪', 156, 'success', NOW() - INTERVAL 4 DAY)
ON DUPLICATE KEY UPDATE operator_id = VALUES(operator_id), ip = VALUES(ip),
                        module = VALUES(module), content = VALUES(content),
                        duration_ms = VALUES(duration_ms), status = VALUES(status),
                        created_at = VALUES(created_at);

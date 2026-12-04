-- 工作台与分析模块演示数据
-- 依赖：先执行 seed_auth.sql（园区、地块、工单需要关联 zhangsan 用户）
-- 执行方式：mysql -uroot -p < db/seed_dashboard.sql
-- 说明：脚本可重复执行；传感器数据按设备先删后插，其余按唯一键更新。

USE agrismart;

-- ---------------------------------------------------------------------------
-- 1. 园区
-- ---------------------------------------------------------------------------
INSERT INTO farm_park (tenant_id, name, address)
VALUES ('default', '示范一号园区', '浙江省杭州市临平区现代农业示范园')
ON DUPLICATE KEY UPDATE address = VALUES(address);

-- ---------------------------------------------------------------------------
-- 2. 地块（前两块归属农户 zhangsan，便于农户首页按登录用户过滤）
-- ---------------------------------------------------------------------------
INSERT INTO farm_parcel
    (tenant_id, code, name, park_id, location, area, soil, crop,
     period_start, period_end, status, owner_id)
SELECT 'default', 'DK-001', '一号温室大棚', p.id, '园区东侧', 12.50, '壤土', '番茄',
       CURDATE() - INTERVAL 40 DAY, CURDATE() + INTERVAL 50 DAY, 'planting', u.id
  FROM farm_park p
  JOIN sys_user u ON u.username = 'zhangsan'
 WHERE p.name = '示范一号园区'
ON DUPLICATE KEY UPDATE park_id = VALUES(park_id), crop = VALUES(crop),
                        status = VALUES(status), owner_id = VALUES(owner_id);

INSERT INTO farm_parcel
    (tenant_id, code, name, park_id, location, area, soil, crop,
     period_start, period_end, status, owner_id)
SELECT 'default', 'DK-002', '二号温室大棚', p.id, '园区西侧', 10.00, '沙壤土', '黄瓜',
       CURDATE() - INTERVAL 25 DAY, CURDATE() + INTERVAL 65 DAY, 'planting', u.id
  FROM farm_park p
  JOIN sys_user u ON u.username = 'zhangsan'
 WHERE p.name = '示范一号园区'
ON DUPLICATE KEY UPDATE park_id = VALUES(park_id), crop = VALUES(crop),
                        status = VALUES(status), owner_id = VALUES(owner_id);

INSERT INTO farm_parcel
    (tenant_id, code, name, park_id, location, area, soil, crop,
     period_start, period_end, status, owner_id)
SELECT 'default', 'DK-003', '三号露天田', p.id, '园区南侧', 28.80, '黏土', '水稻',
       CURDATE() - INTERVAL 70 DAY, CURDATE() + INTERVAL 20 DAY, 'planting', NULL
  FROM farm_park p
 WHERE p.name = '示范一号园区'
ON DUPLICATE KEY UPDATE park_id = VALUES(park_id), crop = VALUES(crop),
                        status = VALUES(status);

-- ---------------------------------------------------------------------------
-- 3. 设备（4 在线 / 1 离线 / 1 故障）
-- ---------------------------------------------------------------------------
INSERT INTO iot_device
    (tenant_id, code, name, mac, type, parcel_id, park_id, status,
     access_time, latest_report_at)
VALUES
  ('default', 'DEV-1001', '一号大棚-温湿度传感器', '00:1A:2B:3C:4D:01', '环境传感器',
   (SELECT id FROM farm_parcel WHERE code = 'DK-001'),
   (SELECT id FROM farm_park WHERE name = '示范一号园区'),
   'online', CURDATE() - INTERVAL 60 DAY, NOW()),
  ('default', 'DEV-1002', '一号大棚-土壤传感器', '00:1A:2B:3C:4D:02', '环境传感器',
   (SELECT id FROM farm_parcel WHERE code = 'DK-001'),
   (SELECT id FROM farm_park WHERE name = '示范一号园区'),
   'online', CURDATE() - INTERVAL 58 DAY, NOW()),
  ('default', 'DEV-1003', '二号大棚-温湿度传感器', '00:1A:2B:3C:4D:03', '环境传感器',
   (SELECT id FROM farm_parcel WHERE code = 'DK-002'),
   (SELECT id FROM farm_park WHERE name = '示范一号园区'),
   'online', CURDATE() - INTERVAL 45 DAY, NOW()),
  ('default', 'DEV-1004', '一号大棚-智能滴灌控制器', '00:1A:2B:3C:4D:04', '灌溉设备',
   (SELECT id FROM farm_parcel WHERE code = 'DK-001'),
   (SELECT id FROM farm_park WHERE name = '示范一号园区'),
   'online', CURDATE() - INTERVAL 42 DAY, NOW()),
  ('default', 'DEV-1005', '二号大棚-光照传感器', '00:1A:2B:3C:4D:05', '环境传感器',
   (SELECT id FROM farm_parcel WHERE code = 'DK-002'),
   (SELECT id FROM farm_park WHERE name = '示范一号园区'),
   'offline', CURDATE() - INTERVAL 30 DAY, NOW() - INTERVAL 8 HOUR),
  ('default', 'DEV-1006', '三号露天田-气象站', '00:1A:2B:3C:4D:06', '环境传感器',
   (SELECT id FROM farm_parcel WHERE code = 'DK-003'),
   (SELECT id FROM farm_park WHERE name = '示范一号园区'),
   'fault', CURDATE() - INTERVAL 20 DAY, NOW() - INTERVAL 2 HOUR)
ON DUPLICATE KEY UPDATE name = VALUES(name), parcel_id = VALUES(parcel_id),
                        park_id = VALUES(park_id), status = VALUES(status),
                        latest_report_at = VALUES(latest_report_at);

-- ---------------------------------------------------------------------------
-- 4. 近 15 天传感器数据（按小时，供工作台、趋势分析与上一周期对比使用）
-- ---------------------------------------------------------------------------
DELETE sd FROM iot_sensor_data sd
  JOIN iot_device d ON d.id = sd.device_id
 WHERE d.code IN ('DEV-1001', 'DEV-1002', 'DEV-1003', 'DEV-1006');

INSERT INTO iot_sensor_data
    (tenant_id, device_id, temperature, humidity, soil_moisture, co2, light, reported_at)
WITH RECURSIVE seq AS (
  SELECT 0 AS n
  UNION ALL
  SELECT n + 1 FROM seq WHERE n < 359
)
SELECT 'default',
       d.id,
       ROUND(20.0 + 0.35 * (12 - ABS(MOD(seq.n, 24) - 12)) + MOD(d.id, 3) * 0.4, 2),
       ROUND(72.0 - 0.60 * (12 - ABS(MOD(seq.n, 24) - 12)) + MOD(d.id, 2) * 1.5, 2),
       ROUND(60.0 + MOD(seq.n, 8) + MOD(d.id, 3), 2),
       560 + MOD(seq.n, 12) * 10 + MOD(d.id, 4) * 5,
       CASE WHEN HOUR(NOW() - INTERVAL seq.n HOUR) BETWEEN 6 AND 18
            THEN 700 + MOD(seq.n, 6) * 90 ELSE 0 END,
       DATE_FORMAT(NOW() - INTERVAL seq.n HOUR, '%Y-%m-%d %H:00:00')
  FROM seq
  JOIN iot_device d ON d.code IN ('DEV-1001', 'DEV-1002', 'DEV-1003');

-- ---------------------------------------------------------------------------
-- 5. 农事工单（农户 zhangsan）
-- ---------------------------------------------------------------------------
INSERT INTO farm_task
    (tenant_id, code, name, parcel_id, park_id, worker_id, plan_date, actual_date,
     status, clockin_time)
SELECT 'default', CONCAT('GD-', DATE_FORMAT(CURDATE(), '%Y%m%d'), '-01'), '番茄整枝',
       p.id, p.park_id, u.id, CURDATE(), NULL, 'pending', NULL
  FROM farm_parcel p
  JOIN sys_user u ON u.username = 'zhangsan'
 WHERE p.code = 'DK-001'
ON DUPLICATE KEY UPDATE name = VALUES(name), plan_date = VALUES(plan_date),
                        actual_date = VALUES(actual_date), status = VALUES(status),
                        clockin_time = VALUES(clockin_time);

INSERT INTO farm_task
    (tenant_id, code, name, parcel_id, park_id, worker_id, plan_date, actual_date,
     status, clockin_time)
SELECT 'default', CONCAT('GD-', DATE_FORMAT(CURDATE(), '%Y%m%d'), '-02'), '黄瓜绑蔓',
       p.id, p.park_id, u.id, CURDATE(), NULL, 'in_progress',
       TIMESTAMP(CURDATE(), '09:00:00')
  FROM farm_parcel p
  JOIN sys_user u ON u.username = 'zhangsan'
 WHERE p.code = 'DK-002'
ON DUPLICATE KEY UPDATE name = VALUES(name), plan_date = VALUES(plan_date),
                        actual_date = VALUES(actual_date), status = VALUES(status),
                        clockin_time = VALUES(clockin_time);

INSERT INTO farm_task
    (tenant_id, code, name, parcel_id, park_id, worker_id, plan_date, actual_date,
     status, clockin_time)
SELECT 'default', CONCAT('GD-', DATE_FORMAT(CURDATE(), '%Y%m%d'), '-03'), '滴灌巡检',
       p.id, p.park_id, u.id, CURDATE(), CURDATE(), 'done',
       TIMESTAMP(CURDATE(), '08:00:00')
  FROM farm_parcel p
  JOIN sys_user u ON u.username = 'zhangsan'
 WHERE p.code = 'DK-001'
ON DUPLICATE KEY UPDATE name = VALUES(name), plan_date = VALUES(plan_date),
                        actual_date = VALUES(actual_date), status = VALUES(status),
                        clockin_time = VALUES(clockin_time);

INSERT INTO farm_task
    (tenant_id, code, name, parcel_id, park_id, worker_id, plan_date, actual_date,
     status, clockin_time)
SELECT 'default', CONCAT('GD-', DATE_FORMAT(CURDATE() + INTERVAL 1 DAY, '%Y%m%d'), '-01'),
       '番茄疏果', p.id, p.park_id, u.id, CURDATE() + INTERVAL 1 DAY, NULL, 'pending', NULL
  FROM farm_parcel p
  JOIN sys_user u ON u.username = 'zhangsan'
 WHERE p.code = 'DK-001'
ON DUPLICATE KEY UPDATE name = VALUES(name), plan_date = VALUES(plan_date),
                        actual_date = VALUES(actual_date), status = VALUES(status),
                        clockin_time = VALUES(clockin_time);

INSERT INTO farm_task
    (tenant_id, code, name, parcel_id, park_id, worker_id, plan_date, actual_date,
     status, clockin_time)
SELECT 'default', CONCAT('GD-', DATE_FORMAT(CURDATE() - INTERVAL 1 DAY, '%Y%m%d'), '-01'),
       '棚内消毒', p.id, p.park_id, u.id, CURDATE() - INTERVAL 1 DAY,
       CURDATE() - INTERVAL 1 DAY, 'done', TIMESTAMP(CURDATE() - INTERVAL 1 DAY, '10:00:00')
  FROM farm_parcel p
  JOIN sys_user u ON u.username = 'zhangsan'
 WHERE p.code = 'DK-002'
ON DUPLICATE KEY UPDATE name = VALUES(name), plan_date = VALUES(plan_date),
                        actual_date = VALUES(actual_date), status = VALUES(status),
                        clockin_time = VALUES(clockin_time);

INSERT INTO farm_task
    (tenant_id, code, name, parcel_id, park_id, worker_id, plan_date, actual_date,
     status, clockin_time)
SELECT 'default', CONCAT('GD-', DATE_FORMAT(CURDATE() - INTERVAL 5 DAY, '%Y%m%d'), '-01'),
       '追肥作业', p.id, p.park_id, u.id, CURDATE() - INTERVAL 5 DAY,
       CURDATE() - INTERVAL 5 DAY, 'done', TIMESTAMP(CURDATE() - INTERVAL 5 DAY, '09:30:00')
  FROM farm_parcel p
  JOIN sys_user u ON u.username = 'zhangsan'
 WHERE p.code = 'DK-001'
ON DUPLICATE KEY UPDATE name = VALUES(name), plan_date = VALUES(plan_date),
                        actual_date = VALUES(actual_date), status = VALUES(status);

INSERT INTO farm_task
    (tenant_id, code, name, parcel_id, park_id, worker_id, plan_date, actual_date,
     status, clockin_time)
SELECT 'default', CONCAT('GD-', DATE_FORMAT(CURDATE() - INTERVAL 12 DAY, '%Y%m%d'), '-01'),
       '叶面喷施', p.id, p.park_id, u.id, CURDATE() - INTERVAL 12 DAY,
       CURDATE() - INTERVAL 12 DAY, 'done', TIMESTAMP(CURDATE() - INTERVAL 12 DAY, '15:00:00')
  FROM farm_parcel p
  JOIN sys_user u ON u.username = 'zhangsan'
 WHERE p.code = 'DK-002'
ON DUPLICATE KEY UPDATE name = VALUES(name), plan_date = VALUES(plan_date),
                        actual_date = VALUES(actual_date), status = VALUES(status);

-- ---------------------------------------------------------------------------
-- 6. 今日告警
-- ---------------------------------------------------------------------------
INSERT INTO alert_record
    (tenant_id, code, level, type, title, content, device_id, parcel_id,
     occurred_at, status, is_read)
VALUES
  ('default', CONCAT('AL-', DATE_FORMAT(CURDATE(), '%Y%m%d'), '-01'), 'urgent', '环境超限',
   '一号温室大棚温度超标', '棚内温度 36.5℃ 超阈值',
   (SELECT id FROM iot_device WHERE code = 'DEV-1001'),
   (SELECT id FROM farm_parcel WHERE code = 'DK-001'),
   TIMESTAMP(CURDATE(), '09:24:00'), 'unhandled', 0),
  ('default', CONCAT('AL-', DATE_FORMAT(CURDATE(), '%Y%m%d'), '-02'), 'serious', '环境超限',
   '一号温室大棚空气湿度偏低', '空气湿度 41.5% 低于下限',
   (SELECT id FROM iot_device WHERE code = 'DEV-1002'),
   (SELECT id FROM farm_parcel WHERE code = 'DK-001'),
   TIMESTAMP(CURDATE(), '10:05:00'), 'unhandled', 0),
  ('default', CONCAT('AL-', DATE_FORMAT(CURDATE(), '%Y%m%d'), '-03'), 'info', '设备离线',
   '二号大棚光照传感器离线', '设备 DEV-1005 连续 2 小时无心跳',
   (SELECT id FROM iot_device WHERE code = 'DEV-1005'),
   (SELECT id FROM farm_parcel WHERE code = 'DK-002'),
   TIMESTAMP(CURDATE(), '08:10:00'), 'archived', 1),
  ('default', CONCAT('AL-', DATE_FORMAT(CURDATE(), '%Y%m%d'), '-04'), 'serious', '环境超限',
   '三号露天田土壤缺水', '土壤湿度 28.0% 低于下限',
   (SELECT id FROM iot_device WHERE code = 'DEV-1006'),
   (SELECT id FROM farm_parcel WHERE code = 'DK-003'),
   TIMESTAMP(CURDATE(), '11:30:00'), 'unhandled', 0)
ON DUPLICATE KEY UPDATE level = VALUES(level), title = VALUES(title),
                        content = VALUES(content), occurred_at = VALUES(occurred_at),
                        status = VALUES(status), is_read = VALUES(is_read);

-- ============================================================
-- 智慧农业综合管理平台（agriSmart）建库脚本
-- 依据：《数据库设计报告》6.4 表结构定义 + 扩展表，共 39 张表
-- 目标：MySQL 8.0（InnoDB / utf8mb4 / utf8mb4_0900_ai_ci）
-- ============================================================

CREATE DATABASE IF NOT EXISTS `agrismart`
  DEFAULT CHARACTER SET utf8mb4
  COLLATE utf8mb4_0900_ai_ci;
USE `agrismart`;

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;
DROP TABLE IF EXISTS `iot_device_group`;
DROP TABLE IF EXISTS `iot_strategy`;
DROP TABLE IF EXISTS `iot_command`;
DROP TABLE IF EXISTS `sys_file`;
DROP TABLE IF EXISTS `sys_config`;
DROP TABLE IF EXISTS `third_party_config`;


-- 清理旧表（存在则删除，脚本可重复执行）
DROP TABLE IF EXISTS `sys_log`;
DROP TABLE IF EXISTS `sys_dict_item`;
DROP TABLE IF EXISTS `sys_dict_type`;
DROP TABLE IF EXISTS `alert_step`;
DROP TABLE IF EXISTS `alert_record`;
DROP TABLE IF EXISTS `alert_rule_condition`;
DROP TABLE IF EXISTS `alert_rule`;
DROP TABLE IF EXISTS `trace_snapshot`;
DROP TABLE IF EXISTS `trace_qrcode`;
DROP TABLE IF EXISTS `trace_config`;
DROP TABLE IF EXISTS `trace_record`;
DROP TABLE IF EXISTS `trace_lab_test`;
DROP TABLE IF EXISTS `trace_batch`;
DROP TABLE IF EXISTS `inv_record`;
DROP TABLE IF EXISTS `inv_material`;
DROP TABLE IF EXISTS `farm_pesticide_usage`;
DROP TABLE IF EXISTS `farm_staff`;
DROP TABLE IF EXISTS `farm_task`;
DROP TABLE IF EXISTS `farm_plan`;
DROP TABLE IF EXISTS `farm_parcel`;
DROP TABLE IF EXISTS `farm_park`;
DROP TABLE IF EXISTS `iot_repair_order`;
DROP TABLE IF EXISTS `iot_export_task`;
DROP TABLE IF EXISTS `iot_gis_layer`;
DROP TABLE IF EXISTS `iot_camera`;
DROP TABLE IF EXISTS `iot_camera_group`;
DROP TABLE IF EXISTS `iot_sensor_data`;
DROP TABLE IF EXISTS `iot_device`;
DROP TABLE IF EXISTS `sys_role_menu`;
DROP TABLE IF EXISTS `sys_menu`;
DROP TABLE IF EXISTS `sys_user_role`;
DROP TABLE IF EXISTS `sys_role`;
DROP TABLE IF EXISTS `sys_user`;

CREATE TABLE `sys_user` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '用户 id',
  `tenant_id` VARCHAR(32) NOT NULL DEFAULT 'default' COMMENT '租户 ID（轻量多租户预留，本期均为 default）',
  `username` VARCHAR(50) NOT NULL COMMENT '登录用户名',
  `password` VARCHAR(100) NOT NULL COMMENT 'BCrypt 哈希',
  `name` VARCHAR(50) NOT NULL COMMENT '姓名',
  `phone` VARCHAR(11) NULL DEFAULT NULL COMMENT '手机号',
  `avatar` VARCHAR(255) NULL DEFAULT NULL COMMENT '头像 URL',
  `email` VARCHAR(100) NULL DEFAULT NULL COMMENT '邮箱',
  `intro` VARCHAR(500) NULL DEFAULT NULL COMMENT '个人简介',
  `dept` VARCHAR(100) NULL DEFAULT NULL COMMENT '所属部门',
  `enabled` TINYINT(1) NOT NULL DEFAULT 1 COMMENT '1 启用 / 0 禁用',
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_user_username` (`username`),
  KEY `idx_sys_user_tenant` (`tenant_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='系统用户表';

CREATE TABLE `sys_role` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '角色 id',
  `tenant_id` VARCHAR(32) NOT NULL DEFAULT 'default' COMMENT '租户 ID（轻量多租户预留，本期均为 default）',
  `code` VARCHAR(50) NOT NULL COMMENT 'super_admin/park_manager/farmer/regulator',
  `name` VARCHAR(50) NOT NULL COMMENT '角色中文名',
  `description` VARCHAR(200) NULL DEFAULT NULL COMMENT '角色描述',
  `fixed` TINYINT(1) NOT NULL DEFAULT 0 COMMENT '内置角色不可删',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_role_code` (`code`),
  KEY `idx_sys_role_tenant` (`tenant_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='角色表';

CREATE TABLE `sys_user_role` (
  `tenant_id` VARCHAR(32) NOT NULL DEFAULT 'default' COMMENT '租户 ID（轻量多租户预留，本期均为 default）',
  `user_id` BIGINT UNSIGNED NOT NULL COMMENT '逻辑外键→sys_user',
  `role_id` BIGINT UNSIGNED NOT NULL COMMENT '逻辑外键→sys_role',
  PRIMARY KEY (`user_id`, `role_id`),
  KEY `idx_ur_role` (`user_id`),
  KEY `idx_sys_user_role_tenant` (`tenant_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='用户角色关联表';

CREATE TABLE `sys_menu` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '权限点 id',
  `tenant_id` VARCHAR(32) NOT NULL DEFAULT 'default' COMMENT '租户 ID（轻量多租户预留，本期均为 default）',
  `parent_id` BIGINT UNSIGNED NULL DEFAULT NULL COMMENT '父级，NULL=顶级',
  `label` VARCHAR(50) NOT NULL COMMENT '名称',
  `path` VARCHAR(200) NULL DEFAULT NULL COMMENT '前端路由/权限标识',
  `sort` INT NOT NULL DEFAULT 0 COMMENT '排序号',
  PRIMARY KEY (`id`),
  KEY `idx_menu_parent` (`parent_id`),
  KEY `idx_sys_menu_tenant` (`tenant_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='菜单权限表';

CREATE TABLE `sys_role_menu` (
  `tenant_id` VARCHAR(32) NOT NULL DEFAULT 'default' COMMENT '租户 ID（轻量多租户预留，本期均为 default）',
  `role_id` BIGINT UNSIGNED NOT NULL COMMENT '逻辑外键→sys_role',
  `menu_id` BIGINT UNSIGNED NOT NULL COMMENT '逻辑外键→sys_menu',
  PRIMARY KEY (`role_id`, `menu_id`),
  KEY `idx_sys_role_menu_tenant` (`tenant_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='角色菜单关联表';

CREATE TABLE `iot_device` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `tenant_id` VARCHAR(32) NOT NULL DEFAULT 'default' COMMENT '租户 ID（轻量多租户预留，本期均为 default）',
  `code` VARCHAR(30) NOT NULL COMMENT '设备编号 DEV-1001',
  `name` VARCHAR(100) NOT NULL COMMENT '设备名称',
  `mac` VARCHAR(20) NOT NULL COMMENT 'MAC 地址',
  `type` VARCHAR(20) NOT NULL COMMENT '传感器/灌溉/安防/执行',
  `parcel_id` BIGINT UNSIGNED NULL DEFAULT NULL COMMENT '逻辑外键→farm_parcel',
  `group_id` BIGINT UNSIGNED NULL COMMENT '所属设备分组 ID（逻辑外键 → iot_device_group）',
  `park_id` BIGINT UNSIGNED NULL DEFAULT NULL COMMENT '逻辑外键→farm_park',
  `status` VARCHAR(20) NOT NULL DEFAULT 'offline' COMMENT 'online/offline/fault',
  `access_time` DATETIME NOT NULL COMMENT '接入时间',
  `latest_report_at` DATETIME NULL DEFAULT NULL COMMENT '最近上报时间（派生）',
  KEY `idx_device_group` (`group_id`),
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_device_code` (`code`),
  UNIQUE KEY `uk_device_mac` (`mac`),
  KEY `idx_device_parcel` (`parcel_id`),
  KEY `idx_device_status` (`status`),
  KEY `idx_iot_device_tenant` (`tenant_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='设备表';

CREATE TABLE `iot_sensor_data` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `tenant_id` VARCHAR(32) NOT NULL DEFAULT 'default' COMMENT '租户 ID（轻量多租户预留，本期均为 default）',
  `device_id` BIGINT UNSIGNED NOT NULL COMMENT '逻辑外键→iot_device',
  `temperature` DECIMAL(6,2) NULL DEFAULT NULL COMMENT '空气温度 ℃',
  `humidity` DECIMAL(6,2) NULL DEFAULT NULL COMMENT '空气湿度 %',
  `soil_moisture` DECIMAL(6,2) NULL DEFAULT NULL COMMENT '土壤湿度 %',
  `co2` INT NULL DEFAULT NULL COMMENT 'CO₂ 浓度 ppm',
  `light` INT NULL DEFAULT NULL COMMENT '光照 lux',
  `reported_at` DATETIME NOT NULL COMMENT '上报时间',
  PRIMARY KEY (`id`, `reported_at`),
  KEY `idx_sd_device_time` (`device_id`, `reported_at`),
  KEY `idx_iot_sensor_data_tenant` (`tenant_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='传感器数据表（按月分区）'
PARTITION BY RANGE (TO_DAYS(`reported_at`)) (
  PARTITION p2025 VALUES LESS THAN (TO_DAYS('2026-01-01')),
  PARTITION p2026 VALUES LESS THAN (TO_DAYS('2027-01-01')),
  PARTITION p2027 VALUES LESS THAN (TO_DAYS('2028-01-01')),
  PARTITION pmax  VALUES LESS THAN MAXVALUE
);

CREATE TABLE `iot_camera_group` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `tenant_id` VARCHAR(32) NOT NULL DEFAULT 'default' COMMENT '租户 ID（轻量多租户预留，本期均为 default）',
  `name` VARCHAR(100) NOT NULL COMMENT '分组名称',
  `park_id` BIGINT UNSIGNED NULL DEFAULT NULL COMMENT '逻辑外键→farm_park',
  PRIMARY KEY (`id`),
  KEY `idx_iot_camera_group_tenant` (`tenant_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='摄像头分组表';

CREATE TABLE `iot_camera` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `tenant_id` VARCHAR(32) NOT NULL DEFAULT 'default' COMMENT '租户 ID（轻量多租户预留，本期均为 default）',
  `name` VARCHAR(100) NOT NULL COMMENT '摄像头名称',
  `group_id` BIGINT UNSIGNED NOT NULL COMMENT '逻辑外键→iot_camera_group',
  `online` TINYINT(1) NOT NULL DEFAULT 1 COMMENT '在线状态',
  `rtsp_url` VARCHAR(255) NULL DEFAULT NULL COMMENT '视频流地址',
  PRIMARY KEY (`id`),
  KEY `idx_cam_group` (`group_id`),
  KEY `idx_iot_camera_tenant` (`tenant_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='摄像头表';

CREATE TABLE `iot_gis_layer` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `tenant_id` VARCHAR(32) NOT NULL DEFAULT 'default' COMMENT '租户 ID（轻量多租户预留，本期均为 default）',
  `user_id` BIGINT UNSIGNED NOT NULL COMMENT '逻辑外键→sys_user',
  `name` VARCHAR(100) NOT NULL COMMENT '图层名称',
  `category` VARCHAR(50) NOT NULL COMMENT '图层类别',
  `visible` TINYINT(1) NOT NULL DEFAULT 1 COMMENT '是否可见',
  `opacity` DECIMAL(3,2) NOT NULL DEFAULT 1.00 COMMENT '透明度',
  PRIMARY KEY (`id`),
  KEY `idx_layer_user` (`user_id`),
  CONSTRAINT `chk_layer_opacity` CHECK (`opacity` BETWEEN 0 AND 1),
  KEY `idx_iot_gis_layer_tenant` (`tenant_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='GIS 图层配置表';

CREATE TABLE `iot_export_task` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `tenant_id` VARCHAR(32) NOT NULL DEFAULT 'default' COMMENT '租户 ID（轻量多租户预留，本期均为 default）',
  `name` VARCHAR(100) NOT NULL COMMENT '任务名称',
  `type` VARCHAR(30) NOT NULL COMMENT '导出数据类型',
  `range_start` DATETIME NULL DEFAULT NULL COMMENT '范围开始',
  `range_end` DATETIME NULL DEFAULT NULL COMMENT '范围结束',
  `format` VARCHAR(10) NOT NULL DEFAULT 'xlsx' COMMENT 'xlsx/csv/pdf',
  `status` VARCHAR(20) NOT NULL DEFAULT 'pending' COMMENT 'pending/running/done/failed',
  `progress` TINYINT NOT NULL DEFAULT 0 COMMENT '进度 0~100',
  `file_path` VARCHAR(255) NULL DEFAULT NULL COMMENT '文件路径',
  `created_by` BIGINT UNSIGNED NULL DEFAULT NULL COMMENT '逻辑外键→sys_user',
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`),
  KEY `idx_export_status` (`status`),
  KEY `idx_iot_export_task_tenant` (`tenant_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='数据导出任务表';

CREATE TABLE `iot_repair_order` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `tenant_id` VARCHAR(32) NOT NULL DEFAULT 'default' COMMENT '租户 ID（轻量多租户预留，本期均为 default）',
  `code` VARCHAR(30) NOT NULL COMMENT '工单号 RO-xxx',
  `device_id` BIGINT UNSIGNED NOT NULL COMMENT '逻辑外键→iot_device',
  `alert_id` BIGINT UNSIGNED NULL DEFAULT NULL COMMENT '逻辑外键→alert_record（来源告警）',
  `parcel_id` BIGINT UNSIGNED NULL DEFAULT NULL COMMENT '逻辑外键→farm_parcel',
  `fault_desc` VARCHAR(500) NOT NULL COMMENT '故障现象描述',
  `level` VARCHAR(20) NOT NULL DEFAULT 'normal' COMMENT 'normal/urgent 紧急程度',
  `status` VARCHAR(20) NOT NULL DEFAULT 'pending' COMMENT 'pending/assigned/repairing/verifying/done（待派单/待接单/维修中/待验收/已完成）',
  `reporter_id` BIGINT UNSIGNED NULL DEFAULT NULL COMMENT '逻辑外键→sys_user（报修人）',
  `assignee_id` BIGINT UNSIGNED NULL DEFAULT NULL COMMENT '逻辑外键→sys_user（维修人，须为可登录账号）',
  `assigned_at` DATETIME NULL DEFAULT NULL COMMENT '派单时间',
  `accepted_at` DATETIME NULL DEFAULT NULL COMMENT '接单时间',
  `fault_reason` VARCHAR(500) NULL DEFAULT NULL COMMENT '维修人填写的故障原因',
  `repair_desc` VARCHAR(500) NULL DEFAULT NULL COMMENT '处理过程',
  `parts_used` JSON NULL DEFAULT NULL COMMENT '更换配件及数量，联动库存出库',
  `labor_hours` DECIMAL(5,1) NULL DEFAULT NULL COMMENT '维修耗时（小时）',
  `photos` JSON NULL DEFAULT NULL COMMENT '维修前后照片',
  `result` VARCHAR(30) NULL DEFAULT NULL COMMENT '已修复/更换设备/报废',
  `finished_at` DATETIME NULL DEFAULT NULL COMMENT '完工提交时间',
  `verify_by` BIGINT UNSIGNED NULL DEFAULT NULL COMMENT '逻辑外键→sys_user（验收人）',
  `verify_at` DATETIME NULL DEFAULT NULL COMMENT '验收时间',
  `verify_opinion` VARCHAR(500) NULL DEFAULT NULL COMMENT '验收意见（退回时填原因）',
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_repair_code` (`code`),
  KEY `idx_repair_device` (`device_id`, `status`),
  KEY `idx_repair_parcel` (`parcel_id`),
  KEY `idx_repair_assignee` (`assignee_id`),
  KEY `idx_iot_repair_order_tenant` (`tenant_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='设备维修工单表';

CREATE TABLE `farm_park` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `tenant_id` VARCHAR(32) NOT NULL DEFAULT 'default' COMMENT '租户 ID（轻量多租户预留，本期均为 default）',
  `name` VARCHAR(100) NOT NULL COMMENT '园区名称',
  `address` VARCHAR(200) NULL DEFAULT NULL COMMENT '园区地址',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_park_name` (`name`),
  KEY `idx_farm_park_tenant` (`tenant_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='园区表';

CREATE TABLE `farm_parcel` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `tenant_id` VARCHAR(32) NOT NULL DEFAULT 'default' COMMENT '租户 ID（轻量多租户预留，本期均为 default）',
  `code` VARCHAR(20) NOT NULL COMMENT '地块编号 DK-001',
  `name` VARCHAR(100) NOT NULL COMMENT '地块名称',
  `park_id` BIGINT UNSIGNED NOT NULL COMMENT '逻辑外键→farm_park',
  `location` VARCHAR(200) NULL DEFAULT NULL COMMENT '位置描述',
  `area` DECIMAL(10,2) NOT NULL COMMENT '面积（亩）',
  `soil` VARCHAR(20) NULL DEFAULT NULL COMMENT '土壤类型（字典）',
  `crop` VARCHAR(50) NULL DEFAULT NULL COMMENT '当前作物',
  `period_start` DATE NULL DEFAULT NULL COMMENT '周期开始',
  `period_end` DATE NULL DEFAULT NULL COMMENT '周期结束',
  `status` VARCHAR(20) NOT NULL DEFAULT 'planting' COMMENT 'planting/fallow/idle',
  `owner_id` BIGINT UNSIGNED NULL DEFAULT NULL COMMENT '逻辑外键→sys_user',
  `geom` JSON NULL DEFAULT NULL COMMENT 'GeoJSON 坐标',
  `remark` VARCHAR(500) NULL DEFAULT NULL COMMENT '备注',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_parcel_code` (`code`),
  KEY `idx_parcel_park` (`park_id`),
  KEY `idx_parcel_owner` (`owner_id`),
  KEY `idx_farm_parcel_tenant` (`tenant_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='地块表（全局轴心）';

CREATE TABLE `farm_plan` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `tenant_id` VARCHAR(32) NOT NULL DEFAULT 'default' COMMENT '租户 ID（轻量多租户预留，本期均为 default）',
  `name` VARCHAR(100) NOT NULL COMMENT '计划名称',
  `type` VARCHAR(20) NOT NULL COMMENT '播种/施肥/打药/除草/采收',
  `parcel_id` BIGINT UNSIGNED NOT NULL COMMENT '逻辑外键→farm_parcel',
  `crop` VARCHAR(50) NULL DEFAULT NULL COMMENT '作物',
  `plan_date` DATE NOT NULL COMMENT '计划执行日期',
  `owner_id` BIGINT UNSIGNED NULL DEFAULT NULL COMMENT '逻辑外键→sys_user',
  `status` VARCHAR(20) NOT NULL DEFAULT 'pending' COMMENT 'pending/doing/done',
  `material` VARCHAR(100) NULL DEFAULT NULL COMMENT '关联农资',
  `frequency` VARCHAR(20) NOT NULL DEFAULT 'once' COMMENT 'once/weekly',
  `remark` VARCHAR(500) NULL DEFAULT NULL COMMENT '备注',
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`),
  KEY `idx_plan_parcel` (`parcel_id`),
  KEY `idx_plan_date` (`plan_date`),
  KEY `idx_farm_plan_tenant` (`tenant_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='农事计划表';

CREATE TABLE `farm_task` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `tenant_id` VARCHAR(32) NOT NULL DEFAULT 'default' COMMENT '租户 ID（轻量多租户预留，本期均为 default）',
  `code` VARCHAR(30) NOT NULL COMMENT '工单编号 GD-xxx',
  `name` VARCHAR(100) NOT NULL COMMENT '工单名称',
  `parcel_id` BIGINT UNSIGNED NOT NULL COMMENT '逻辑外键→farm_parcel',
  `park_id` BIGINT UNSIGNED NOT NULL COMMENT '逻辑外键→farm_park',
  `worker_id` BIGINT UNSIGNED NULL DEFAULT NULL COMMENT '逻辑外键→farm_staff',
  `plan_date` DATE NOT NULL COMMENT '计划执行日期',
  `actual_date` DATE NULL DEFAULT NULL COMMENT '实际完成日期',
  `status` VARCHAR(20) NOT NULL DEFAULT 'pending' COMMENT 'pending/in_progress/done',
  `clockin_time` DATETIME NULL DEFAULT NULL COMMENT '打卡时间',
  `remark` VARCHAR(500) NULL DEFAULT NULL COMMENT '派工备注',
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_task_code` (`code`),
  KEY `idx_task_park_date` (`park_id`, `plan_date`),
  KEY `idx_task_worker_status` (`worker_id`, `status`),
  KEY `idx_farm_task_tenant` (`tenant_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='农事工单表';

CREATE TABLE `farm_staff` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `tenant_id` VARCHAR(32) NOT NULL DEFAULT 'default' COMMENT '租户 ID（轻量多租户预留，本期均为 default）',
  `no` VARCHAR(20) NOT NULL COMMENT '工号 YG-001',
  `name` VARCHAR(50) NOT NULL COMMENT '姓名',
  `post` VARCHAR(20) NOT NULL COMMENT '农户/工人/技术员',
  `park_id` BIGINT UNSIGNED NOT NULL COMMENT '逻辑外键→farm_park',
  `phone` VARCHAR(11) NOT NULL COMMENT '手机号',
  `month_hours` DECIMAL(6,1) NOT NULL DEFAULT 0 COMMENT '本月工时',
  `status` VARCHAR(20) NOT NULL DEFAULT 'active' COMMENT 'active/resigned',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_staff_no` (`no`),
  KEY `idx_staff_park` (`park_id`),
  CONSTRAINT `chk_staff_hours` CHECK (`month_hours` >= 0),
  KEY `idx_farm_staff_tenant` (`tenant_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='员工档案表';

CREATE TABLE `farm_pesticide_usage` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `tenant_id` VARCHAR(32) NOT NULL DEFAULT 'default' COMMENT '租户 ID（轻量多租户预留，本期均为 default）',
  `drug_name` VARCHAR(100) NOT NULL COMMENT '农药名称',
  `reg_no` VARCHAR(50) NULL DEFAULT NULL COMMENT '登记证号',
  `parcel_id` BIGINT UNSIGNED NOT NULL COMMENT '逻辑外键→farm_parcel',
  `crop` VARCHAR(50) NULL DEFAULT NULL COMMENT '施药作物',
  `used_at` DATE NOT NULL COMMENT '使用日期',
  `dose` VARCHAR(50) NULL DEFAULT NULL COMMENT '用量',
  `interval_days` INT NULL DEFAULT NULL COMMENT '安全间隔期（天）',
  `recycled` TINYINT(1) NOT NULL DEFAULT 0 COMMENT '包装回收',
  `operator_id` BIGINT UNSIGNED NULL DEFAULT NULL COMMENT '逻辑外键→sys_user',
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '登记时间',
  PRIMARY KEY (`id`),
  KEY `idx_pest_parcel` (`parcel_id`),
  KEY `idx_pest_date` (`used_at`),
  KEY `idx_farm_pesticide_usage_tenant` (`tenant_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='农药使用台账表';

CREATE TABLE `inv_material` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `tenant_id` VARCHAR(32) NOT NULL DEFAULT 'default' COMMENT '租户 ID（轻量多租户预留，本期均为 default）',
  `name` VARCHAR(100) NOT NULL COMMENT '农资名称',
  `category` VARCHAR(20) NOT NULL COMMENT '种子/化肥/农药/地膜',
  `spec` VARCHAR(50) NULL DEFAULT NULL COMMENT '规格',
  `unit` VARCHAR(10) NOT NULL COMMENT '袋/瓶/卷',
  `stock` INT NOT NULL DEFAULT 0 COMMENT '当前库存',
  `threshold` INT NOT NULL DEFAULT 0 COMMENT '安全库存阈值',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_material_name` (`name`),
  CONSTRAINT `chk_material_stock` CHECK (`stock` >= 0),
  KEY `idx_inv_material_tenant` (`tenant_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='农资库存表';

CREATE TABLE `inv_record` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `tenant_id` VARCHAR(32) NOT NULL DEFAULT 'default' COMMENT '租户 ID（轻量多租户预留，本期均为 default）',
  `type` VARCHAR(10) NOT NULL COMMENT 'in 入库 / out 出库',
  `material_id` BIGINT UNSIGNED NOT NULL COMMENT '逻辑外键→inv_material',
  `qty` INT NOT NULL COMMENT '数量',
  `party` VARCHAR(100) NULL DEFAULT NULL COMMENT '经手方',
  `operator_id` BIGINT UNSIGNED NULL DEFAULT NULL COMMENT '逻辑外键→sys_user',
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '登记时间',
  PRIMARY KEY (`id`),
  KEY `idx_inv_material` (`material_id`),
  KEY `idx_inv_time` (`created_at`),
  CONSTRAINT `chk_record_qty` CHECK (`qty` > 0),
  KEY `idx_inv_record_tenant` (`tenant_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='出入库记录表';

CREATE TABLE `trace_batch` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `tenant_id` VARCHAR(32) NOT NULL DEFAULT 'default' COMMENT '租户 ID（轻量多租户预留，本期均为 default）',
  `batch_no` VARCHAR(30) NOT NULL COMMENT '批次号 PC-xxx',
  `parcel_id` BIGINT UNSIGNED NOT NULL COMMENT '逻辑外键→farm_parcel',
  `crop` VARCHAR(50) NOT NULL COMMENT '作物',
  `harvest_date` DATE NOT NULL COMMENT '采收日期',
  `yield_amount` DECIMAL(10,2) NOT NULL COMMENT '产量 kg',
  `grade` VARCHAR(20) NULL DEFAULT NULL COMMENT '特级/一级/二级',
  `lab_status` VARCHAR(20) NOT NULL DEFAULT 'untested' COMMENT '检测状态（派生回写）',
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '登记时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_batch_no` (`batch_no`),
  KEY `idx_batch_parcel` (`parcel_id`),
  KEY `idx_trace_batch_tenant` (`tenant_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='采收批次表';

CREATE TABLE `trace_lab_test` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `tenant_id` VARCHAR(32) NOT NULL DEFAULT 'default' COMMENT '租户 ID（轻量多租户预留，本期均为 default）',
  `batch_id` BIGINT UNSIGNED NOT NULL COMMENT '逻辑外键→trace_batch',
  `item` VARCHAR(100) NOT NULL COMMENT '检测项目',
  `result` VARCHAR(20) NOT NULL COMMENT '合格/不合格/待检测',
  `value` VARCHAR(50) NULL DEFAULT NULL COMMENT '实测值',
  `standard` VARCHAR(50) NULL DEFAULT NULL COMMENT '标准限值',
  `tester` VARCHAR(50) NULL DEFAULT NULL COMMENT '检测机构/人',
  `test_date` DATE NOT NULL COMMENT '检测日期',
  PRIMARY KEY (`id`),
  KEY `idx_lab_batch` (`batch_id`),
  KEY `idx_trace_lab_test_tenant` (`tenant_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='农残检测记录表';

CREATE TABLE `trace_record` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `tenant_id` VARCHAR(32) NOT NULL DEFAULT 'default' COMMENT '租户 ID（轻量多租户预留，本期均为 default）',
  `batch_id` BIGINT UNSIGNED NOT NULL COMMENT '逻辑外键→trace_batch',
  `record_date` DATE NOT NULL COMMENT '记录日期',
  `content` VARCHAR(200) NOT NULL COMMENT '记录内容，如：滴灌施肥，追施水溶肥',
  PRIMARY KEY (`id`),
  KEY `idx_tr_batch` (`batch_id`),
  KEY `idx_trace_record_tenant` (`tenant_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='溯源生长记录表';

CREATE TABLE `trace_config` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `tenant_id` VARCHAR(32) NOT NULL DEFAULT 'default' COMMENT '租户 ID（轻量多租户预留，本期均为 default）',
  `batch_id` BIGINT UNSIGNED NOT NULL COMMENT '逻辑外键→trace_batch',
  `show_items` JSON NOT NULL COMMENT '展示项集合',
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_tc_batch` (`batch_id`),
  KEY `idx_trace_config_tenant` (`tenant_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='溯源展示配置表';

CREATE TABLE `trace_qrcode` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `tenant_id` VARCHAR(32) NOT NULL DEFAULT 'default' COMMENT '租户 ID（轻量多租户预留，本期均为 default）',
  `code` VARCHAR(50) NOT NULL COMMENT '{批次号}-{序号}',
  `batch_id` BIGINT UNSIGNED NOT NULL COMMENT '逻辑外键→trace_batch',
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '生成时间',
  `scan_count` INT NOT NULL DEFAULT 0 COMMENT '累计扫码次数',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_qr_code` (`code`),
  KEY `idx_qr_batch` (`batch_id`),
  CONSTRAINT `chk_qr_scan` CHECK (`scan_count` >= 0),
  KEY `idx_trace_qrcode_tenant` (`tenant_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='溯源二维码表';

CREATE TABLE `trace_snapshot` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `tenant_id` VARCHAR(32) NOT NULL DEFAULT 'default' COMMENT '租户 ID（轻量多租户预留，本期均为 default）',
  `batch_no` VARCHAR(30) NOT NULL COMMENT '批次号',
  `snapshot` JSON NOT NULL COMMENT '快照内容：产品/地块/园区/记录/环境/检测结果',
  `published_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '发布时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_snap_batch` (`batch_no`),
  KEY `idx_trace_snapshot_tenant` (`tenant_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='溯源扫码快照表';

CREATE TABLE `alert_rule` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `tenant_id` VARCHAR(32) NOT NULL DEFAULT 'default' COMMENT '租户 ID（轻量多租户预留，本期均为 default）',
  `name` VARCHAR(100) NOT NULL COMMENT '规则名称',
  `level` VARCHAR(20) NOT NULL COMMENT 'info/serious/urgent',
  `logic` VARCHAR(4) NOT NULL DEFAULT 'AND' COMMENT '条件关系 AND/OR',
  `enabled` TINYINT(1) NOT NULL DEFAULT 1 COMMENT '是否启用',
  PRIMARY KEY (`id`),
  KEY `idx_alert_rule_tenant` (`tenant_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='告警规则表';

CREATE TABLE `alert_rule_condition` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `tenant_id` VARCHAR(32) NOT NULL DEFAULT 'default' COMMENT '租户 ID（轻量多租户预留，本期均为 default）',
  `rule_id` BIGINT UNSIGNED NOT NULL COMMENT '逻辑外键→alert_rule',
  `metric` VARCHAR(30) NOT NULL COMMENT '监测指标',
  `op` VARCHAR(4) NOT NULL COMMENT '比较符 >= <= > <',
  `value` DECIMAL(10,2) NOT NULL COMMENT '阈值',
  `unit` VARCHAR(10) NOT NULL COMMENT '℃/%/ppm/min/袋',
  PRIMARY KEY (`id`),
  KEY `idx_arc_rule` (`rule_id`),
  KEY `idx_alert_rule_condition_tenant` (`tenant_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='告警规则条件表';

CREATE TABLE `alert_record` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `tenant_id` VARCHAR(32) NOT NULL DEFAULT 'default' COMMENT '租户 ID（轻量多租户预留，本期均为 default）',
  `code` VARCHAR(30) NOT NULL COMMENT '编号 AL-xxx',
  `level` VARCHAR(20) NOT NULL COMMENT 'info/serious/urgent',
  `type` VARCHAR(30) NOT NULL COMMENT '环境超限/设备离线/库存不足…',
  `title` VARCHAR(100) NOT NULL COMMENT '标题',
  `content` VARCHAR(500) NOT NULL COMMENT '描述',
  `device_id` BIGINT UNSIGNED NULL DEFAULT NULL COMMENT '逻辑外键→iot_device',
  `parcel_id` BIGINT UNSIGNED NULL DEFAULT NULL COMMENT '逻辑外键→farm_parcel',
  `rule_id` BIGINT UNSIGNED NULL DEFAULT NULL COMMENT '逻辑外键→alert_rule',
  `abnormal_value` VARCHAR(100) NULL DEFAULT NULL COMMENT '异常数值描述',
  `occurred_at` DATETIME NOT NULL COMMENT '发生时间',
  `status` VARCHAR(20) NOT NULL DEFAULT 'unhandled' COMMENT 'unhandled/dispatched/processing/archived',
  `claim_by` BIGINT UNSIGNED NULL DEFAULT NULL COMMENT '认领人→sys_user',
  `claim_time` DATETIME NULL DEFAULT NULL COMMENT '认领时间',
  `assigned_user_id` BIGINT UNSIGNED NULL DEFAULT NULL COMMENT '逻辑外键→sys_user（派单处理人）',
  `assigned_at` DATETIME NULL DEFAULT NULL COMMENT '派单时间',
  `opinion` VARCHAR(500) NULL DEFAULT NULL COMMENT '处理意见',
  `result` VARCHAR(30) NULL DEFAULT NULL COMMENT '已解决/误报/需现场维修',
  `is_read` TINYINT(1) NOT NULL DEFAULT 1 COMMENT '已读标记',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_alert_code` (`code`),
  KEY `idx_alert_device` (`device_id`),
  KEY `idx_alert_parcel` (`parcel_id`),
  KEY `idx_alert_status_time` (`status`, `occurred_at`),
  KEY `idx_alert_record_tenant` (`tenant_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='告警记录表';

CREATE TABLE `alert_step` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `tenant_id` VARCHAR(32) NOT NULL DEFAULT 'default' COMMENT '租户 ID（轻量多租户预留，本期均为 default）',
  `alert_id` BIGINT UNSIGNED NOT NULL COMMENT '逻辑外键→alert_record',
  `text` VARCHAR(200) NOT NULL COMMENT '节点文案',
  `time` DATETIME NULL DEFAULT NULL COMMENT '待办节点为 NULL',
  `done` TINYINT(1) NOT NULL DEFAULT 1 COMMENT '完成/待办',
  PRIMARY KEY (`id`),
  KEY `idx_as_alert` (`alert_id`),
  KEY `idx_alert_step_tenant` (`tenant_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='告警处理时间线表';

CREATE TABLE `sys_dict_type` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `tenant_id` VARCHAR(32) NOT NULL DEFAULT 'default' COMMENT '租户 ID（轻量多租户预留，本期均为 default）',
  `name` VARCHAR(50) NOT NULL COMMENT '分类名称',
  `code` VARCHAR(50) NOT NULL COMMENT '分类编码',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_dict_type_code` (`code`),
  KEY `idx_sys_dict_type_tenant` (`tenant_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='字典类型表';

CREATE TABLE `sys_dict_item` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `tenant_id` VARCHAR(32) NOT NULL DEFAULT 'default' COMMENT '租户 ID（轻量多租户预留，本期均为 default）',
  `type_id` BIGINT UNSIGNED NOT NULL COMMENT '逻辑外键→sys_dict_type',
  `label` VARCHAR(50) NOT NULL COMMENT '展示文案',
  `value` VARCHAR(50) NOT NULL COMMENT '存储值',
  `sort` INT NOT NULL DEFAULT 0 COMMENT '排序号',
  `enabled` TINYINT(1) NOT NULL DEFAULT 1 COMMENT '是否启用',
  PRIMARY KEY (`id`),
  KEY `idx_dict_item_type` (`type_id`),
  KEY `idx_sys_dict_item_tenant` (`tenant_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='字典项表';

CREATE TABLE `sys_log` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `tenant_id` VARCHAR(32) NOT NULL DEFAULT 'default' COMMENT '租户 ID（轻量多租户预留，本期均为 default）',
  `operator_id` BIGINT UNSIGNED NULL DEFAULT NULL COMMENT '逻辑外键→sys_user',
  `ip` VARCHAR(45) NULL DEFAULT NULL COMMENT '兼容 IPv6',
  `module` VARCHAR(50) NOT NULL COMMENT '操作模块',
  `content` VARCHAR(500) NOT NULL COMMENT '操作内容',
  `duration_ms` INT NOT NULL DEFAULT 0 COMMENT '耗时毫秒',
  `status` VARCHAR(20) NOT NULL DEFAULT 'success' COMMENT 'success/fail',
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '操作时间',
  PRIMARY KEY (`id`),
  KEY `idx_log_operator` (`operator_id`),
  KEY `idx_log_time` (`created_at`),
  KEY `idx_sys_log_tenant` (`tenant_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='操作日志表';



-- ================= 扩展表（多租户与平台能力） =================

CREATE TABLE `iot_device_group` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '分组 ID',
  `tenant_id` VARCHAR(32) NOT NULL DEFAULT 'default' COMMENT '租户 ID',
  `name` VARCHAR(50) NOT NULL COMMENT '分组名称',
  `parcel_id` BIGINT UNSIGNED NULL COMMENT '挂靠地块 ID（逻辑外键 → farm_parcel）',
  `device_type` VARCHAR(30) NULL COMMENT '分组设备类型：sensor/camera/controller',
  `sort` INT NOT NULL DEFAULT 0 COMMENT '排序号',
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_dg_parcel` (`parcel_id`),
  KEY `idx_iot_device_group_tenant` (`tenant_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='设备分组表';

CREATE TABLE `iot_strategy` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '策略 ID',
  `tenant_id` VARCHAR(32) NOT NULL DEFAULT 'default' COMMENT '租户 ID',
  `name` VARCHAR(100) NOT NULL COMMENT '策略名称',
  `trigger_metric` VARCHAR(30) NOT NULL COMMENT '触发指标：soilMoisture/temperature 等',
  `trigger_operator` VARCHAR(4) NOT NULL COMMENT '比较符：> < >= <= =',
  `trigger_value` DECIMAL(10,2) NOT NULL COMMENT '触发阈值',
  `action_device_id` BIGINT UNSIGNED NOT NULL COMMENT '执行设备 ID（逻辑外键 → iot_device）',
  `action_command` VARCHAR(30) NOT NULL COMMENT '执行指令：open-valve/close-valve/start/stop',
  `action_params` JSON NULL COMMENT '指令参数',
  `enabled` TINYINT(1) NOT NULL DEFAULT 1 COMMENT '是否启用',
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_strategy_device` (`action_device_id`),
  KEY `idx_iot_strategy_tenant` (`tenant_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='策略联动规则表';

CREATE TABLE `iot_command` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '指令 ID',
  `tenant_id` VARCHAR(32) NOT NULL DEFAULT 'default' COMMENT '租户 ID',
  `device_id` BIGINT UNSIGNED NOT NULL COMMENT '设备 ID（逻辑外键 → iot_device）',
  `command` VARCHAR(30) NOT NULL COMMENT '指令：start/stop/restart/open-valve/close-valve',
  `params` JSON NULL COMMENT '指令参数',
  `status` VARCHAR(20) NOT NULL DEFAULT 'pending' COMMENT 'pending/sent/acked/failed',
  `operator_id` BIGINT UNSIGNED NOT NULL COMMENT '操作人（逻辑外键 → sys_user）',
  `request_id` VARCHAR(64) NULL COMMENT '幂等号，24 小时内去重',
  `fail_reason` VARCHAR(200) NULL COMMENT '失败原因',
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '下发时间',
  `sent_at` DATETIME NULL COMMENT 'MQTT 下发时间',
  `acked_at` DATETIME NULL COMMENT '设备应答时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_cmd_request` (`request_id`),
  KEY `idx_cmd_device_time` (`device_id`, `created_at`),
  KEY `idx_iot_command_tenant` (`tenant_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='设备远程控制指令表';

CREATE TABLE `sys_file` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '文件 ID',
  `tenant_id` VARCHAR(32) NOT NULL DEFAULT 'default' COMMENT '租户 ID',
  `name` VARCHAR(255) NOT NULL COMMENT '原始文件名',
  `url` VARCHAR(500) NOT NULL COMMENT '对象存储访问地址',
  `size` BIGINT UNSIGNED NOT NULL COMMENT '字节数',
  `content_type` VARCHAR(100) NULL COMMENT 'MIME 类型',
  `biz_type` VARCHAR(30) NOT NULL COMMENT '业务类型：alert/repair/task/lab/trace',
  `uploader_id` BIGINT UNSIGNED NULL COMMENT '上传人（逻辑外键 → sys_user）',
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_file_biz` (`biz_type`),
  KEY `idx_sys_file_tenant` (`tenant_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='业务附件表';

CREATE TABLE `sys_config` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '配置 ID',
  `tenant_id` VARCHAR(32) NOT NULL DEFAULT 'default' COMMENT '租户 ID',
  `config_key` VARCHAR(100) NOT NULL COMMENT '配置键，如 device.offline.minutes',
  `config_value` VARCHAR(1000) NOT NULL COMMENT '配置值',
  `value_type` VARCHAR(20) NOT NULL DEFAULT 'string' COMMENT 'string/number/boolean/json',
  `description` VARCHAR(255) NULL COMMENT '配置说明',
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_config_key` (`tenant_id`, `config_key`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='系统参数配置表';

CREATE TABLE `third_party_config` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '配置 ID',
  `tenant_id` VARCHAR(32) NOT NULL DEFAULT 'default' COMMENT '租户 ID',
  `name` VARCHAR(100) NOT NULL COMMENT '第三方系统名称',
  `type` VARCHAR(30) NOT NULL COMMENT '类型：sms/map/weather/regulator',
  `base_url` VARCHAR(255) NULL COMMENT '接口基地址',
  `app_key` VARCHAR(100) NULL COMMENT '应用 Key（明文）',
  `app_secret` VARCHAR(255) NULL COMMENT '应用密钥（加密存储）',
  `enabled` TINYINT(1) NOT NULL DEFAULT 0 COMMENT '是否启用',
  `remark` VARCHAR(255) NULL COMMENT '备注',
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_tp_name` (`tenant_id`, `name`),
  KEY `idx_third_party_config_tenant` (`tenant_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='第三方接口配置表';

SET FOREIGN_KEY_CHECKS = 1;

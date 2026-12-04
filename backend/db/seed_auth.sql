-- 认证模块演示账号种子数据（与前端 src/mock/accountData.js 完全一致）
-- 密码均为 BCrypt 哈希（成本 10），库中不出现任何明文密码。
-- 执行方式：mysql -uroot -p < db/seed_auth.sql

USE agrismart;

-- 四类固定角色（对应 frontend src/utils/permission.js 的 ROLE_LABEL）
INSERT INTO sys_role (tenant_id, code, name, description, fixed)
VALUES ('default', 'super_admin', '超级管理员', '全系统所有功能完整访问与操作权限', 1),
       ('default', 'park_manager', '园区主管', '仅管辖园区内的业务管理功能', 1),
       ('default', 'farmer', '普通农户', '农户首页与执行类农事页面', 1),
       ('default', 'regulator', '监管人员', '农药台账、采收批次、农残检测只读', 1)
ON DUPLICATE KEY UPDATE name = VALUES(name),
                        description = VALUES(description),
                        fixed = VALUES(fixed);

-- 四个演示账号：admin/admin123、zy/manager123、zhangsan/farmer123、jianguan/regulator123
INSERT INTO sys_user (tenant_id, username, password, name, phone, avatar, email, intro, dept, enabled)
VALUES ('default', 'admin',
        '$2a$10$le5Aclm3agIi69ZhOtSfPOnukYSOPj1M/7GDTpL0xVayYKR98uqhy',
        '超级管理员·陈总', '13800000001', NULL, 'admin@agrismart.cn', '平台超级管理员', '平台管理部', 1),
       ('default', 'zy',
        '$2a$10$SSGBXl5l2yGrFlAkZOXwXeQR6U2ezrYfV1bygvKI6toY3AhRYNJG6',
        '园区主管·王管理', '13800000002', NULL, 'zy@agrismart.cn', '示范一号园区主管', '园区管理部', 1),
       ('default', 'zhangsan',
        '$2a$10$XZY3ah.9n8W9.sVmb5HKDeco6tlSGHhuEKcW8OgXaERxrig0Zlp5O',
        '农户·张大山', '13800000003', NULL, 'zhangsan@agrismart.cn', '示范一号园区农户', '种植组', 1),
       ('default', 'jianguan',
        '$2a$10$c/4vUqHaNLY.5E9MGXp3KuOHm36Wo/.HpVYBFjrCb6JVtfV5u2DxO',
        '监管员·李监管', '13800000004', NULL, 'jianguan@agrismart.cn', '质量安全监管员', '质量安全部', 1)
ON DUPLICATE KEY UPDATE password = VALUES(password),
                        name = VALUES(name),
                        phone = VALUES(phone),
                        email = VALUES(email),
                        dept = VALUES(dept),
                        enabled = VALUES(enabled);

-- 用户与角色关联
INSERT INTO sys_user_role (tenant_id, user_id, role_id)
SELECT 'default', u.id, r.id
  FROM sys_user u
  JOIN sys_role r ON r.code = 'super_admin'
 WHERE u.username = 'admin'
ON DUPLICATE KEY UPDATE tenant_id = VALUES(tenant_id);

INSERT INTO sys_user_role (tenant_id, user_id, role_id)
SELECT 'default', u.id, r.id
  FROM sys_user u
  JOIN sys_role r ON r.code = 'park_manager'
 WHERE u.username = 'zy'
ON DUPLICATE KEY UPDATE tenant_id = VALUES(tenant_id);

INSERT INTO sys_user_role (tenant_id, user_id, role_id)
SELECT 'default', u.id, r.id
  FROM sys_user u
  JOIN sys_role r ON r.code = 'farmer'
 WHERE u.username = 'zhangsan'
ON DUPLICATE KEY UPDATE tenant_id = VALUES(tenant_id);

INSERT INTO sys_user_role (tenant_id, user_id, role_id)
SELECT 'default', u.id, r.id
  FROM sys_user u
  JOIN sys_role r ON r.code = 'regulator'
 WHERE u.username = 'jianguan'
ON DUPLICATE KEY UPDATE tenant_id = VALUES(tenant_id);

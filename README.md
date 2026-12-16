# 陇禾数据管控平台 V1.0

基于 **Spring Boot 3 + Vue 3** 的智慧农业综合管理系统：物联设备监控、环境告警、农事生产、农资库存与质量溯源一体化管理平台。

## 技术栈

| 层 | 技术 |
|---|---|
| 后端 | Spring Boot 3.3 / Java 17 / JdbcTemplate / MySQL 8.0 / JWT |
| 前端 | Vue 3 / Vite / Element Plus / ECharts |
| 架构 | 前后端分离，RESTful API（90 个接口），RBAC 四角色权限 |

## 功能模块

- **工作台**：园区关键指标总览与实时告警
- **设备与物联**：设备台账、分组、远程控制、维修工单闭环（派单→接单→完工→验收）
- **视频监控 / GIS 地图**：多路摄像头分屏查看、园区点位分布
- **环境分析**：多地块、多指标 24 小时趋势对比
- **告警中心**：阈值规则配置 → 告警产生 → 认领 / 派单 / 处理 / 归档全流程留痕
- **农事管理**：地块大棚、农事计划、工单派发、执行打卡、农事台账
- **农资库存**：出入库登记，数据库事务级防超卖校验
- **质量溯源**：采收批次、农残检测、溯源二维码扫码追溯
- **系统管理**：用户、角色、操作日志、字典与参数配置

## 快速启动

### 1. 数据库

MySQL 8.0 创建 `agrismart` 库并导入表结构与初始数据（本地默认连接 `root / 123456`，可在 `backend/src/main/resources/application.yml` 修改）。

### 2. 后端（默认端口 8080）

```sh
cd backend
mvn package -DskipTests
java -jar target/agrismart-backend-1.0.0.jar
```

### 3. 前端（默认端口 5173）

```sh
npm install
npm run dev
```

浏览器访问 `http://localhost:5173`。

## 演示账号

| 角色 | 账号 / 密码 |
|---|--- |
| 超级管理员 | `admin / admin123` |
| 园区主管 | `zy / manager123` |
| 普通农户 | `zhangsan / farmer123` |
| 监管人员 | `jianguan / inspector123` |

## 接口约定

- 统一前缀 `/api/v1`，请求与响应均为 JSON
- 统一响应结构：`{ "code": 0, "message": "success", "data": ..., "timestamp": ... }`
- 认证：登录获取 JWT，后续请求携带 `Authorization: Bearer <token>`

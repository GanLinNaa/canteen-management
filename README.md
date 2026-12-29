# 食堂管理系统（Canteen Management System）

一个前后端分离的食堂管理系统，支持菜品管理（含配方自动计价、Excel 导入导出）、周食谱自动/手动生成、规则配置与周食谱导出。

## 技术栈

| 层 | 技术 |
| --- | --- |
| 后端 | Spring Boot 3.2 + Java 17 + MyBatis-Plus + MySQL 8.0 + Spring Security + JWT + EasyExcel + Hutool + Lombok |
| 前端 | Vue 3 + Vite + Element Plus + Pinia + Axios + Vue Router |
| 部署 | Docker + docker-compose（mysql / backend / frontend 三容器） |

## 功能清单

- **登录鉴权**：管理员账号密码登录，JWT 无状态鉴权，前端路由守卫，未登录自动跳转登录页。
- **菜品管理**：增删改查、类别筛选、名称模糊搜索、分页；配方明细动态增删行，**价格由配方自动计算**（`amount = quantity × unit_price`，`price = Σ amount`，后端计算落库、前端只读）。
- **Excel 导入导出**：模板下载（Sheet1 菜品基础信息 + Sheet2 配方明细）、`.xlsx` 上传批量入库（按菜品名称聚合配方并计算价格，返回成功/失败明细）、单菜品导出。
- **周食谱生成**：规则配置（餐次 × 类别 抽取数量）、每周定时自动生成、手动重新生成、随机抽取 + 同周去重（`maxRepeatPerWeek` 可配置）、菜品不足时告警补齐不崩溃。
- **周食谱编辑**：任意格子替换 / 删除 / 新增菜品，确认发布（draft → published）。
- **周食谱导出**：星期 × 餐次 二维表，含每日成本与每周总成本统计。

## 目录结构

```
canteen-management/
├── backend/                          # 后端 Spring Boot 项目
│   ├── Dockerfile
│   ├── pom.xml
│   └── src/main/
│       ├── java/com/canteen/
│       │   ├── CanteenApplication.java
│       │   ├── common/               # 统一返回、异常、常量、字典枚举
│       │   │   ├── constant/         # DishCategory / MealType / WeekMenuStatus
│       │   │   ├── exception/        # BusinessException / GlobalExceptionHandler
│       │   │   └── result/           # Result / PageResult
│       │   ├── config/               # MyBatis-Plus / CORS 配置
│       │   ├── security/             # SecurityConfig / JwtUtil / JwtAuthenticationFilter
│       │   ├── controller/           # Auth / Dish / MenuRule / WeekMenu / SysConfig / Health
│       │   ├── service/              # 业务层（含 DishExcelService / WeekMenuService）
│       │   ├── mapper/               # MyBatis-Plus Mapper
│       │   ├── entity/               # 实体类
│       │   ├── dto/                  # 请求对象
│       │   ├── vo/                   # 响应对象
│       │   ├── task/                 # 每周自动生成定时任务
│       │   └── util/                 # Excel 导入导出模型
│       └── resources/
│           └── application.yml
├── frontend/                         # 前端 Vue 项目
│   ├── Dockerfile
│   ├── nginx.conf
│   ├── package.json
│   ├── vite.config.js
│   └── src/
│       ├── api/                      # API 封装
│       ├── router/                   # 路由 + 守卫
│       ├── store/                    # Pinia
│       ├── utils/request.js          # Axios 封装
│       └── views/                    # Login / Layout / DishManage / RuleSetting / WeekMenu
├── deploy/mysql/init.sql             # 建库建表 + 初始化数据
├── docker-compose.yml
├── .env.example
└── README.md
```

## 数据库表

- `sys_user`：管理员（内置 admin 账号，密码 BCrypt 加密）
- `dish`：菜品（含由配方计算的价格）
- `dish_material`：配方明细（外键 dish_id）
- `menu_rule`：生成规则（餐次 + 类别 + 数量）
- `week_menu`：周食谱明细（week_start_date / day_of_week / meal_type / category / dish_id / status）
- `sys_config`：系统配置（自动生成 cron、maxRepeatPerWeek 等）

## 本地启动步骤

### 1. 初始化数据库

在 MySQL 8.0 中执行 `deploy/mysql/init.sql`（自动建库建表并写入 admin 账号、四类别、默认规则、系统配置）。

### 2. 启动后端

```bash
cd backend
# 修改 application.yml 中的数据库连接，或通过环境变量覆盖
mvn spring-boot:run
# 或打包运行
mvn package -DskipTests
java -jar target/canteen-backend.jar
```

后端默认端口 `8080`，健康检查：`http://localhost:8080/health`。

### 3. 启动前端

```bash
cd frontend
npm install
npm run dev
```

前端默认端口 `5173`，已配置 `/api` 代理到 `http://localhost:8080`。访问 `http://localhost:5173`。

## Docker 一键部署

```bash
# 在项目根目录
cp .env.example .env          # 按需修改 DB_PASSWORD / JWT_SECRET
docker-compose up -d --build
```

启动后：

- 前端：`http://localhost`
- 后端：`http://localhost:8080`（API 文档 `http://localhost:8080/doc.html`）
- MySQL：`localhost:3306`（数据挂载 `mysql_data` volume，重启不丢失）

> 首次启动 MySQL 会自动执行 `init.sql` 初始化数据。若要重新初始化，需先清空 volume：`docker-compose down -v`。

## 默认账号

| 用户名 | 密码 | 角色 |
| --- | --- | --- |
| admin | 123456 | ADMIN |

## 接口说明

### 认证

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| POST | `/api/auth/login` | 登录，返回 JWT token |

> 除登录、健康检查、文档接口外，其余接口需在请求头携带 `Authorization: Bearer <token>`。

### 菜品

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| GET | `/api/dish/page` | 分页查询（参数 pageNum/pageSize/name/category） |
| GET | `/api/dish/{id}` | 查询详情（含配方） |
| POST | `/api/dish` | 新增菜品（含配方，价格自动计算） |
| PUT | `/api/dish` | 编辑菜品 |
| DELETE | `/api/dish/{id}` | 删除菜品（被周食谱引用时提示） |
| GET | `/api/dish/list/{category}` | 查询某类别启用菜品（供替换选择） |
| GET | `/api/dish/template` | 下载导入模板 |
| POST | `/api/dish/import` | 上传 .xlsx 批量导入 |
| GET | `/api/dish/export/{id}` | 导出单个菜品配方 |

### 规则

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| GET | `/api/rule/list` | 查询全部规则 |
| POST | `/api/rule/save` | 保存规则（整体覆盖） |
| GET | `/api/rule/dict` | 餐次 + 类别字典 |

### 周食谱

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| GET | `/api/week-menu/list` | 查询某周食谱（参数 weekStartDate） |
| POST | `/api/week-menu/generate` | 生成指定周（默认下一周） |
| POST | `/api/week-menu/edit-cell` | 编辑某格（替换/新增/删除） |
| POST | `/api/week-menu/publish` | 发布某周食谱 |
| GET | `/api/week-menu/export` | 导出周食谱 Excel |

### 统一返回结构

```json
{ "code": 200, "msg": "操作成功", "data": { } }
```

分页结构：`data` 内包含 `pageNum / pageSize / total / pages / records`。

## 关键设计说明

1. **价格自动计算**：配方材料 `amount = quantity × unit_price`（保留 2 位小数），菜品 `price = Σ amount`，全部在后端 Service 层计算并落库，前端仅只读展示。
2. **字典/枚举扩展**：类别（荤/半荤/素/汤）、餐次（早/中/晚）、单位、状态均以枚举/字典维护，新增类别只需扩展 `DishCategory` 枚举与 `init.sql` 初始化数据。
3. **RBAC 预留**：`sys_user.role` 字段已预留，当前单管理员角色；Spring Security 已接入，后续可通过 `hasRole` / `@PreAuthorize` 扩展细粒度权限。
4. **定时任务**：每周自动生成时间存于 `sys_config.auto_generate_cron`（默认 `0 0 23 ? * SUN`），任务每 10 分钟检查 cron 是否命中，动态生效无需重启。
5. **去重配置**：`sys_config.max_repeat_per_week` 控制同一菜品每周最大出现次数（默认 1）。

## 验收对照

- ✅ `docker-compose up` 后访问前端可登录（admin/123456）
- ✅ 新建菜品（含配方），价格自动等于配方合计
- ✅ 编辑菜品可点「＋」添加材料，价格实时更新
- ✅ 导入 Excel 模板批量创建菜品
- ✅ 设置每餐每类数量规则
- ✅ 手动生成 / 定时自动生成一周食谱
- ✅ 对生成结果进行替换 / 删除 / 新增编辑
- ✅ 导出周食谱 Excel（含成本统计）
- ✅ 重启容器数据不丢失（MySQL 挂载 volume）

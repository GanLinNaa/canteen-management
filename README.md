# 食堂管理系统（Canteen Management System）

一个前后端分离的食堂管理系统：支持菜品与配方管理（价格自动计算、Excel 批量导入导出）、按餐次/类别配置抽取规则、周食谱自动/手动生成与编辑发布、季度批量生成/发布/导出，以及数据概览工作台。

## 技术栈

| 层 | 技术 |
| --- | --- |
| 后端 | Spring Boot 3.2 + Java 17 + MyBatis-Plus + MySQL 8.0 + Spring Security + JWT + EasyExcel + Hutool + Lombok |
| 前端 | Vue 3 + Vite + Element Plus + Pinia + Axios + Vue Router |
| 部署 | Docker + docker-compose（mysql / backend / frontend 三容器） |

## 功能清单

- **数据概览（工作台）**：菜品总数/启停用统计、本周食谱状态与预计成本、季度发布进度、快捷入口，登录后即可总览。
- **登录鉴权**：管理员账号密码登录，JWT 无状态鉴权，前端路由守卫，未登录自动跳转登录页。
- **菜品管理**：增删改查、类别筛选、名称模糊搜索、分页；配方明细动态增删行，**价格由配方自动计算**（`amount = quantity × unit_price`，`price = Σ amount`，后端计算落库、前端只读）；统计卡片显示全量菜品总数/启用/停用（不受分页筛选影响）；参数校验（类别合法、用量 > 0、单价 ≥ 0、名称不重复）。
- **Excel 导入导出**：模板下载（Sheet1 菜品基础信息 + Sheet2 配方明细）、`.xlsx` 上传批量入库（按菜品名称聚合配方并计算价格，同名菜品覆盖更新，返回成功/失败明细与原因）、单菜品导出配方（材料名称/用量/单位/单位价格/小计 + 合计行）。
- **规则设置**：餐次（早/中/晚）× 类别（荤/半荤/素/汤）抽取数量配置，实时显示每餐总数与每天/每周预计菜品数。
- **周食谱生成**：手动生成指定周、每周定时自动生成下一周；随机抽取 + 同周去重（`maxRepeatPerWeek` 可配置）；菜品不足时告警并尽量补齐（不会报错崩溃）。
- **周食谱查看与编辑**：行=餐次、列=星期的网格视图，单元格按类别着色，支持任意格子替换 / 删除 / 新增；顶部显示本周菜品数、预计总成本、日均成本，列头显示每日成本；严格校验菜品类别与目标格子类别一致。
- **发布 / 撤回发布**：确认发布（draft → published）后锁定编辑与重新生成；支持撤回发布（published → draft）后再编辑或重新生成。
- **周食谱导出**：星期 × 餐次二维表（菜品名称 + 类别），底部含每日成本合计与本周总成本，带样式、合并标题、自动换行。
- **季度管理**：管理员可新建季度并选择**起始周 / 结束周**（自动对齐到周一，支持周选择器），校验范围不重叠/不同名/最多 60 周；季度卡片展示各周状态徽章、进度条、菜品数与成本；支持按季度批量生成（自动跳过已发布周）、一键发布、一键撤回发布、导出季度 Excel（季度汇总 + 食谱明细 两个 Sheet）；点击周徽章可跳转到对应周的周食谱。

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
│       │   ├── controller/           # Auth / Dish / MenuRule / WeekMenu / Quarter / SysConfig / Health
│       │   ├── service/              # 业务层（Dish / DishExcel / WeekMenu / Quarter / MenuRule / SysConfig / Auth）
│       │   ├── mapper/               # MyBatis-Plus Mapper
│       │   ├── entity/               # 实体类（含 Quarter）
│       │   ├── dto/                  # 请求对象
│       │   ├── vo/                   # 响应对象（含 QuarterVO / QuarterWeekVO / QuarterGenerateVO）
│       │   ├── task/                 # 每周自动生成定时任务
│       │   └── util/                 # Excel 导入导出模型（DishImportRow / MaterialImportRow / DishExportRow）与 ExcelStyleUtil
│       └── resources/
│           └── application.yml
├── frontend/                         # 前端 Vue 项目
│   ├── Dockerfile
│   ├── nginx.conf
│   ├── package.json
│   ├── vite.config.js
│   └── src/
│       ├── api/                      # API 封装（含菜品统计、季度、撤回发布）
│       ├── router/                   # 路由 + 守卫
│       ├── store/                    # Pinia
│       ├── utils/request.js          # Axios 封装
│       └── views/                    # Login / Layout / Dashboard / DishManage / RuleSetting / QuarterManage / WeekMenu
├── deploy/mysql/init.sql             # 建库建表 + 初始化数据
├── docker-compose.yml
├── .env.example
└── README.md
```

## 数据库表

- `sys_user`：管理员（内置 admin 账号，密码 BCrypt 加密）
- `dish`：菜品（含由配方计算的价格）
- `dish_material`：配方明细（dish_id 关联菜品）
- `menu_rule`：生成规则（餐次 + 类别 + 数量，唯一索引 `uk_meal_category`）
- `week_menu`：周食谱明细（week_start_date / day_of_week / meal_type / category / dish_id / dish_name / status）
- `quarter`：季度（name / start_week_date / end_week_date / remark）
- `sys_config`：系统配置（`auto_generate_cron`、`max_repeat_per_week`）

## 本地启动步骤

### 1. 初始化数据库

在 MySQL 8.0 中执行 `deploy/mysql/init.sql`（自动建库建表并写入 admin 账号、默认规则、系统配置）。

### 2. 启动后端

```bash
cd backend
# 按本机 MySQL 修改 src/main/resources/application.yml，或通过环境变量覆盖：
#   DB_HOST / DB_PORT / DB_NAME / DB_PASSWORD
mvn spring-boot:run
# 或打包运行
mvn package -DskipTests
java -jar target/canteen-backend.jar
```

后端默认端口 `8080`，健康检查：`http://localhost:8080/health`。

> 注意 JDBC 连接串的字符集参数应为 `characterEncoding=utf-8`（不是 `utf8mb4`，否则 MySQL Connector/J 报 `Unsupported character encoding 'utf8mb4'`）。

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
- 后端：`http://localhost:8080`
- MySQL：`localhost:3306`（数据挂载 `mysql_data` volume，重启不丢失）

> 首次启动 MySQL 会自动执行 `init.sql` 初始化数据。若要重新初始化，需先清空 volume：`docker-compose down -v`。

## 默认账号

| 用户名 | 密码 | 角色 |
| --- | --- | --- |
| admin | 123456 | ADMIN |

## 接口说明

> 除登录、健康检查外，其余接口需在请求头携带 `Authorization: Bearer <token>`。

### 认证

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| POST | `/api/auth/login` | 登录，返回 JWT token |

### 菜品

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| GET | `/api/dish/page` | 分页查询（参数 pageNum/pageSize/name/category） |
| GET | `/api/dish/stats` | 菜品统计（total / enabled / disabled） |
| GET | `/api/dish/{id}` | 查询详情（含配方） |
| POST | `/api/dish` | 新增菜品（含配方，价格自动计算；校验类别/用量>0/单价≥0/名称唯一） |
| PUT | `/api/dish` | 编辑菜品（价格重算） |
| DELETE | `/api/dish/{id}` | 删除菜品（被周食谱引用时返回 409） |
| GET | `/api/dish/list/{category}` | 查询某类别启用菜品（供替换选择） |
| GET | `/api/dish/template` | 下载导入模板 |
| POST | `/api/dish/import` | 上传 .xlsx 批量导入（同名覆盖，返回 successCount/failCount/failMessages） |
| GET | `/api/dish/export/{id}` | 导出单个菜品配方 |

### 规则

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| GET | `/api/rule/list` | 查询全部规则 |
| POST | `/api/rule/save` | 保存规则（整体覆盖，物理删除旧规则后重新插入） |
| GET | `/api/rule/dict` | 餐次 + 类别字典 |

### 周食谱

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| GET | `/api/week-menu/list` | 查询某周食谱（参数 weekStartDate，缺省本周） |
| POST | `/api/week-menu/generate` | 生成指定周（缺省下一周；已发布周返回 409；草稿覆盖重生成） |
| POST | `/api/week-menu/edit-cell` | 编辑某格（替换/新增/删除；已发布周返回 409；类别必须匹配） |
| POST | `/api/week-menu/publish` | 发布某周食谱（无可发布草稿返回 400） |
| POST | `/api/week-menu/unpublish` | 撤回发布某周食谱（未发布返回 400） |
| GET | `/api/week-menu/export` | 导出周食谱 Excel |

### 季度

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| GET | `/api/quarter/list` | 季度列表（含各周状态、进度、菜品数与成本统计） |
| GET | `/api/quarter/{id}` | 季度详情 |
| POST | `/api/quarter` | 新建季度（name / startWeekDate / endWeekDate / remark） |
| PUT | `/api/quarter` | 修改季度 |
| DELETE | `/api/quarter/{id}` | 删除季度（仅删除季度配置，周食谱保留） |
| POST | `/api/quarter/{id}/generate` | 批量生成季度内未发布周（已发布周跳过），返回周数/菜品数与警告 |
| POST | `/api/quarter/{id}/publish` | 一键发布季度内所有草稿周 |
| POST | `/api/quarter/{id}/unpublish` | 一键撤回发布季度内已发布周 |
| GET | `/api/quarter/{id}/export` | 导出季度 Excel（Sheet1 季度汇总 + Sheet2 食谱明细） |

### 其他

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| GET | `/api/config/all` | 查询系统配置 |
| GET | `/health` | 健康检查 |

### 统一返回结构

```json
{ "code": 200, "msg": "操作成功", "data": { } }
```

分页结构：`data` 内包含 `pageNum / pageSize / total / pages / records`。

错误码约定：`400` 参数/业务校验失败、`401` 未登录或登录过期、`403` 无权限、`404` 资源不存在、`409` 资源冲突（重名/被引用/已发布锁定/季度重叠）、`500` 系统异常。

## 关键设计说明

1. **价格自动计算**：配方材料 `amount = quantity × unit_price`（保留 2 位小数），菜品 `price = Σ amount`，全部在后端 Service 层计算并落库，前端仅只读展示。
2. **字典/枚举扩展**：类别（荤/半荤/素/汤）、餐次（早/中/晚）、状态均以枚举维护，新增类别只需扩展 `DishCategory` 枚举与 `init.sql` 初始化数据。
3. **RBAC 预留**：`sys_user.role` 字段已预留，当前单管理员角色；Spring Security 已接入，后续可通过 `hasRole` / `@PreAuthorize` 扩展细粒度权限。
4. **定时任务**：每周自动生成时间存于 `sys_config.auto_generate_cron`（默认 `0 0 23 ? * SUN`）。任务每 10 分钟检查一次，在「过去 10 分钟窗口」内查找 cron 触发点并防重复执行，修改配置后动态生效无需重启。
5. **去重与补足**：`sys_config.max_repeat_per_week` 控制同一菜品每周最大出现次数（默认 1）；去重后可选菜品不足时，从全部启用菜品中补足本餐数量并给出聚合后的警告（按类别去重提示）。
6. **发布状态流转**：`draft` 可编辑/重新生成；`published` 锁定编辑与重新生成，仅可导出或撤回发布；季度批量生成自动跳过 `published` 周。
7. **季度校验**：起止周自动对齐到周一；结束周不得早于起始周；单季度最多 60 周；周范围不得与已有季度重叠（409）；名称不得重复（409）。
8. **导出样式**：统一使用 `ExcelStyleUtil`（浅橙表头加粗、细边框、自动换行、固定列宽）；周食谱导出为合并标题 + 星期×餐次矩阵 + 每日成本合计 + 本周总成本；季度导出为「季度汇总」+「食谱明细」两个 Sheet。

## 已测试项

- ✅ 登录（正确/错误密码）、未登录访问受保护接口被拒
- ✅ 菜品新增/编辑/删除、配方重算、重名/非法类别/负用量/负单价/空配方校验、分页/筛选/搜索
- ✅ Excel 模板下载、批量导入（合法行入库、非法行返回原因、重复导入覆盖不新增）、单菜品导出
- ✅ 规则保存（可重复保存无残留）
- ✅ 周食谱生成（按规则足量生成、菜品不足告警并补齐）、格子替换/新增/删除、类别不匹配校验、发布/撤回发布、已发布锁定、导出 Excel
- ✅ 季度新建/编辑/删除、范围重叠/重名/超周数校验、批量生成跳过已发布、一键发布、一键撤回、导出双 Sheet
- ✅ 前端 `npm run build`、后端 `mvn package -DskipTests` 构建通过

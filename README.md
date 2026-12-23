# 樱绘阁 · SakuraMall 动漫商城管理系统

基于 **Spring Boot 3 + Vue 3 + MySQL 8 + shadcn-vue** 构建的前后端分离动漫商城与运营管理系统，涵盖**正版游戏**、**正版番剧**与**官方周边**三大品类，支持数字激活码即时发卡与实体周边物流发货差异化履约。

## 技术栈

- **前端**：Vue 3.5 + TypeScript + Vite 7 + Pinia + Vue Router 4 + Tailwind CSS v4 + **shadcn-vue（Reka UI + Lucide）** + ECharts
- **视觉体系**：樱花粉温润纸质浅色主题（`#FDF6F8` / `#F4728D`）与樱夜暗色模式（`#17131E` / `#FFA8C0`），无 FOUC 主题持久化
- **后端**：Spring Boot 3.3.5 + Java 17 + Spring Security (JWT) + Spring Data JPA + Flyway + SpringDoc OpenAPI
- **数据库**：MySQL 8.0（自动建库 `sakuramall`，Flyway 自动初始化 11 张表与 18 款精选动漫商品）

## 核心功能

### C 端动漫商城 (`/`)
- **三大品类专区与检索**：支持正版游戏（`GAME`）、正版番剧（`ANIME`）、官方周边（`MERCH`）、二级分类、热门 IP 系列、履约方式、价格区间与多维排序。
- **结构化作品规格与社区评价**：商品详情页随品类动态展示游戏平台/发行商、番剧制作社/集数/媒介或周边比例/材质/现货状态；支持 1~5 星评分与评论实时聚合。
- **差异化履约闭环**：
  - **数字商品（游戏 / 数字番剧）**：免填收货地址结算，模拟支付成功后自动生成唯一 `SKM-XXXX-XXXX-XXXX` 激活码并立即交付，归档至个人中心「我的激活码库」支持一键复制。
  - **实体周边（手办 / 画集 / 蓝光盒装）**：支持多收货地址选择与下单内即时新增；支付后由后台填写物流公司与单号发货，用户前台查看单号并确认收货。

### B 端管理后台 (`/admin`)
- **运营仪表盘**：累计成交额、订单数、在售商品、低库存预警 KPI；近 7 日成交额/订单量 ECharts 双轴趋势图与三大品类营收占比分析；最近订单与热销/低库存监控。
- **商品与分类管理**：多条件检索、快捷上下架与首页精选开关、品类专属动态参数表单，支持**本地封面图片上传（`/api/v1/admin/upload`）**与多图集维护。
- **订单管理**：履约模式与状态筛选、侧边详情抽屉（含状态流转日志与激活码核验）、弹窗填写物流公司与单号发货。
- **用户与评价管理**：账号启停、角色切换（防禁用当前登录管理员保护）及商品评价审核删除。

## 快速启动

### 1. 启动后端（Spring Boot 3 + MySQL 8）
确保本机 MySQL 8 已启动，在 `server/` 目录核对 `.env`（可参考 `server/.env.example`）：

```bash
cd server
mvn spring-boot:run
```

首次启动会自动创建 `sakuramall` 数据库并执行 Flyway `V1__schema.sql` 与 `V2__seed.sql`。
- 后端地址：`http://localhost:8083`
- 接口文档：`http://localhost:8083/swagger-ui/index.html`

### 2. 启动前端（Vue 3 + Vite）

```bash
npm install
npm run dev
```

- 前台商城：`http://localhost:3000/`
- 管理后台：`http://localhost:3000/admin`

## 演示账号（登录页支持一键填入）

| 角色 | 用户名 | 密码 | 说明 |
|---|---|---|---|
| 普通用户 | `demo` | `123456` | 内置收货地址、收藏、购物车与已购激活码示例 |
| 管理员 | `admin` | `admin123` | 拥有 `/admin` 全部运营管理权限 |

## 质量校验命令

```bash
# 后端单元测试与打包
cd server && mvn test

# 前端类型检查与生产构建
npm run lint && npm run build
```

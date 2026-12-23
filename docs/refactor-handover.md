# 樱绘阁 · SakuraMall 重构交接文档

- **完成日期**：2026-12-20
- **技术栈**：Spring Boot 3.3.5 (Java 17) + Vue 3.5 + TypeScript + Vite 7 + Tailwind CSS v4 + shadcn-vue (Reka UI) + ECharts + MySQL 8 + Flyway

## 关键改动范围

1. **后端彻底去 EcoLink 化 (`server/`)**
   - 包名迁移至 `com.sakuramall.server`，Maven 坐标 `com.sakuramall:sakura-server:1.0.0`，数据库 `sakuramall`（`createDatabaseIfNotExist=true`）。
   - Flyway 重写为 `V1__schema.sql`（11 张表，新增 `product_reviews` 及商品 `product_type`/`delivery_type`/`ip_series`/`spec_meta`、订单 `delivery_mode`/`tracking_*`、订单项 `digital_code`）与 `V2__seed.sql`（4 账号、9 分类、18 商品、7 历史订单、16 评价）。
   - 新增差异化履约（数字商品支付自动生成 `SKM-*` 激活码直达 `COMPLETED`，实体周边待后台 `/admin/orders/{id}/ship` 填单发货与用户确认收货）、后台仪表盘 7 日趋势与品类统计、用户管理、评价管理及 `/api/v1/admin/upload` 本地上传与 `/uploads/**` 映射。
2. **本地高清图库 (`public/images/`)**
   - 18 张商品图（`products/*.jpg`）+ 1 张首页主视觉（`hero/sakura-hero.jpg`）+ `public/favicon.svg`，全部校验为有效图片、零外链依赖。
3. **前端组件体系与页面重塑 (`src/`)**
   - 引入 `shadcn-vue`（`components.json` + 19 组 `src/components/ui/**`）与 `xingranya-home` 同源樱花粉浅/暗双主题 Token（浅色 `#FDF6F8` / `#F4728D`，樱夜暗色 `#17131E` / `#FFA8C0`）。
   - 重写 9 个 C 端页面（`src/views/*.vue`）与 B 端管理后台（`src/layouts/AdminLayout.vue` + 7 个 `src/views/admin/*.vue`）。

## 实测结论

- **后端测试**：`cd server && mvn package` 通过（4/4 单元测试通过）。
- **数据库与启动**：本机 MySQL 8 连接正常，Flyway V1/V2 迁移与 Hibernate `validate` 通过。
- **端到端 API 联调**：7/7 全绿（检索、JWT 403 鉴权、纯数字发码、实体发货与确认收货、评价与均分重算、仪表盘趋势、Multipart 封面上传回显）。
- **前端构建与浏览器巡检**：`npm run build` 通过（0 TS 错误）；Playwright 无头巡检 1440px 与 390px 视口下浅/暗双主题零裂图、零横向溢出、`CONSOLE_ERRORS=0`、`PAGE_ERRORS=0`。

## 启动方式

```bash
# 后端（端口 8083）
cd server && mvn spring-boot:run
# 前端（端口 3000）
npm run dev
```

演示账号：普通用户 `demo / 123456`，管理员 `admin / admin123`。

# 开发进度追踪

**项目**：Pose拍鸭 后端系统
**更新时间**：2025年5月
**技术栈**：Next.js 14 + Fastify 4 + PostgreSQL 16 + Redis 7 + Prisma 5

---

## 总体进度

| 模块 | 状态 | 完成度 | 说明 |
|------|------|--------|------|
| 项目基础结构 | ✅ 完成 | 100% | pnpm 工作区 + Docker |
| 数据库 Schema | ✅ 完成 | 100% | Prisma + PostgreSQL |
| Fastify API | ✅ 基础完成 | 75% | 核心路由已实现，支付待接入 |
| Next.js 管理后台 | ✅ 基础完成 | 60% | 只读列表，写操作待实现 |
| 支付对接 | ⏳ 待开发 | 0% | 微信支付 + 支付宝 |
| 阿里云 OSS 集成 | ⏳ 待开发 | 0% | 图片上传 + CDN |
| 单元测试 | ⏳ 待开发 | 0% | — |
| CI/CD | ⏳ 待开发 | 0% | GitHub Actions + ECS |

---

## 已完成

### 基础架构
- [x] pnpm monorepo 工程结构（`apps/api`、`apps/admin`）
- [x] `docker-compose.yml`：PostgreSQL 16 + Redis 7，含健康检查
- [x] `.env.example`：数据库、JWT、OSS、支付等所有环境变量模板
- [x] `.npmrc`：`shamefully-hoist=true` 确保 Prisma Client 在 monorepo 中正确解析

### 数据库层（`prisma/schema.prisma`）
- [x] `Pose` 表：category / subcategory / level / thumbnailUrl / overlayUrl / tags / sortOrder / isPremium
- [x] `User` 表：phone（唯一索引）
- [x] `Membership` 表：userId 外键 + expiresAt
- [x] 枚举 `Level`：BASIC / PREMIUM
- [x] 索引优化：`(category, level)`、`updatedAt`、`userId`

### Fastify API（`apps/api`）

#### 插件层
- [x] `prismaPlugin`：PrismaClient 注入 Fastify 实例，onClose 钩子自动断开连接
- [x] `redisPlugin`：@fastify/redis 注入，供所有路由使用缓存

#### Pose 路由（`/api/v1`）
- [x] `GET /api/v1/poses`：Pose 列表，支持 `category` / `level` 筛选 + 分页，**Redis 缓存 5 分钟**
- [x] `GET /api/v1/poses/updates`：增量更新接口（`?since=ISO时间戳`），仅返回变更数据
- [x] `GET /api/v1/categories`：分类汇总列表，**Redis 缓存 10 分钟**

#### 鉴权路由（`/api/v1/auth`）
- [x] `POST /api/v1/auth/register`：手机号注册（正则校验 ^1[3-9]\d{9}$），返回 JWT（30天有效）
- [x] `POST /api/v1/auth/login`：手机号登录，返回 JWT

#### 会员路由（`/api/v1/membership`，JWT 鉴权）
- [x] `GET /api/v1/membership/status`：查询当前用户会员状态和到期时间
- [x] `POST /api/v1/membership/subscribe`：创建订阅（monthly/yearly），expiresAt 自动计算

### Next.js 管理后台（`apps/admin`）
- [x] 侧边栏导航布局（数据看板 / Pose 管理 / 用户管理）
- [x] 根路由重定向到 `/dashboard`
- [x] **数据看板**：Pose 总数（含高级占比）、注册用户数、有效会员数 + 转化率
- [x] **Pose 管理**：列表展示分类、子分类、等级标签（高级/基础）、标签、排序、更新时间
- [x] **用户管理**：手机号、会员状态标签（会员/普通）、到期时间、注册时间
- [x] **Route Handler** `GET/POST /api/poses`：供外部或前端调用

---

## 待开发

### 高优先级

- [ ] **支付对接**：`membership/subscribe` 接入微信支付 / 支付宝，验证 `paymentToken`
- [ ] **阿里云 OSS**：Pose 图片上传接口，后端生成预签名 URL，客户端直传
- [ ] **短信验证码**：登录增加 OTP 验证（当前仅凭手机号登录，不安全）
- [ ] **缓存失效**：Pose 数据更新后主动清除相关 Redis key（当前依赖 TTL 过期）
- [ ] **管理后台鉴权**：Next.js admin 增加登录页，保护所有 `/dashboard/*` 路由

### 中优先级

- [ ] **Pose 写操作**：管理后台支持新增 / 编辑 / 删除 / 批量排序 Pose
- [ ] **OSS 上传组件**：管理后台图片上传 UI（WebP 格式验证）
- [ ] **分页**：管理后台列表超过 200 条时加分页
- [ ] **限流**：Fastify 接入 `@fastify/rate-limit`，防止接口被刷
- [ ] **单元测试**：Fastify 路由测试 + Prisma 集成测试

### 低优先级

- [ ] CI/CD：GitHub Actions 自动构建 + 部署到阿里云 ECS
- [ ] 日志收集：接入阿里云 SLS
- [ ] 监控告警：接入阿里云 ARMS

---

## 技术债务

| 问题 | 说明 | 优先级 |
|------|------|--------|
| 管理后台无鉴权 | 任何人可访问 /admin，上线前必须修复 | 🔴 高 |
| 支付 Token 未验证 | subscribe 路由 TODO 占位，无实际安全校验 | 🔴 高 |
| 仅手机号登录（无 OTP） | 任意手机号可登录或注册，存在安全风险 | 🔴 高 |
| 缓存依赖 TTL | Pose 更新后需等 5 分钟才生效，应主动失效 | 🟡 中 |

---

## 项目结构

```
pose-camera-android/
├── prisma/
│   └── schema.prisma          # 数据库 Schema（Pose / User / Membership）
├── apps/
│   ├── api/                   # Fastify REST API（Android 客户端）
│   │   └── src/
│   │       ├── server.ts
│   │       ├── plugins/
│   │       │   ├── prisma.ts
│   │       │   └── redis.ts
│   │       └── routes/
│   │           ├── poses.ts
│   │           ├── auth.ts
│   │           └── membership.ts
│   └── admin/                 # Next.js 管理后台
│       ├── app/
│       │   ├── (dashboard)/
│       │   │   ├── dashboard/page.tsx
│       │   │   ├── poses/page.tsx
│       │   │   └── users/page.tsx
│       │   └── api/poses/route.ts
│       └── lib/prisma.ts
├── docker-compose.yml
├── package.json               # 根工作区 + Prisma 脚本
├── pnpm-workspace.yaml
└── docs/
    ├── development/
    │   └── TECHNICAL_DESIGN.md
    └── progress/
        └── PROGRESS_TRACKER.md  ← 本文件
```

---

## 快速启动

```bash
# 1. 启动基础设施
docker-compose up -d

# 2. 复制环境变量
cp .env.example .env  # 填写 JWT_SECRET 等配置

# 3. 安装依赖
pnpm install

# 4. 初始化数据库
pnpm db:migrate

# 5. 启动 API
pnpm api:dev      # http://localhost:3001

# 6. 启动管理后台
pnpm admin:dev    # http://localhost:3000
```

---

*最后更新：2025-05-01*

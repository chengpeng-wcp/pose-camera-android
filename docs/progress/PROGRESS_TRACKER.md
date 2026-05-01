# 开发进度追踪

**项目**：Pose拍鸭
**更新时间**：2026年5月
**技术栈**：
- **Android**：Kotlin + Jetpack Compose + CameraX + Hilt + Room + Retrofit + Coil
- **后端**：Next.js 14 + Fastify 4 + PostgreSQL 16 + Redis 7 + Prisma 5

---

## 总体进度

| 模块 | 状态 | 完成度 | 说明 |
|------|------|--------|------|
| Android 工程基础结构 | ✅ 完成 | 100% | Gradle + Version Catalog + Debug 联调配置 |
| Android 数据层 | ✅ 完成 | 100% | Room + Retrofit + DataStore |
| Android 相机 + Pose 叠加 | ✅ 完成 | 100% | CameraX + PoseOverlayView |
| Android Pose 库 UI | ✅ 完成 | 100% | 底部弹层 + 分类筛选 + 会员锁 |
| Android 登录页 | ✅ 完成 | 100% | 手机号登录/注册 |
| 后端基础结构 | ✅ 完成 | 100% | pnpm 工作区 + Docker |
| 数据库 Schema | ✅ 完成 | 100% | Prisma + PostgreSQL |
| Fastify API | ✅ 基础完成 | 75% | 核心路由已实现，支付待接入 |
| Next.js 管理后台 | ✅ 基础完成 | 60% | 只读列表，写操作待实现 |
| 支付对接 | ⏳ 待开发 | 0% | 微信支付 + 支付宝 |
| 阿里云 OSS 集成 | ⏳ 待开发 | 0% | 图片上传 + CDN |
| 单元测试 | ⏳ 待开发 | 0% | — |
| CI/CD | ⏳ 待开发 | 0% | GitHub Actions + ECS |

---

## 已完成

### Android 客户端（`android/`）

#### 工程结构
- [x] Gradle Version Catalog（`gradle/libs.versions.toml`）统一管理所有依赖版本
- [x] Hilt 依赖注入（`NetworkModule` + `DatabaseModule`）
- [x] `applicationId` / namespace：`com.pose.camera`
- [x] `PoseCameraApp`（@HiltAndroidApp）+ `MainActivity`（enableEdgeToEdge）
- [x] Compose Navigation：`AppNavigation`（`Routes.CAMERA` / `Routes.LOGIN`）

#### 本地调试（不接后端 / 真机联调）
- [x] 联调说明文档：`docs/development/LOCAL_DEBUG.md`（adb reverse、`local.properties`、日志标签）
- [x] Debug `BuildConfig`：`BASE_URL`（默认 `http://127.0.0.1:3001/`，可由 `android/local.properties` 的 `pose.debug.baseUrl` 覆盖）
- [x] Debug 可选内置 Pose：`USE_LOCAL_POSE_ASSETS`（默认 true；`pose.debug.localPoses=false` 关闭），`LocalPoseDevSeed` + `drawable-nodpi` 示例图写入 Room，便于离线看图库
- [x] Debug 合并 `src/debug/AndroidManifest.xml`：`usesCleartextTraffic`（仅本地 HTTP）
- [x] `android/local.properties.example`：模拟器 `10.0.2.2` 等示例

#### 数据层
- [x] **Remote**：`ApiService`（Retrofit）— poses / categories / auth / membership 全部端点
- [x] **Room**：`PoseEntity` + `PoseDao`（upsert、flow 查询、增量更新时间戳）+ `PoseDatabase`
- [x] **DataStore**：`UserPreferences`（JWT token、isPremium、lastSyncAt）
- [x] **PoseRepository**：Room 作为单一真相源，后台同步 API 增量更新
- [x] **AuthRepository**：登录/注册/会员状态刷新/登出

#### 相机核心（CameraX）
- [x] `CameraViewModel`：Preview + ImageCapture Use Case，生命周期绑定
- [x] 翻转前/后置摄像头（`LaunchedEffect` 监听状态自动重绑）
- [x] 闪光灯三档切换（OFF → ON → AUTO）
- [x] 九宫格参考线（Compose Canvas 绘制）
- [x] 拍照保存至相册目录 **Pictures/PoseCamera**（`MediaStore` + `ContentValues`）
- [x] 变焦（`setZoomRatio`）/ 曝光（`setExposureCompensationIndex`）接口预留

#### Pose 叠加层（`PoseOverlayView`）
- [x] WebP 透明图（alpha = 100，约 39%）叠加到相机预览之上
- [x] **拖动**：`GestureDetector.onScroll` 平移叠加层
- [x] **捏合缩放**：`ScaleGestureDetector`，范围 0.3x ~ 3.0x
- [x] **透明度调节**：长按后上下滑动调整 alpha（20~255）
- [x] **镜像翻转**：前置摄像头自动镜像，Matrix.postScale(-1, 1)
- [x] Coil 异步加载 overlayUrl → Bitmap（`allowHardware = false`）

#### Pose 库 UI
- [x] `ModalBottomSheet` 底部弹层，分类 FilterChip 横向切换
- [x] Pose 缩略图网格（LazyRow），高级 Pose 锁图标 + 绿色「高级」角标
- [x] 会员锁：非会员点击高级 Pose 跳转登录页

#### 登录页
- [x] 手机号输入（KeyboardType.Phone，限 11 位）
- [x] 自动尝试登录，404 时自动注册（一步完成）
- [x] 加载态 + 错误提示

---

### 基础架构（后端）
- [x] pnpm monorepo 工程结构（`apps/api`、`apps/admin`）
- [x] `docker-compose.yml`：PostgreSQL 16（宿主机端口 **5433** → 容器 5432）+ Redis 7（6379），含健康检查
- [x] `.env.example`：数据库、JWT、OSS、支付等所有环境变量模板
- [x] `.npmrc`：`shamefully-hoist=true` 确保 Prisma Client 在 monorepo 中正确解析

### 数据库层（`prisma/schema.prisma` + `prisma/migrations/`）
- [x] `Pose` 表：category / subcategory / level / thumbnailUrl / overlayUrl / tags / sortOrder / isPremium
- [x] `User` 表：phone（唯一索引）
- [x] `Membership` 表：userId 外键 + expiresAt
- [x] 枚举 `Level`：BASIC / PREMIUM
- [x] 索引优化：`(category, level)`、`updatedAt`、`userId`
- [x] 初始迁移：`prisma/migrations/20260501022850_init/`（与当前 Schema 对齐）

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
├── android/                   # Android 客户端（Kotlin + Compose）
│   ├── app/src/main/java/com/pose/camera/...
│   ├── local.properties.example
│   └── gradle/libs.versions.toml
├── prisma/
│   ├── schema.prisma          # 数据库 Schema（Pose / User / Membership）
│   └── migrations/            # Prisma 迁移（含 init）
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
    │   ├── TECHNICAL_DESIGN.md
    │   └── LOCAL_DEBUG.md       # 本地联调（Docker 端口、adb、Android Debug 开关）
    ├── ui-screenshots/          # UI / 流程配图（非代码交付）
    └── progress/
        └── PROGRESS_TRACKER.md  ← 本文件
```

---

## 快速启动

详见 **`docs/development/LOCAL_DEBUG.md`**（Android `adb reverse`、`local.properties`、Debug 内置 Pose 等）。以下为后端最短路径：

```bash
# 1. 启动基础设施（Postgres 在本机 5433，Redis 6379）
docker compose up -d

# 2. 复制环境变量
cp .env.example .env  # DATABASE_URL 需指向 5433；填写 JWT_SECRET 等

# 3. 安装依赖
pnpm install

# 4. 生成 Client 并迁移
pnpm db:generate
pnpm db:migrate

# 5. 启动 API
pnpm api:dev      # 默认 http://0.0.0.0:3001

# 6. 启动管理后台（可选）
pnpm admin:dev    # http://localhost:3000
```

---

*最后更新：2026-05-01*

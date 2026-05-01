**Pose拍鸭**
**Android 相机应用**
**技术选型文档**
版本：v1.0    日期：2025年5月    状态：草稿

**文档摘要**
本文档系统梳理 Pose拍鸭 Android 相机应用的技术选型决策，
涵盖相机核心方案、Pose叠加层实现、Pose库架构、国内厂商系统适配策略，
以及后续扩展路径，供研发团队评审参考。

# 1. 项目背景与目标

## 1.1 产品定位
Pose拍鸭是一款以「Pose库丰富」为核心卖点的 Android 相机应用，在系统相机基础功能之上，叠加可交互的 Pose 模板参考层，帮助用户在自拍/他拍时快速找到好看的姿势与构图。
## 1.2 核心功能需求
- 相机预览层 + Pose 模板半透明叠加（约 40% 透明度）
- Pose 库分类浏览：热门场景 / 风格气质 / 拍摄景别 / 拍摄人数
- 基础/高级分级，高级内容会员解锁
- 系统相机基础功能完整保留（翻转、闪光灯、倒计时、网格、变焦、曝光、对焦）
- Pose 模板远程更新与本地缓存
## 1.3 非功能需求
- 相机预览帧率不低于系统相机（目标 ≥30fps）
- Pose 叠加层渲染不引入额外延迟
- 适配国内主流厂商系统：MIUI / HyperOS / ColorOS / OriginOS / 鸿蒙4.x
- APK 包体大小控制：基础 Pose 内置，高级 Pose 按需下载

# 2. 技术方案总览

经综合评估，推荐以下技术栈组合：

## 2.1 前端（Android 客户端）

见第 3、4 章详述。

## 2.2 后端技术栈

### 服务分层架构

| 层级 | 选型 | 职责 |
|------|------|------|
| **移动端 API** | Node.js + Fastify | Android 客户端专用 REST API，高性能低开销，Schema 验证内置 |
| **管理后台** | Next.js (App Router) | Pose 内容管理、用户管理、数据看板，内置 Route Handlers 对接 Fastify |
| **数据库** | PostgreSQL 16 | 关系型数据库，JSONB 支持灵活的 Pose 元数据存储，事务能力强 |
| **ORM** | Prisma | 类型安全，两个服务共享同一套 Schema，迁移管理统一 |
| **图片存储** | 阿里云 OSS | WebP 存储，客户端直接通过 CDN URL 下载，后端不做图片代理 |
| **CDN** | 阿里云 CDN | 国内节点广，Pose 图片加速分发 |
| **缓存** | Redis | 缓存 Pose 元数据列表、会员状态，降低数据库压力 |
| **部署** | Docker + 阿里云 ECS | 两个服务独立容器，Nginx 反向代理统一入口 |
| **支付** | 微信支付 + 支付宝 | 会员订阅必须支持国内两大支付渠道 |

### 服务职责划分

```
┌─────────────────────────────────────────────────┐
│                  Nginx 反向代理                   │
│   /api/*  →  Fastify (:3001)                    │
│   /admin/* →  Next.js (:3000)                   │
└─────────────────────────────────────────────────┘
         │                        │
   ┌─────▼──────┐          ┌──────▼──────┐
   │  Fastify   │          │   Next.js   │
   │  移动端 API │          │  管理后台   │
   │  (Android) │          │  (浏览器)   │
   └─────┬──────┘          └──────┬──────┘
         └──────────┬─────────────┘
                    │
            ┌───────▼────────┐
            │  PostgreSQL    │
            │  + Redis       │
            └────────────────┘
```

### 核心 API 端点规划（Fastify，供 Android 客户端调用）

```
GET  /api/v1/poses                 # Pose 列表（支持 category/level/page 筛选）
GET  /api/v1/poses/updates         # 增量更新接口（?since=timestamp）
GET  /api/v1/categories            # 分类体系
POST /api/v1/auth/register         # 注册
POST /api/v1/auth/login            # 登录
GET  /api/v1/membership/status     # 会员状态查询
POST /api/v1/membership/subscribe  # 开通会员
```

### 管理后台功能（Next.js App Router）

```
/admin/poses          # Pose 内容管理（上传/编辑/排序/上下线）
/admin/categories     # 分类管理
/admin/users          # 用户列表与会员状态
/admin/dashboard      # 数据看板（DAU、会员转化率等）
```

### PostgreSQL 核心数据表

```sql
-- Pose 元数据表
CREATE TABLE poses (
    id            UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    category      VARCHAR(50)  NOT NULL,
    subcategory   VARCHAR(50),
    level         VARCHAR(10)  NOT NULL CHECK (level IN ('basic', 'premium')),
    thumbnail_url TEXT         NOT NULL,
    overlay_url   TEXT         NOT NULL,
    tags          TEXT[]       DEFAULT '{}',
    sort_order    INTEGER      DEFAULT 0,
    is_premium    BOOLEAN      DEFAULT FALSE,
    created_at    TIMESTAMPTZ  DEFAULT NOW(),
    updated_at    TIMESTAMPTZ  DEFAULT NOW()
);

-- 用户表
CREATE TABLE users (
    id            UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    phone         VARCHAR(20)  UNIQUE NOT NULL,
    created_at    TIMESTAMPTZ  DEFAULT NOW()
);

-- 会员订阅表
CREATE TABLE memberships (
    id            UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id       UUID         REFERENCES users(id),
    expires_at    TIMESTAMPTZ  NOT NULL,
    created_at    TIMESTAMPTZ  DEFAULT NOW()
);
```

# 3. 相机核心方案：CameraX

## 3.1 方案对比

## 3.2 CameraX 功能映射
系统相机所有基础功能均可通过 CameraX API 完整实现：

## 3.3 相机初始化架构
推荐 Use Case 组合：
- Preview：绑定 PreviewView，输出相机实时预览帧
- ImageCapture：拍照输出，支持 JPEG / JPEG_R / RAW
- ImageAnalysis（可选）：预留 AI Pose 识别扩展接口，分析帧不影响预览帧率
生命周期绑定至 Activity/Fragment LifecycleOwner，CameraX 自动管理资源释放，无需手动处理 onPause/onResume 相机重连。

# 4. Pose 叠加层方案

## 4.1 渲染架构
叠加层采用「独立 View 层叠加」方案，不干预相机预览管道：

## 4.2 Pose 图片规格要求
- 格式：WebP（含透明通道 / Alpha 通道），优于 PNG 约 30% 体积
- 叠加透明度：Paint.alpha = 100（约 39%），参考图1 效果
- 尺寸：按设备屏幕分辨率预缩放，避免运行时 Bitmap 缩放消耗
- 人物轮廓：白色描边（约 3dp），确保深色/浅色背景下均可见
## 4.3 手势交互
- 拖动：手动调整 Pose 叠加位置，精确对齐真实被拍人
- 捏合缩放：适配不同体型与构图比例
- 镜像翻转：前置摄像头自动镜像，或手动切换
- 透明度调节：长按滑动调整叠加层不透明度

# 5. Pose 库架构设计

## 5.1 分类体系

## 5.2 Pose 资源分发策略
- 内置包（APK 内）：20~30 个基础 Pose，覆盖核心场景，冷启动即可使用
- 远程下载：高级 Pose 按分类包下载，用户首次进入该分类时触发，后台静默缓存
- 会员解锁：高级标签（图2 绿色「高级」角标）本地存储解锁状态，减少网络请求
- 资源更新：增量更新策略，仅下载新增/变更 Pose，节省流量
## 5.3 元数据结构
每个 Pose 资源包含以下元数据：
- id：唯一标识符
- category / subcategory：一级/二级分类
- level：基础 / 高级
- thumbnail_url：列表缩略图（压缩 WebP）
- overlay_url：叠加层透明图（原始 WebP）
- tags：关键词标签，用于搜索和推荐
- sort_order：分类内排序权重
- is_premium：是否需要会员解锁

# 6. 国内厂商系统适配

## 6.1 整体兼容性评估

## 6.2 小米 MIUI / HyperOS 已知坑点

## 6.3 鸿蒙 Next 适配决策
鸿蒙 Next（5.0+）彻底移除 AOSP 内核，不支持安卓 APK，需使用 ArkTS + ArkUI 完整重写。

**推荐策略：先用 CameraX 方案覆盖安卓 + 鸿蒙 4.x，快速上线跑数据。待华为旗舰用户占比超过 15% 时，再专项投入鸿蒙 Next 适配。**

# 7. 体验对齐检查清单

以下为系统相机功能完整性验收标准，所有条目须在上线前通过测试：

# 8. 后续扩展路径

## 8.1 AI Pose 识别（中期）
- 利用 ImageAnalysis Use Case 实时分析预览帧
- 接入 MediaPipe Pose Landmarker（设备端推理，无需联网）
- 实现 Pose 匹配度评分：实时反馈用户与 Pose 模板的相似度
- 「拍摄成功」震动反馈：达到匹配阈值时自动触发拍照
## 8.2 视频 Pose 引导（中期）
- VideoCapture Use Case 录制并叠加 Pose 层
- Pose 动态示范视频：点击 Pose 缩略图播放动作分解动画
## 8.3 iOS 版本（长期）
- 若后续上 iOS，核心逻辑可用 Kotlin Multiplatform 共享
- 相机层使用 AVFoundation，Pose 叠加用 Metal / Core Graphics
- Flutter 跨平台方案因相机兼容性问题，不作为主线选项
## 8.4 鸿蒙 Next 版本（条件触发）
- 触发条件：华为旗舰用户占比 > 15% 且 DAU > 5万
- 技术路径：ArkTS + ArkUI + 华为 CameraKit，独立工程
- 资源复用：Pose 图片资源（WebP）可直接复用，无需重新制作

# 9. 风险汇总与应对

文档结束
如有疑问请联系研发负责人

# 本地调试速查（pose-camera-android）

## 环境要求

- **Node.js**、**pnpm 9**（根目录 `packageManager`）
- **Docker**（Postgres + Redis）
- **JDK 11+**、**Android SDK**（`ANDROID_HOME`、`platform-tools` 在 PATH，含 `adb`）
- 调试 **Android**：在 `android/` 目录用 **`gradlew.bat`**（Windows）或 `./gradlew`

---

## 一、后端与数据库（仓库根目录）

```bash
cd <本仓库根目录>
```

1. **环境变量**：复制 `.env.example` 为 `.env`，按需改 `DATABASE_URL` / `REDIS_URL` / `JWT_SECRET` 等。

2. **起容器**：

```bash
docker compose up -d
```

（Postgres 映射本机 **5433**，Redis **6379**，与 `.env.example` 一致。）

3. **依赖与迁移**：

```bash
pnpm install
pnpm db:generate
pnpm db:migrate
```

4. **启动 API**（默认 **http://0.0.0.0:3001**）：

```bash
pnpm api:dev
```

5. **可选：管理后台**（**http://localhost:3000**）：

```bash
pnpm admin:dev
```

---

## 二、Android 客户端（`android/`）

### 2.1 安装 debug 包到手机

```bash
cd android
adb devices
.\gradlew.bat installDebug
```

### 2.2 手机访问电脑上的 API

- **真机 + USB**：电脑先跑 `pnpm api:dev`，再执行：

```bash
adb reverse tcp:3001 tcp:3001
```

- **debug 默认 `BASE_URL`**：`http://127.0.0.1:3001/`（与 `adb reverse` 配套）。  
- **模拟器直连主机**（不用 reverse）：在 **`android/local.properties`**（自己创建，勿提交）写：

```properties
pose.debug.baseUrl=http://10.0.2.2:3001/
```

参考：`android/local.properties.example`。

### 2.3 本地 HTTP 与明文

debug 构建通过 **`src/debug/AndroidManifest.xml`** 合并开启 **`usesCleartextTraffic`**，仅用于本地 HTTP；release 仍走 HTTPS。

### 2.4 不接后端时的示例 Pose（可选）

debug **默认走接口**（`USE_LOCAL_POSE_ASSETS=false`）。无后端、要用内置示例图时，在 **`android/local.properties`** 写：

```properties
pose.debug.localPoses=true
```

---

## 三、看日志

```bash
adb logcat -s PoseCamera:D OkHttp:D *:S
```

（进程重启后不必用 `--pid=`；按标签更稳。）

---

## 四、常见问题

| 现象 | 处理 |
|------|------|
| `CLEARTEXT ... not permitted` | 确认安装的是 **debug** 包；或检查是否误装 release。 |
| 同步失败、图库空 | 查 `PoseCamera` / `OkHttp` 日志；确认 API 已启动、`adb reverse` 或 `pose.debug.baseUrl` 正确。 |
| `unexpected end of stream`（连 `127.0.0.1:3001`） | 真机重插 USB 后需再执行 **`adb reverse tcp:3001 tcp:3001`**；模拟器用 **`pose.debug.baseUrl=http://10.0.2.2:3001/`**；确认本机 **`pnpm api:dev`** 与 Docker（Postgres/Redis）正常。debug 客户端已对本地请求加 **`Connection: close`** 减轻半开连接复用问题。 |
| 数据库无业务数据 | 用 admin 录入 / 直接往 Postgres 写数据；或暂时依赖内置 `LocalPoseDevSeed`。 |

---

## 五、端口小结

| 服务 | 端口 |
|------|------|
| Fastify API | 3001 |
| Next Admin | 3000 |
| Postgres（宿主机） | 5433 |
| Redis | 6379 |

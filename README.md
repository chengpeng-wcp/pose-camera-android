# pose-camera-android

本地联调步骤见：**[docs/development/LOCAL_DEBUG.md](docs/development/LOCAL_DEBUG.md)**。

调试日志：`adb logcat -s PoseCamera:D OkHttp:D *:S`

# oss访问格式
人像抠图（透明底，相机叠层）：001–004 为 `thumbnail/001_.png`…`004_.png`；005 起为 `thumbnail/006-.png`（扩展名前为 `-`）。与 `overlay/{同序号}.jpg` 对应。
线稿/参考：`https://pose-camera.oss-cn-hangzhou.aliyuncs.com/overlay/001.jpg`

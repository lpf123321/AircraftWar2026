# AircraftWar2026

基于 Windows 单机版《飞机大战》迁移并扩展的 Android 游戏项目，包含单机模式、排行榜、双人联机对战和云排行榜。

## 分支说明

仓库包含两个分支：

- `main`：Android 客户端
- `server`：独立 Java 服务端

服务端分支地址：

https://gitee.com/lpf123321/AircraftWar2026/tree/server

## 功能

### Android 客户端

- 简单、中等、困难三种难度
- SurfaceView + 子线程游戏循环
- 触摸控制英雄机移动
- 背景音乐、Boss 音乐和短音效
- 本地排行榜
  - SQLite 存储
  - 按难度隔离
  - 第一名高亮
  - 添加记录
  - 按主键删除单条记录
- 双人联机对战
  - TCP Socket 长连接
  - 按难度匹配
  - 实时同步双方分数
  - 双方死亡后由服务端结算
- 云排行榜
  - HTTP 上传成绩
  - 按难度筛选
  - 全部 / 简单 / 中等 / 困难

### Java 服务端

- PvP TCP 服务，默认端口 8888
- 云排行榜 HTTP 服务，默认端口 8080
- 按难度分队列配对
- 分数转发、死亡通知、对局结算
- 云排行榜 SQLite 存储
- 管理控制台
  - 查看榜单
  - 按 ID 删除记录
  - 按难度或全部清空
  - 查看运行状态和日志

详细协议见服务端分支的 `PROTOCOL.md`，云排行榜接口见 `CLOUD_API.md`。

## 环境要求

- JDK 11 或更高版本
- Android SDK
- Android Studio
- Windows 下建议使用项目自带的 Gradle Wrapper

## 构建 Android 客户端

```powershell
cd AircraftWar
.\gradlew.bat :app:assembleDebug
```

APK 输出：

```text
app/build/outputs/apk/debug/app-debug.apk
```

## 运行 Java 服务端

服务端位于 `server` 分支：

```powershell
git fetch origin
git checkout server
cd server
.\gradlew.bat run
```

启动成功后监听：

```text
PvP：8888
云排行榜：8080
```

也可以在服务端目录双击：

```text
启动服务器.cmd
```

它会启动服务端并进入管理控制台。

管理控制台支持：

```text
list
list easy
list normal
list hard
delete <id>
clear
clear easy
clear normal
clear hard
status
logs
start
stop
detach
quit
```

## 联机配置

### 模拟器

```text
服务器地址：10.0.2.2
端口：8888
```

### 真机

手机和电脑在同一 WiFi 时，服务器地址填电脑的局域网 IP，例如：

```text
10.250.17.22
端口：8888
```

电脑 IP 可以用以下命令查看：

```powershell
Get-NetIPAddress -AddressFamily IPv4 -InterfaceAlias "WLAN"
```

如果使用 `127.0.0.1`，需要先做端口转发：

```text
adb reverse tcp:8888 tcp:8888
adb reverse tcp:8080 tcp:8080
```

这种方式依赖 ADB 连接，无线调试断开后需要重新执行。验收时更推荐直接使用局域网 IP。

### 难度

双方必须选择相同难度才能匹配。例如双方都选“中等”，或者都选“困难”。

## 项目结构

```text
AircraftWar/
  app/
    src/main/java/edu/hitsz/
      application/     游戏循环、难度配置
      aircraft/        飞机、Boss、敌机
      bullet/          子弹
      item/            道具
      strategy/        射击策略
      music/           MediaPlayer / SoundPool
      record/          DAO、SQLite
      scoreboard/      BaseAdapter
      network/         Socket 和云排行榜客户端
      cloud/           云排行榜页面
      MainActivity
      GameActivity
      PvpActivity
      ScoreBoardActivity
      CloudRankActivity
    src/main/res/
  gradle/
  build.gradle.kts
  settings.gradle.kts
```

服务端结构见 `server` 分支。

## 说明

- 本地排行榜与云排行榜是两套数据，互不影响
- 云排行榜数据保存在服务端的 `cloud_rank.db`
- Android 排行榜数据保存在应用沙箱的 `databases/rank.db`
- 服务端的 `cloud_rank.db`、运行日志不会提交到 Git

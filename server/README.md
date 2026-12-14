# AircraftWar Java Server

Android《飞机大战》项目的独立 Java 服务端，提供双人对战和云排行榜。

Android 客户端位于仓库的 `main` 分支，本工程位于 `server` 分支。

## 功能

- PvP TCP 服务，默认端口 `8888`
- 云排行榜 HTTP 服务，默认端口 `8080`
- 按难度分队列配对，只有相同难度的客户端才会进入同一房间
- 实时转发分数，处理死亡和双方结算
- 云排行榜 SQLite 持久化
- 管理控制台，可查看榜单、删除单条记录、按难度清空

## 环境要求

- JDK 11 或更高版本
- 项目自带的 Gradle Wrapper

## 构建

```powershell
.\gradlew.bat build
```

## 启动

直接启动：

```powershell
.\gradlew.bat run
```

默认监听：

```text
PvP：8888
云排行榜：8080
```

指定 PvP 端口：

```powershell
.\gradlew.bat run --args="9000"
```

也可以双击服务端目录下的：

```text
启动服务器.cmd
```

它会调用 `manage-server.ps1`，启动服务端并进入管理控制台。

## 管理控制台

启动后输入命令：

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

说明：

- `list` 显示数据库主键 `id`、玩家名、分数、难度和时间
- `delete <id>` 只删除指定主键的记录
- `clear` 清空全部难度，`clear hard` 只清空困难榜
- `detach` 退出控制台但保留服务端
- `quit` 停止服务端并退出

对应的 HTTP 管理接口：

```text
DELETE /api/ranks
DELETE /api/ranks?difficulty=HARD
DELETE /api/ranks/{id}
```

## 客户端连接

模拟器使用：

```text
10.0.2.2:8888
```

真机和电脑在同一 WiFi 时，使用电脑的局域网 IP，例如：

```text
10.250.17.22:8888
```

如果客户端填 `127.0.0.1`，需要先执行：

```text
adb reverse tcp:8888 tcp:8888
adb reverse tcp:8080 tcp:8080
```

无线调试断开后需要重新执行，验收时更推荐使用局域网 IP。

## 协议和接口文档

- `PROTOCOL.md`：PvP 的 JOIN、WAITING、START、SCORE、DEAD、RESULT 等消息格式
- `CLOUD_API.md`：云排行榜的上传、查询、删除和清空接口

## 扩展内容

除课程要求的双人联机外，服务端还增加了：

- 云排行榜按难度筛选
- 服务端管理控制台
- 按 ID 删除单条成绩
- 按难度清空或清空全部成绩
- 启动服务器.cmd 一键启动

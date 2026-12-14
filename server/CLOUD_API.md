# 云排行榜接口

## 1. 服务地址

- 协议：HTTP
- 端口：`8080`
- 基础路径：`/api/ranks`
- 数据库：服务端工作目录下的 `cloud_rank.db`

模拟器访问宿主机：

```text
http://10.0.2.2:8080
```

真机 USB 可先执行：

```text
adb reverse tcp:8080 tcp:8080
```

App 中服务器地址填 `127.0.0.1`。

## 2. 上传成绩

```http
POST /api/ranks
Content-Type: application/json
```

请求体：

```json
{"name":"玩家A","score":980,"difficulty":"HARD"}
```

成功响应：

```json
{"code":0}
```

校验规则：

- `name` 不能为空，超过 12 个字符会截断
- `score` 必须是非负整数
- `difficulty` 只能是 `EASY`、`NORMAL`、`HARD`
- `time` 由服务端生成，格式为 `MM-dd HH:mm`

## 3. 查询榜单

```http
GET /api/ranks?difficulty=HARD&limit=20
```

参数：

| 参数 | 必填 | 说明 |
|---|---|---|
| `difficulty` | 否 | `EASY` / `NORMAL` / `HARD`，省略表示全部 |
| `limit` | 否 | 返回条数，默认 20，范围 1-100 |

响应：

```json
[
  {"name":"玩家A","score":980,"difficulty":"HARD","time":"12-13 18:53"},
  {"name":"玩家B","score":850,"difficulty":"HARD","time":"12-13 18:52"}
]
```

服务端按 `score DESC` 排序，排序在 SQL 中完成。

## 4. 删除与清空（管理接口）

### 删除单条记录

```http
DELETE /api/ranks/{id}
```

示例：

```http
DELETE /api/ranks/3
```

响应：

```json
{"code":0,"deleted":1}
```

`id` 可以从 `GET /api/ranks` 返回的 `id` 字段获取。

### 清空全部记录

```http
DELETE /api/ranks
```

响应：

```json
{"code":0,"deleted":20}
```

### 按难度清空

```http
DELETE /api/ranks?difficulty=HARD
```

响应：

```json
{"code":0,"deleted":5}
```

## 5. 错误响应

```json
{"code":400,"message":"invalid difficulty"}
```

常见状态码：

- `400`：JSON 非法、字段为空、分数为负、难度非法
- `405`：请求方法不支持
- `500`：数据库或服务端内部错误

## 5. 服务端启动

启动 `GameServer` 后会同时启动：

```text
TCP PvP:        8888
HTTP 云排行榜:  8080
```

云排行榜数据库文件：

```text
server/cloud_rank.db
```

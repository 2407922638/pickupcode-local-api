# 本地接口文档（CLI / MCP）

本功能适配自 [Halo0sama/ExpressAssistant](https://github.com/Halo0sama/ExpressAssistant) 的本地接口设计，并按「取件码」的数据模型与业务语义实现。手机端服务基于 Android 原生 `ServerSocket`，不依赖外部 HTTP 框架。

## 1. 开启与连接

1. 手机连接电脑，确认已授权 USB 调试（`adb devices` 显示 `device`）。
2. 打开 App，进入 **设置 → 本地接口（CLI / MCP）**，打开 **启用本地接口**。
3. 在电脑终端转发端口：

```bash
adb forward tcp:18765 tcp:18765
```

4. 检查服务：

```bash
python tools/pickup-cli.py health
```

服务只监听手机本机 `127.0.0.1:18765`。该独立端口用于避开 ExpressAssistant 默认使用的 `8765`，方便两个应用在同一台手机上共存。App 进程被系统终止后服务随之停止；再次打开 App（或收到短信等触发进程启动）且开关仍开启时会自动恢复监听。

## 2. 安全边界

- 默认关闭，必须在 App 设置页手动开启。
- 仅绑定回环地址 `127.0.0.1`，不监听局域网或公网。
- 拒绝包含 `Origin` 请求头的请求，阻断浏览器页面跨站调用；`POST` 写操作要求 `Content-Type: application/json`。
- 校验 `Host` 仅允许 `127.0.0.1[:18765]` 与 `localhost[:18765]`。
- 请求体上限 `1 MiB`，HTTP 连接超时 `5 秒`。
- 接口没有账号与令牌鉴权；能访问该 ADB 转发端口的本机程序即可读取和修改取件码数据。不要在不可信的电脑上开启。
- 安卓系统要求监听端口声明 `INTERNET` 权限；本 App 不发起任何外网请求。

## 3. HTTP API

基础地址：`http://127.0.0.1:18765`

错误响应统一为：

```json
{"ok": false, "error": "pickup not found: 99"}
```

状态码：`400` 参数错误、`403` 来源/Host 被拒绝、`404` 记录不存在、`409` 同快递房取件码冲突、`413` 请求体过大、`415` 非 JSON 请求、`500` 内部错误。

### 3.1 健康检查

`GET /api/health`

```json
{
  "ok": true,
  "app": "pickup-code",
  "version": "3.8.0",
  "apiVersion": 1,
  "localApi": true,
  "port": 18765,
  "smsPermissionGranted": true,
  "pendingCount": 2,
  "pickedCount": 4
}
```

### 3.2 取件码列表

`GET /api/pickups?status=pending&stationNumber=1`

- `status`：`all`（默认）、`pending`、`picked`
- `stationNumber`：可选，`0` 表示待分类

返回 JSON 数组，按快递房顺序与取件码自然顺序排列。列表不包含原始短信正文，详情接口才返回。

单项字段：`id`、`code`、`stationNumber`、`stationName`、`stationBadgeNumber`、`productName`、`source`、`isPickedUp`、`status`、`createdAt`、`createdAtIso`、`updatedAt`、`updatedAtIso`、`pickedUpAt`。

### 3.3 新增取件码

`POST /api/pickups`

```json
{"code": "1-2-3045", "stationNumber": 1, "productName": "洗衣液"}
```

- `code` 必填，写入前自动去空格并转大写。
- `stationNumber` 可省略，默认 `0`（待分类）；非 0 必须是 App 设置里已配置的快递房编号。
- `productName` 可省略；同一快递房已存在相同待取件码时不会重复插入，而是合并备注。

响应：

```json
{
  "ok": true,
  "message": "已添加取件码 1-2-3045",
  "item": {"id": 12, "code": "1-2-3045", "stationNumber": 1, "productName": "洗衣液"}
}
```

### 3.4 取件码详情

`GET /api/pickups/{id}`

在列表字段基础上增加 `isCustomRemark`、`rawMessage`、`senderOrPackage`、`expressCompany`。

### 3.5 修改记录

`POST /api/pickups/{id}`

可传 `code`、`stationNumber`、`productName` 任意一项或多项；`productName: ""` 表示清空备注。

```json
{"stationNumber": 3, "productName": "两箱牛奶"}
```

### 3.6 标记已取 / 恢复待取

`POST /api/pickups/{id}/picked`

```json
{"picked": true}
```

`true` 移入历史包裹，`false` 恢复待取。

### 3.7 修改备注

`POST /api/pickups/{id}/remark`

```json
{"remark": "两箱牛奶"}
```

### 3.8 移动快递房

`POST /api/pickups/{id}/station`

```json
{"stationNumber": 3}
```

目标快递房必须已在 App 设置中配置；`0` 表示移回待分类。同快递房重复取件码返回 `409`。

### 3.9 删除记录

`POST /api/pickups/{id}/delete`

请求体可为空或 `{}`。永久删除单条记录（包括已取历史记录）。

### 3.10 解析消息文本

`POST /api/messages`

```json
{"rawText": "【菜鸟驿站】凭取件码 7-1-1234 到3号房取件"}
```

使用 App 内置识别规则与当前设置解析并入库，自动去重、跳过已取件与营销短信。

### 3.11 扫描手机短信同步

`POST /api/sync`

重新扫描最近 7 天短信；未授予短信读取权限时返回 `smsPermissionGranted=false`，不会崩溃。

### 3.12 清空已取历史

`POST /api/history/clear`

```json
{"confirm": true}
```

必须显式传入 `confirm: true`；只删除已取记录，不影响待取件。

### 3.13 MCP 端点

`POST /mcp`，请求与响应为 JSON-RPC 2.0。支持：

- `initialize`
- `notifications/initialized`（无 `id` 通知，HTTP `202` 空响应）
- `ping`
- `tools/list`
- `tools/call`

工具执行错误会以 MCP 标准 `result.isError: true` 返回；未知工具返回 JSON-RPC `-32602`，未知方法返回 `-32601`。

## 4. CLI

脚本位置：`tools/pickup-cli.py`，需要 Python 3.8+，无第三方依赖。脚本会优先使用环境变量 `ADB`、`PATH` 中的 `adb`，或从项目 `local.properties` / `ANDROID_HOME` 推导 `adb` 路径。

| 命令 | 作用 |
| :--- | :--- |
| `health` | 查看服务状态与待取/已取数量 |
| `list [--status pending\|picked\|all] [--station N] [--json]` | 列出取件码，CLI 默认只看待取 |
| `detail <id>` | 查看单条详情（JSON） |
| `sync` | 扫描最近 7 天短信 |
| `add <code> [--station N] [--remark TEXT]` | 手动新增 |
| `picked <id> on\|off` | 标记已取 / 恢复待取 |
| `remark <id> <text>` | 修改备注 |
| `move <id> <station>` | 移动快递房 |
| `update <id> [--code C] [--station N] [--remark TEXT]` | 组合修改 |
| `delete <id>` | 永久删除 |
| `ingest <text...>` | 解析一段短信文本并入库 |
| `clear-history --yes` | 清空已取历史 |
| `export -o pickups.json [--status all\|pending\|picked]` | 导出 JSON 文件 |
| `mcp-tools` | 列出 MCP 工具 |
| `mcp <tool> [args_json]` | 调用 MCP 工具 |
| `mcp-server` | 以 MCP stdio 服务模式运行 |

全局参数：`--device <adb序列号>`、`--port <端口>`（默认 `18765` 或环境变量 `PICKUP_LOCAL_API_PORT`）、`--no-forward`（已手动转发端口时使用）。

## 5. MCP 客户端配置

`mcp-server` 使用 stdio 传输：从标准输入读取逐行 JSON-RPC 消息，向标准输出写回响应；诊断信息写入标准错误。手机仍需保持 USB 连接、App 已开启本地接口。

通用 MCP 配置示例（把路径替换为本机实际路径）：

```json
{
  "mcpServers": {
    "pickup-code": {
      "command": "python",
      "args": [
        "D:\\path\\to\\repo\\tools\\pickup-cli.py",
        "mcp-server"
      ],
      "env": {
        "ADB": "D:\\Android\\Sdk\\platform-tools\\adb.exe"
      }
    }
  }
}
```

### MCP 工具

| 工具 | 参数 | 作用 |
| :--- | :--- | :--- |
| `summarize` | `maxChars?` | 汇总待取件码、快递房与备注 |
| `list_pickups` | `status?`, `stationNumber?` | 结构化列表，默认 `pending` |
| `get_pickup` | `id` | 单条完整信息 |
| `sync` | 无 | 扫描手机短信 |
| `ingest_message` | `rawText` | 解析短信/通知文本并入库 |
| `add_pickup` | `code`, `stationNumber?`, `productName?` | 手动新增 |
| `update_pickup` | `id`, `code?`, `stationNumber?`, `productName?` | 修改任意字段 |
| `set_picked` | `id`, `picked` | 标记已取或恢复 |
| `delete_pickup` | `id` | 永久删除 |
| `clear_history` | `confirm: true` | 清空已取历史 |

## 6. 测试

```bash
# Kotlin 协议与回环 HTTP 测试
./gradlew testDebugUnitTest --tests "io.github.mashirojkb.pickupcode.localapi.*"

# Python CLI / MCP stdio 测试（使用模拟 HTTP 服务）
python -m unittest discover -s tools -p "test_*.py" -v
```

在包含中文与空格的 Windows 工作目录中，如果 AGP 9.5.1 测试 worker 报 `ClassNotFoundException`，可用 Gradle 生成的测试运行时类路径直接执行 `org.junit.runner.JUnitCore`；这是本机环境的测试 runner 路径兼容问题，不影响 APK 编译和运行。

#!/usr/bin/env python3
"""Local CLI and stdio MCP bridge for PickupCode.

The Android app must be open and the local API switch must be enabled in
Settings > 本地接口（CLI / MCP）. This script forwards the phone's loopback
port with adb and talks to http://127.0.0.1:18765.

Examples:
  python tools/pickup-cli.py health
  python tools/pickup-cli.py list --status pending
  python tools/pickup-cli.py add 1-2-3045 --station 1 --remark 洗衣液
  python tools/pickup-cli.py picked 12 on
  python tools/pickup-cli.py mcp-tools
  python tools/pickup-cli.py mcp summarize
  python tools/pickup-cli.py mcp-server
"""

import argparse
import json
import os
import shutil
import subprocess
import sys
import urllib.error
import urllib.parse
import urllib.request

DEFAULT_PORT = 18765
ROOT_DIR = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
PORT = DEFAULT_PORT


class ApiError(Exception):
    def __init__(self, status, body):
        super().__init__(body)
        self.status = status
        self.body = body


def sdk_dir_from_local_properties():
    path = os.path.join(ROOT_DIR, "local.properties")
    if not os.path.isfile(path):
        return None
    try:
        with open(path, "r", encoding="utf-8") as handle:
            for line in handle:
                line = line.strip()
                if line.startswith("sdk.dir="):
                    value = line[len("sdk.dir="):].strip()
                    return value.replace("\\:", ":").replace("\\\\", "\\")
    except OSError:
        return None
    return None


def find_adb():
    candidates = [os.environ.get("ADB"), shutil.which("adb")]
    sdk_dirs = [
        sdk_dir_from_local_properties(),
        os.environ.get("ANDROID_HOME"),
        os.environ.get("ANDROID_SDK_ROOT"),
    ]
    for sdk_dir in sdk_dirs:
        if sdk_dir:
            candidates.append(os.path.join(sdk_dir, "platform-tools", "adb.exe"))
            candidates.append(os.path.join(sdk_dir, "platform-tools", "adb"))
    candidates.extend(
        [
            os.path.expanduser("~/Library/Android/sdk/platform-tools/adb"),
            "/usr/local/bin/adb",
            "/usr/bin/adb",
        ]
    )
    for candidate in candidates:
        if candidate and os.path.isfile(candidate):
            return candidate
    return "adb"


def run_adb(arguments):
    command = [find_adb()] + arguments
    try:
        return subprocess.run(
            command,
            capture_output=True,
            text=True,
            encoding="utf-8",
            errors="replace",
        )
    except OSError as error:
        return subprocess.CompletedProcess(command, 1, "", str(error))


def ensure_forward(device=None):
    arguments = ["forward", "tcp:%d" % PORT, "tcp:%d" % PORT]
    if device:
        arguments = ["-s", device] + arguments
    result = run_adb(arguments)
    if result.returncode != 0:
        print("adb forward failed:", result.stderr.strip(), file=sys.stderr)
        sys.exit(1)


def base_url():
    return "http://127.0.0.1:%d" % PORT


def request_text(method, path, payload=None, timeout=30):
    data = None
    headers = {"Accept": "application/json", "X-Pickup-Client": "pickup-cli"}
    if payload is not None:
        data = json.dumps(payload, ensure_ascii=False).encode("utf-8")
        headers["Content-Type"] = "application/json"
    request = urllib.request.Request(
        base_url() + path,
        data=data,
        headers=headers,
        method=method,
    )
    try:
        with urllib.request.urlopen(request, timeout=timeout) as response:
            return response.read().decode("utf-8")
    except urllib.error.HTTPError as error:
        body = error.read().decode("utf-8", errors="replace")
        raise ApiError(error.code, body)
    except Exception as error:
        raise ApiError(0, str(error))


def request_json(method, path, payload=None, timeout=30):
    text = request_text(method, path, payload, timeout)
    if not text:
        return None
    return json.loads(text)


def print_json(value):
    print(json.dumps(value, ensure_ascii=False, indent=2))


def fail_from_api(error):
    if error.status:
        print("HTTP %d %s" % (error.status, error.body), file=sys.stderr)
    else:
        print(
            "请求失败，请确认手机已连接、App 已打开且已开启本地接口：%s" % error.body,
            file=sys.stderr,
        )
    sys.exit(1)


def cmd_health(_args):
    print_json(request_json("GET", "/api/health"))


def cmd_list(args):
    params = {"status": args.status}
    if args.station is not None:
        params["stationNumber"] = args.station
    query = urllib.parse.urlencode(params)
    items = request_json("GET", "/api/pickups?" + query)
    if args.json:
        print_json(items)
        return
    if not items:
        print("暂无匹配的取件码")
        return
    for item in items:
        status = "已取" if item.get("isPickedUp") else "待取"
        remark = item.get("productName") or ""
        line = "#%s  %s  %s  [%s]" % (
            item.get("id"),
            item.get("code", ""),
            item.get("stationName", ""),
            status,
        )
        if remark:
            line += "  备注：" + remark
        print(line)


def cmd_detail(args):
    print_json(request_json("GET", "/api/pickups/%d" % args.id))


def cmd_sync(_args):
    print_json(request_json("POST", "/api/sync", {}))


def cmd_add(args):
    payload = {
        "code": args.code,
        "stationNumber": args.station,
        "productName": args.remark or "",
    }
    print_json(request_json("POST", "/api/pickups", payload))


def cmd_picked(args):
    picked = args.state == "on"
    print_json(
        request_json(
            "POST",
            "/api/pickups/%d/picked" % args.id,
            {"picked": picked},
        )
    )


def cmd_remark(args):
    print_json(
        request_json(
            "POST",
            "/api/pickups/%d/remark" % args.id,
            {"remark": args.text},
        )
    )


def cmd_move(args):
    print_json(
        request_json(
            "POST",
            "/api/pickups/%d/station" % args.id,
            {"stationNumber": args.station},
        )
    )


def cmd_update(args):
    payload = {"id": args.id}
    if args.code is not None:
        payload["code"] = args.code
    if args.station is not None:
        payload["stationNumber"] = args.station
    if args.remark is not None:
        payload["productName"] = args.remark
    if len(payload) == 1:
        print("至少提供 --code、--station 或 --remark 中的一项", file=sys.stderr)
        sys.exit(1)
    print_json(request_json("POST", "/api/pickups/%d" % args.id, payload))


def cmd_delete(args):
    print_json(
        request_json("POST", "/api/pickups/%d/delete" % args.id, {})
    )


def cmd_ingest(args):
    print_json(
        request_json("POST", "/api/messages", {"rawText": " ".join(args.message)})
    )


def cmd_clear_history(args):
    if not args.yes:
        print("该操作会清空全部已取历史包裹，请追加 --yes 确认", file=sys.stderr)
        sys.exit(1)
    print_json(request_json("POST", "/api/history/clear", {"confirm": True}))


def cmd_export(args):
    query = urllib.parse.urlencode({"status": args.status})
    items = request_json("GET", "/api/pickups?" + query)
    with open(args.output, "w", encoding="utf-8") as handle:
        json.dump(items, handle, ensure_ascii=False, indent=2)
    print("已导出 %d 条到 %s" % (len(items), args.output))


def mcp_call(method, params=None):
    payload = {"jsonrpc": "2.0", "id": 1, "method": method}
    if params is not None:
        payload["params"] = params
    return request_json("POST", "/mcp", payload)


def cmd_mcp_tools(_args):
    data = mcp_call("tools/list")
    tools = data.get("result", {}).get("tools", [])
    for tool in tools:
        print("%s: %s" % (tool.get("name"), tool.get("description")))


def cmd_mcp(args):
    arguments_json = args.args_json or "{}"
    try:
        arguments = json.loads(arguments_json)
    except json.JSONDecodeError:
        print("arguments 不是合法 JSON", file=sys.stderr)
        sys.exit(1)
    if not isinstance(arguments, dict):
        print("arguments 必须是 JSON 对象", file=sys.stderr)
        sys.exit(1)
    data = mcp_call("tools/call", {"name": args.tool, "arguments": arguments})
    if "error" in data:
        print_json(data["error"])
        sys.exit(1)
    result = data.get("result", {})
    content = result.get("content", [])
    if content:
        for item in content:
            if item.get("type") == "text":
                print(item.get("text", ""))
    else:
        print_json(result)
    if result.get("isError"):
        sys.exit(1)


def cmd_mcp_server(_args):
    if not _args.no_forward:
        ensure_forward(_args.device)
    for raw_line in sys.stdin:
        line = raw_line.strip()
        if not line:
            continue
        request_id = None
        try:
            payload = json.loads(line)
            if isinstance(payload, dict):
                request_id = payload.get("id")
        except json.JSONDecodeError as error:
            response = {
                "jsonrpc": "2.0",
                "id": None,
                "error": {"code": -32700, "message": "Parse error: %s" % error},
            }
            print(json.dumps(response, ensure_ascii=False), flush=True)
            continue
        try:
            response_text = request_text("POST", "/mcp", payload, timeout=60)
        except ApiError as error:
            try:
                response = json.loads(error.body)
            except Exception:
                response = {
                    "jsonrpc": "2.0",
                    "id": request_id,
                    "error": {"code": -32603, "message": error.body},
                }
            print(json.dumps(response, ensure_ascii=False), flush=True)
            continue
        if not response_text:
            continue
        try:
            response = json.loads(response_text)
        except json.JSONDecodeError:
            response = {
                "jsonrpc": "2.0",
                "id": request_id,
                "error": {"code": -32603, "message": "Invalid response from app"},
            }
        print(json.dumps(response, ensure_ascii=False), flush=True)


def build_parser():
    parser = argparse.ArgumentParser(description="PickupCode local CLI / MCP bridge")
    parser.add_argument("--device", default=None, help="adb 设备序列号（多设备时使用）")
    parser.add_argument(
        "--port",
        type=int,
        default=int(os.environ.get("PICKUP_LOCAL_API_PORT", DEFAULT_PORT)),
        help="本地接口端口，默认 18765",
    )
    parser.add_argument(
        "--no-forward",
        action="store_true",
        help="跳过 adb forward（已手动转发端口或本地测试时使用）",
    )
    sub = parser.add_subparsers(dest="command", required=True)

    sub.add_parser("health", help="检查 App 本地接口状态").set_defaults(func=cmd_health)

    list_parser = sub.add_parser("list", help="列出取件码")
    list_parser.add_argument(
        "--status",
        choices=["pending", "picked", "all"],
        default="pending",
        help="筛选状态，默认 pending",
    )
    list_parser.add_argument("--station", type=int, default=None, help="快递房编号，0 表示待分类")
    list_parser.add_argument("--json", action="store_true", help="输出原始 JSON")
    list_parser.set_defaults(func=cmd_list)

    detail_parser = sub.add_parser("detail", help="查看单条取件码完整信息")
    detail_parser.add_argument("id", type=int)
    detail_parser.set_defaults(func=cmd_detail)

    sub.add_parser("sync", help="重新扫描最近 7 天短信").set_defaults(func=cmd_sync)

    add_parser = sub.add_parser("add", help="手动新增取件码")
    add_parser.add_argument("code")
    add_parser.add_argument("--station", type=int, default=0, help="快递房编号，默认 0 待分类")
    add_parser.add_argument("--remark", default="", help="商品备注")
    add_parser.set_defaults(func=cmd_add)

    picked_parser = sub.add_parser("picked", help="标记已取或恢复待取")
    picked_parser.add_argument("id", type=int)
    picked_parser.add_argument("state", choices=["on", "off"])
    picked_parser.set_defaults(func=cmd_picked)

    remark_parser = sub.add_parser("remark", help="修改商品备注")
    remark_parser.add_argument("id", type=int)
    remark_parser.add_argument("text")
    remark_parser.set_defaults(func=cmd_remark)

    move_parser = sub.add_parser("move", help="移动到指定快递房")
    move_parser.add_argument("id", type=int)
    move_parser.add_argument("station", type=int)
    move_parser.set_defaults(func=cmd_move)

    update_parser = sub.add_parser("update", help="修改取件码、快递房或备注")
    update_parser.add_argument("id", type=int)
    update_parser.add_argument("--code", default=None)
    update_parser.add_argument("--station", type=int, default=None)
    update_parser.add_argument("--remark", default=None)
    update_parser.set_defaults(func=cmd_update)

    delete_parser = sub.add_parser("delete", help="永久删除一条记录")
    delete_parser.add_argument("id", type=int)
    delete_parser.set_defaults(func=cmd_delete)

    ingest_parser = sub.add_parser("ingest", help="解析一段短信文本并入库")
    ingest_parser.add_argument("message", nargs="+")
    ingest_parser.set_defaults(func=cmd_ingest)

    clear_parser = sub.add_parser("clear-history", help="清空全部已取历史包裹")
    clear_parser.add_argument("--yes", action="store_true", help="确认清空")
    clear_parser.set_defaults(func=cmd_clear_history)

    export_parser = sub.add_parser("export", help="导出取件码 JSON")
    export_parser.add_argument("-o", "--output", default="pickups.json")
    export_parser.add_argument("--status", choices=["pending", "picked", "all"], default="all")
    export_parser.set_defaults(func=cmd_export)

    sub.add_parser("mcp-tools", help="列出 MCP 工具").set_defaults(func=cmd_mcp_tools)

    mcp_parser = sub.add_parser("mcp", help="调用一个 MCP 工具")
    mcp_parser.add_argument("tool")
    mcp_parser.add_argument("args_json", nargs="?", help="工具参数 JSON 对象")
    mcp_parser.set_defaults(func=cmd_mcp)

    sub.add_parser(
        "mcp-server",
        help="以 stdio MCP Server 模式运行（供 AI 客户端配置）",
    ).set_defaults(func=cmd_mcp_server)

    return parser


def main():
    global PORT
    parser = build_parser()
    args = parser.parse_args()
    PORT = args.port
    if args.command == "mcp-server":
        cmd_mcp_server(args)
        return
    if not args.no_forward:
        ensure_forward(args.device)
    try:
        args.func(args)
    except ApiError as error:
        fail_from_api(error)
    except (BrokenPipeError, KeyboardInterrupt):
        sys.exit(0)


if __name__ == "__main__":
    main()

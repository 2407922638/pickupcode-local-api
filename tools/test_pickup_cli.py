#!/usr/bin/env python3
"""Tests for tools/pickup-cli.py using a local mock HTTP server."""

import json
import os
import subprocess
import sys
import threading
import unittest
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from urllib.parse import parse_qs, urlparse

CLI = os.path.join(os.path.dirname(os.path.abspath(__file__)), "pickup-cli.py")


class MockState:
    def __init__(self):
        self.items = [
            {
                "id": 1,
                "code": "1-2-3045",
                "stationNumber": 1,
                "stationName": "1号快递房",
                "productName": "洗衣液",
                "isPickedUp": False,
                "status": "pending",
            },
            {
                "id": 2,
                "code": "3-1-1001",
                "stationNumber": 3,
                "stationName": "3号快递房",
                "productName": "",
                "isPickedUp": True,
                "status": "picked",
            },
        ]
        self.next_id = 3


class MockHandler(BaseHTTPRequestHandler):
    state = None

    def log_message(self, _format, *_args):
        return

    def send_json(self, status, payload):
        body = b"" if payload is None else json.dumps(payload, ensure_ascii=False).encode("utf-8")
        self.send_response(status)
        if body:
            self.send_header("Content-Type", "application/json; charset=utf-8")
        self.send_header("Content-Length", str(len(body)))
        self.end_headers()
        if body:
            self.wfile.write(body)

    def do_GET(self):
        parsed = urlparse(self.path)
        if parsed.path == "/api/health":
            self.send_json(200, {"ok": True, "app": "pickup-code"})
            return
        if parsed.path == "/api/pickups":
            query = parse_qs(parsed.query)
            status = query.get("status", ["all"])[0]
            station = query.get("stationNumber", [None])[0]
            items = []
            for item in self.state.items:
                if status == "pending" and item["isPickedUp"]:
                    continue
                if status == "picked" and not item["isPickedUp"]:
                    continue
                if station is not None and item["stationNumber"] != int(station):
                    continue
                items.append(item)
            self.send_json(200, items)
            return
        self.send_json(404, {"ok": False, "error": "not found"})

    def do_POST(self):
        length = int(self.headers.get("Content-Length", "0"))
        raw = self.rfile.read(length).decode("utf-8") if length else ""
        payload = json.loads(raw) if raw else {}
        if self.path == "/api/pickups":
            item = {
                "id": self.state.next_id,
                "code": payload["code"],
                "stationNumber": payload.get("stationNumber", 0),
                "stationName": "1号快递房",
                "productName": payload.get("productName", ""),
                "isPickedUp": False,
                "status": "pending",
            }
            self.state.next_id += 1
            self.state.items.append(item)
            self.send_json(200, {"ok": True, "item": item})
            return
        if self.path == "/mcp":
            rpc_id = payload.get("id")
            method = payload.get("method")
            if "id" not in payload:
                self.send_json(202, None)
                return
            if method == "initialize":
                self.send_json(
                    200,
                    {
                        "jsonrpc": "2.0",
                        "id": rpc_id,
                        "result": {"protocolVersion": "2025-06-18", "capabilities": {"tools": {}}},
                    },
                )
                return
            if method == "tools/list":
                self.send_json(
                    200,
                    {
                        "jsonrpc": "2.0",
                        "id": rpc_id,
                        "result": {"tools": [{"name": "summarize", "description": "汇总"}]},
                    },
                )
                return
            if method == "tools/call":
                name = payload.get("params", {}).get("name")
                if name == "summarize":
                    self.send_json(
                        200,
                        {
                            "jsonrpc": "2.0",
                            "id": rpc_id,
                            "result": {
                                "content": [{"type": "text", "text": "待取 1 件"}],
                                "isError": False,
                            },
                        },
                    )
                    return
                self.send_json(
                    200,
                    {
                        "jsonrpc": "2.0",
                        "id": rpc_id,
                        "error": {"code": -32602, "message": "tool not found"},
                    },
                )
                return
        self.send_json(404, {"ok": False, "error": "not found"})


class PickupCliTest(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.state = MockState()
        handler = type("BoundHandler", (MockHandler,), {"state": cls.state})
        cls.server = ThreadingHTTPServer(("127.0.0.1", 0), handler)
        cls.port = cls.server.server_address[1]
        cls.thread = threading.Thread(target=cls.server.serve_forever, daemon=True)
        cls.thread.start()

    @classmethod
    def tearDownClass(cls):
        cls.server.shutdown()
        cls.server.server_close()

    def run_cli(self, *arguments, input_text=None):
        env = dict(os.environ)
        env["PYTHONIOENCODING"] = "utf-8"
        return subprocess.run(
            [sys.executable, CLI, "--no-forward", "--port", str(self.port)] + list(arguments),
            input=input_text,
            capture_output=True,
            text=True,
            encoding="utf-8",
            env=env,
            timeout=15,
        )

    def test_list_and_add_commands(self):
        listed = self.run_cli("list", "--status", "pending", "--json")
        self.assertEqual(0, listed.returncode, listed.stderr)
        items = json.loads(listed.stdout)
        self.assertEqual(1, len(items))
        self.assertEqual("1-2-3045", items[0]["code"])

        added = self.run_cli("add", "2-4-9001", "--station", "1", "--remark", "纸巾")
        self.assertEqual(0, added.returncode, added.stderr)
        payload = json.loads(added.stdout)
        self.assertEqual("2-4-9001", payload["item"]["code"])
        self.assertEqual("纸巾", payload["item"]["productName"])

    def test_mcp_tools_and_call(self):
        tools = self.run_cli("mcp-tools")
        self.assertEqual(0, tools.returncode, tools.stderr)
        self.assertIn("summarize", tools.stdout)

        called = self.run_cli("mcp", "summarize")
        self.assertEqual(0, called.returncode, called.stderr)
        self.assertEqual("待取 1 件", called.stdout.strip())

        missing = self.run_cli("mcp", "missing")
        self.assertNotEqual(0, missing.returncode)

    def test_mcp_stdio_server_forwards_jsonrpc_lines(self):
        messages = [
            {"jsonrpc": "2.0", "id": 1, "method": "initialize", "params": {"protocolVersion": "2025-06-18"}},
            {"jsonrpc": "2.0", "method": "notifications/initialized"},
            {"jsonrpc": "2.0", "id": 2, "method": "tools/list"},
            {
                "jsonrpc": "2.0",
                "id": 3,
                "method": "tools/call",
                "params": {"name": "summarize", "arguments": {}},
            },
        ]
        input_text = "".join(json.dumps(message, ensure_ascii=False) + "\n" for message in messages)
        completed = self.run_cli("mcp-server", input_text=input_text)
        self.assertEqual(0, completed.returncode, completed.stderr)
        lines = [json.loads(line) for line in completed.stdout.splitlines() if line.strip()]
        self.assertEqual([1, 2, 3], [line.get("id") for line in lines])
        self.assertEqual("2025-06-18", lines[0]["result"]["protocolVersion"])
        self.assertEqual("summarize", lines[1]["result"]["tools"][0]["name"])
        self.assertEqual("待取 1 件", lines[2]["result"]["content"][0]["text"])


if __name__ == "__main__":
    unittest.main()

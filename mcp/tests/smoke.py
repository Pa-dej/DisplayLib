"""Small end-to-end check of the local MCP stdio server (run after cargo build)."""

import json
import os
import subprocess
import sys
import tempfile
from pathlib import Path


binary = Path(os.environ.get("DISPLAYLIB_MCP_BINARY") or (
    Path(__file__).resolve().parents[1] / "target" / "debug" /
    ("displaylib-mcp.exe" if sys.platform == "win32" else "displaylib-mcp")
))


def request(process, number, method, params=None):
    message = {"jsonrpc": "2.0", "id": number, "method": method}
    if params is not None:
        message["params"] = params
    process.stdin.write(json.dumps(message) + "\n")
    process.stdin.flush()
    line = process.stdout.readline()
    assert line, process.stderr.read()
    response = json.loads(line)
    assert response["id"] == number, response
    assert "error" not in response, response
    return response["result"]


def call(process, number, name, arguments):
    return request(process, number, "tools/call", {"name": name, "arguments": arguments})


with tempfile.TemporaryDirectory() as data_dir:
    with subprocess.Popen(
        [str(binary), data_dir],
        stdin=subprocess.PIPE,
        stdout=subprocess.PIPE,
        stderr=subprocess.PIPE,
        text=True,
        encoding="utf-8",
    ) as process:
        request(
            process,
            1,
            "initialize",
            {
                "protocolVersion": "2025-11-25",
                "capabilities": {},
                "clientInfo": {"name": "displaylib-smoke", "version": "0.1"},
            },
        )
        process.stdin.write('{"jsonrpc":"2.0","method":"notifications/initialized"}\n')
        process.stdin.flush()

        tools = request(process, 2, "tools/list")
        assert {tool["name"] for tool in tools["tools"]} == {
            "list_content", "read_content", "create_content", "update_content",
            "analyze_content", "analyze_saved", "get_reference",
        }

        args = {"kind": "screen", "id": "demo", "content": 'String id = "demo";\n'}
        assert not call(process, 3, "create_content", args).get("isError")
        assert call(process, 4, "read_content", {"kind": "screen", "id": "demo"})[
            "content"
        ][0]["text"] == args["content"]
        assert "demo" in call(process, 5, "list_content", {"kind": "screen"})[
            "content"
        ][0]["text"]
        assert call(process, 6, "create_content", args)["isError"]
        assert call(
            process,
            7,
            "update_content",
            {**args, "expected_content": "stale", "content": "new"},
        )["isError"]
        assert not call(
            process,
            8,
            "update_content",
            {**args, "expected_content": args["content"], "content": 'String id = "demo"; dyn widgets = []; dyn custom = { foo: 1 };'},
        ).get("isError")
        assert (Path(data_dir) / "screens" / "demo.jmc").read_text() == 'String id = "demo"; dyn widgets = []; dyn custom = { foo: 1 };'
        assert call(
            process,
            9,
            "create_content",
            {"kind": "particle", "id": "../escape", "content": "bad"},
        )["isError"]
        assert not (Path(data_dir).parent / "escape.jmc").exists()

        particle = {"kind": "particle", "id": "sparkle", "content": 'String id = "sparkle";\n'}
        assert not call(process, 10, "create_content", particle).get("isError")
        assert call(process, 11, "read_content", {"kind": "particle", "id": "sparkle"})[
            "content"
        ][0]["text"] == particle["content"]
        assert "sparkle" in call(process, 12, "list_content", {"kind": "particle"})[
            "content"
        ][0]["text"]

        screen_report = call(process, 13, "analyze_saved", {"kind": "screen", "id": "demo"})
        assert screen_report["structuredContent"]["model"]["id"] == "demo"
        assert screen_report["structuredContent"]["raw"]["custom"]["foo"] == 1
        assert "String id" in screen_report["structuredContent"]["canonicalPreview"]
        assert 0 <= screen_report["structuredContent"]["load"]["score"] <= 1

        effect = {
            "kind": "particle", "id": "sparkle",
            "content": 'String id = "sparkle"; dyn render = { type: "PIXEL" }; '
                       'dyn emitter = { count: 20 }; dyn motion = { lifetime: 20 };',
            "include_impacts": True,
        }
        particle_report = call(process, 14, "analyze_content", effect)
        assert particle_report["structuredContent"]["diagnostics"] == []
        assert 0 <= particle_report["structuredContent"]["load"]["score"] <= 1
        assert isinstance(particle_report["structuredContent"]["impacts"], list)

        reference = call(process, 15, "get_reference", {"section": "particles"})
        assert "emitter" in reference["content"][0]["text"]
        overview = call(process, 151, "get_reference", {"section": "overview"})
        assert "plugins/<ИмяНабора>/" in overview["content"][0]["text"]
        packs = call(process, 152, "get_reference", {"section": "packs"})
        assert "ContentPacks.register(this)" in packs["content"][0]["text"]

        script = {"kind": "script", "id": "demo", "content": "void onOpen() {}\n"}
        assert not call(process, 16, "create_content", script).get("isError")
        assert (Path(data_dir) / "scripts" / "demo.jmp").read_text() == script["content"]

        config = {"kind": "config", "id": "config", "content": "boolean hotReload = true;\n"}
        assert not call(process, 17, "create_content", config).get("isError")
        assert call(process, 18, "read_content", {"kind": "config", "id": "config"})[
            "content"
        ][0]["text"] == config["content"]
        assert call(process, 19, "create_content", {**config, "id": "other"})["isError"]

        policy = {"kind": "policy", "id": "scripts", "content": "// policy\n"}
        assert not call(process, 20, "create_content", policy).get("isError")
        assert (Path(data_dir) / "scripts.jma").read_text() == policy["content"]

        nested = {"kind": "particle", "id": "nested/smoke", "content": particle["content"]}
        assert not call(process, 21, "create_content", nested).get("isError")
        assert "nested/smoke" in call(process, 22, "list_content", {"kind": "particle"})[
            "content"
        ][0]["text"]
        assert call(process, 23, "read_content", {"kind": "particle", "id": "nested/smoke"})[
            "content"
        ][0]["text"] == nested["content"]

        process.stdin.close()
        assert process.wait(timeout=5) == 0, process.stderr.read()

print("MCP stdio smoke test passed")

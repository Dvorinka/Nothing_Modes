#!/usr/bin/env python3
"""Narrow USB-desk quick controls for the debug Nothing Modes build.

Transport: explicit adb broadcast to the debug-only QuickControlReceiver,
protected by android.permission.DUMP (held by adb shell, not normal apps).
Responses are read back from the app's private cache with `run-as` so no
authentication token or secret appears in a broadcast message.

Usage:
    python3 tools/quick-controls.py discover
    python3 tools/quick-controls.py state
    python3 tools/quick-controls.py start <mode-id>
    python3 tools/quick-controls.py end <mode-id>
    python3 tools/quick-controls.py restore-display <mode-id>
"""

from __future__ import annotations

import argparse
import json
import subprocess
import sys
import time
import uuid

PACKAGE = "com.tdvorak.nothingmodes.debug"
COMPONENT = f"{PACKAGE}/com.tdvorak.nothingmodes.agent.QuickControlReceiver"
RESPONSE = "cache/quick-control-response.json"

COMMANDS = {
    "discover": ("discover", False),
    "state": ("state", False),
    "start": ("start", True),
    "end": ("end", True),
    "restore-display": ("restore_display", True),
}


def adb(args: list[str], check: bool = True) -> subprocess.CompletedProcess[str]:
    return subprocess.run(
        ["adb", *args],
        text=True,
        capture_output=True,
        check=check,
        timeout=15,
    )


def read_response() -> dict | None:
    result = adb(["exec-out", "run-as", PACKAGE, "cat", RESPONSE], check=False)
    if result.returncode != 0 or not result.stdout.strip():
        return None
    try:
        return json.loads(result.stdout)
    except json.JSONDecodeError:
        return None


def main() -> int:
    parser = argparse.ArgumentParser(description="Narrow Nothing Modes USB-desk quick controls")
    parser.add_argument("command", choices=sorted(COMMANDS))
    parser.add_argument("mode_id", nargs="?")
    parser.add_argument("--timeout", type=float, default=8.0)
    args = parser.parse_args()

    command, needs_id = COMMANDS[args.command]
    if needs_id and not args.mode_id:
        parser.error(f"{args.command} needs a mode id")
    if not needs_id and args.mode_id:
        parser.error(f"{args.command} takes no mode id")

    request_id = uuid.uuid4().hex
    try:
        # Drop any stale response so an old request id can never be mistaken
        # for this call.
        adb(["shell", "run-as", PACKAGE, "rm", "-f", RESPONSE], check=False)
        extras = [
            "--es", "command", command,
            "--es", "request_id", request_id,
        ]
        if args.mode_id:
            extras += ["--es", "mode_id", args.mode_id]
        sent = adb(["shell", "am", "broadcast", "-n", COMPONENT, *extras], check=False)
        combined = (sent.stdout + sent.stderr).strip()
        if sent.returncode != 0 or "Permission Denial" in combined or "SecurityException" in combined:
            print(
                json.dumps(
                    {
                        "ok": False,
                        "code": "BROADCAST_REJECTED",
                        "message": combined or "adb broadcast failed",
                        "requestId": request_id,
                    },
                    indent=2,
                )
            )
            return 1
    except subprocess.TimeoutExpired:
        print(
            json.dumps(
                {
                    "ok": False,
                    "code": "ADB_TIMEOUT",
                    "message": "adb timed out",
                    "requestId": request_id,
                },
                indent=2,
            )
        )
        return 1

    deadline = time.time() + args.timeout
    while time.time() < deadline:
        response = read_response()
        if response and response.get("requestId") == request_id:
            print(json.dumps(response, indent=2))
            return 0 if response.get("ok") else 1
        time.sleep(0.15)

    print(
        json.dumps(
            {
                "ok": False,
                "code": "NO_RESPONSE",
                "message": "No quick-control response. Is the debug build installed with USB debugging enabled?",
                "requestId": request_id,
            },
            indent=2,
        )
    )
    return 1


if __name__ == "__main__":
    raise SystemExit(main())

#!/usr/bin/env python3
"""Stop hook for murken_def: remind/require verification when backend/ or frontend/ has uncommitted changes."""

from __future__ import annotations

import json
import subprocess
import sys
from pathlib import Path
from typing import Any


def emit(decision: str, reason: str | None = None) -> None:
    payload: dict[str, Any] = {"decision": decision}
    if reason:
        payload["reason"] = reason
    sys.stdout.write(json.dumps(payload, ensure_ascii=False))


def main() -> None:
    try:
        raw = sys.stdin.read()
        data = json.loads(raw) if raw.strip() else {}
    except Exception:
        emit("allow")
        return

    if data.get("continuationActive") is True:
        emit("allow")
        return

    term_reason = str(data.get("terminationReason") or "NO_TOOL_CALL")
    if term_reason != "NO_TOOL_CALL":
        emit("allow")
        return

    repo_root = Path(__file__).resolve().parent.parent.parent
    try:
        proc = subprocess.run(
            ["git", "-C", str(repo_root), "status", "--porcelain"],
            capture_output=True,
            text=True,
            timeout=3,
            check=False,
        )
    except Exception:
        emit("allow")
        return

    if proc.returncode != 0 or not proc.stdout.strip():
        emit("allow")
        return

    has_backend = False
    has_frontend = False
    for line in proc.stdout.splitlines():
        path_part = line[3:].strip().replace("\\", "/")
        if " -> " in path_part:
            path_part = path_part.split(" -> ", 1)[1]
        if path_part.lower().endswith("agents.md"):
            continue
        if path_part.startswith("backend/"):
            has_backend = True
        if path_part.startswith("frontend/"):
            has_frontend = True

    if not has_backend and not has_frontend:
        emit("allow")
        return

    cmds: list[str] = []
    if has_backend:
        cmds.append("backend: cd backend && .\\mvnw.cmd test")
    if has_frontend:
        cmds.append("frontend: cd frontend && npm run type-check && npx vitest run && npm run build")

    emit(
        "continue",
        "Hay cambios sin confirmar en murken_def ("
        + ", ".join(filter(None, ["backend/" if has_backend else "", "frontend/" if has_frontend else ""]))
        + "). Antes de cerrar, asegúrate de haber ejecutado y reportado las verificaciones correspondientes: "
        + " | ".join(cmds),
    )


if __name__ == "__main__":
    main()

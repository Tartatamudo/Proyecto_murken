#!/usr/bin/env python3
"""PreToolUse hook for murken_def:
1. Deny edits to immutable Flyway migrations V1, V2, V3.
2. Deny excluded domain concepts in production code (backend/src/main or frontend/src).
3. Deny cross-module repository imports or SQL JOINs in Java module files.
"""

from __future__ import annotations

import json
import re
import sys
from pathlib import PurePath
from typing import Any

IMMUTABLE_MIGRATIONS = {
    "v1__init.sql",
    "v2__core_schema.sql",
    "v3__hardening_alertas_check.sql",
}

EXCLUDED_PATTERNS = [
    (r"(?i:\bsucursal(?:es)?)(?:$|[^a-zA-Z]|[A-Z])", "sucursal/sucursales"),
    (r"(?i:\bbodegas?)(?:$|[^a-zA-Z]|[A-Z])", "bodega/bodegas"),
    (r"(?i:\blotes?)(?:$|[^a-zA-Z]|[A-Z])", "lote/lotes"),
    (r"(?i:\bbotellas?)(?:$|[^a-zA-Z]|[A-Z])", "botella/botellas"),
    (r"(?i:\blatas?)(?:$|[^a-zA-Z]|[A-Z])", "lata/latas"),
    (r"(?i:\bbarril(?:es)?_vacios?)(?:$|[^a-zA-Z]|[A-Z])", "barril_vacio/barriles_vacios"),
    (r"(?i:\bbarril(?:es)?Vacios?)(?:$|[^a-zA-Z]|[A-Z])", "barrilVacio/barrilesVacios"),
    (r"(?i:\bpr[eé]stamos?)(?:$|[^a-zA-Z]|[A-Z])", "préstamo/préstamos"),
    (r"(?i:\borden(?:es)?_produccion)(?:$|[^a-zA-Z]|[A-Z])", "orden_produccion/ordenes_produccion"),
    (r"(?i:\borden(?:es)?Produccion)(?:$|[^a-zA-Z]|[A-Z])", "ordenProduccion/ordenesProduccion"),
]

ERP_MODULES = {
    "insumos",
    "cervezas",
    "compras",
    "ventas",
    "recetas",
    "produccion",
    "barriles",
    "stock",
    "kardex",
    "alertas",
    "dashboard",
}

TABLE_TO_MODULE = {
    "insumos": "insumos",
    "cervezas": "cervezas",
    "compras": "compras",
    "ventas": "ventas",
    "recetas": "recetas",
    "receta_ingredientes": "recetas",
    "producciones": "produccion",
    "produccion_detalles": "produccion",
    "barriles_stock": "barriles",
    "embarrilados": "barriles",
    "kardex_movimientos": "kardex",
    "alertas_stock": "alertas",
}


def emit(decision: str, reason: str | None = None) -> None:
    payload: dict[str, Any] = {"decision": decision}
    if reason:
        payload["reason"] = reason
    sys.stdout.write(json.dumps(payload, ensure_ascii=False))


def collect_new_text(args: dict[str, Any]) -> str:
    parts: list[str] = []
    for key in ("Content", "content", "Replacement", "replacement"):
        val = args.get(key)
        if isinstance(val, str):
            parts.append(val)
    edits = args.get("Edits") or args.get("edits")
    if isinstance(edits, list):
        for item in edits:
            if isinstance(item, dict):
                rep = item.get("Replacement") or item.get("replacement")
                if isinstance(rep, str):
                    parts.append(rep)
    return "\n".join(parts)


def is_production_code(lower_path: str) -> bool:
    if "/openspec/" in lower_path or "/.agents/" in lower_path:
        return False
    if lower_path.endswith("agents.md"):
        return False
    if "/backend/src/test/" in lower_path or "/__tests__/" in lower_path:
        return False
    if lower_path.endswith((".spec.ts", ".test.ts", ".spec.js", ".test.js")):
        return False
    return "/backend/src/main/" in lower_path or "/frontend/src/" in lower_path


def main() -> None:
    try:
        raw = sys.stdin.read()
        data = json.loads(raw) if raw.strip() else {}
    except Exception:
        emit("allow")
        return

    tool_call = data.get("toolCall") or {}
    tool_name = str(tool_call.get("name") or "").lower()
    if tool_name not in {"write_file", "edit_file"}:
        emit("allow")
        return

    args = tool_call.get("args") or {}
    path_str = str(
        args.get("Path")
        or args.get("path")
        or args.get("TargetFile")
        or args.get("targetFile")
        or ""
    )
    normalized = path_str.replace("\\", "/")
    lower_path = normalized.lower()
    basename = PurePath(normalized).name
    lower_name = basename.lower()

    # 1. Immutable Flyway migrations
    if lower_name in IMMUTABLE_MIGRATIONS:
        emit(
            "deny",
            f"Bloqueado: la migración Flyway '{basename}' es inmutable. Crea una nueva migración V<n>__<descripcion>.sql.",
        )
        return

    new_text = collect_new_text(args)
    if not new_text:
        emit("allow")
        return

    # 2. Excluded domain concepts in production code
    if is_production_code(lower_path):
        for pattern, label in EXCLUDED_PATTERNS:
            if re.search(pattern, new_text):
                emit(
                    "deny",
                    f"Bloqueado por alcance cerrado de Murken ERP: el concepto excluido '{label}' no está permitido en código de producción.",
                )
                return

    # 3. Cross-module repository imports and SQL JOINs in Java module files
    mod_match = re.search(r"/com/murken/erp/([a-z]+)/", normalized)
    if mod_match and lower_name.endswith(".java"):
        current_mod = mod_match.group(1)
        if current_mod in ERP_MODULES:
            for imp_match in re.finditer(
                r"\bimport\s+com\.murken\.erp\.([a-z]+)\.repository\.", new_text
            ):
                target_mod = imp_match.group(1)
                if target_mod != current_mod:
                    emit(
                        "deny",
                        f"Bloqueado por aislamiento modular: el módulo '{current_mod}' no puede importar "
                        f"repositorios de '{target_mod}'. Usa el servicio público de aplicación.",
                    )
                    return

            for join_match in re.finditer(
                r"\bjoin\s+(?:[a-z_]+\.)?([a-z_][a-z0-9_]*)\b",
                new_text,
                flags=re.IGNORECASE,
            ):
                table = join_match.group(1).lower()
                owner_mod = TABLE_TO_MODULE.get(table)
                if owner_mod and owner_mod != current_mod:
                    emit(
                        "deny",
                        f"Bloqueado por aislamiento modular: el módulo '{current_mod}' no puede hacer SQL JOIN "
                        f"directo a la tabla '{table}' (propiedad de '{owner_mod}').",
                    )
                    return

    emit("allow")


if __name__ == "__main__":
    main()

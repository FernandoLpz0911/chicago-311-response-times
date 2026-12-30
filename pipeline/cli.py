"""Command line: chi311 migrate | load-areas | load | prune | refresh | export | findings."""

import argparse
from pathlib import Path

import requests

from pipeline.config import Settings
from pipeline.db import connect
from pipeline.export import export_findings, export_views
from pipeline.extract import fetch_community_areas
from pipeline.load import load_community_areas, run_load
from pipeline.migrate import apply_migrations, refresh
from pipeline.prune import run_prune


def main(argv: list[str] | None = None) -> int:
    parser = argparse.ArgumentParser(prog="chi311", description="Chicago 311 response times")
    commands = parser.add_subparsers(dest="command", required=True)
    commands.add_parser("migrate", help="create tables and rebuild views")
    commands.add_parser("load-areas", help="load the 77 community area names")
    commands.add_parser("load", help="load 311 requests changed since the last run")
    prune = commands.add_parser("prune", help="list requests the portal has deleted")
    prune.add_argument("--apply", action="store_true", help="delete them here too")
    commands.add_parser("refresh", help="recalculate the stored summary; load does this too")
    export = commands.add_parser("export", help="write dashboard CSVs")
    export.add_argument("--out", type=Path, default=Path("exports"))
    export.add_argument(
        "--min-minutes",
        type=int,
        default=6,
        help="leave out completed requests closed sooner than this many minutes after opening"
        " (default 6; 0 keeps them)",
    )
    findings = commands.add_parser("findings", help="write the numbers behind docs/findings.md")
    findings.add_argument("--out", type=Path, default=Path("docs/numbers"))
    args = parser.parse_args(argv)

    settings = Settings.from_env()
    with connect(settings.database_url) as conn:
        if args.command == "migrate":
            for path in apply_migrations(conn):
                print(f"applied {path}")
        elif args.command == "load-areas":
            with requests.Session() as session:
                rows = fetch_community_areas(session, app_token=settings.app_token)
            print(f"loaded {load_community_areas(conn, rows)} community areas")
            refresh(conn)
        elif args.command == "load":
            with requests.Session() as session:
                total = run_load(conn, session, app_token=settings.app_token)
            print(f"done: {total:,} rows loaded")
            refresh(conn)
        elif args.command == "prune":
            with requests.Session() as session:
                result = run_prune(conn, session, apply=args.apply, app_token=settings.app_token)
            print(f"{len(result.missing):,} rows deleted on the portal, {result.removed:,} removed")
            if result.removed:
                refresh(conn)
            if result.missing and not args.apply:
                print("run again with --apply to remove them")
        elif args.command == "refresh":
            refresh(conn)
        elif args.command == "findings":
            for query, count in export_findings(conn, args.out).items():
                print(f"{query}: {count} rows")
        elif args.command == "export":
            for view, count in export_views(conn, args.out, args.min_minutes).items():
                print(f"{view}: {count} rows")
    return 0

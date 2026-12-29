"""Apply the SQL files under sql/ in filename order."""

from pathlib import Path

import psycopg

SQL_ROOT = Path(__file__).resolve().parent.parent / "sql"


def apply_migrations(conn: psycopg.Connection, sql_root: Path = SQL_ROOT) -> list[str]:
    """Apply new schema files, then rebuild every view. Returns paths relative to sql_root.

    A schema file runs once per database. To change a table, add a new file instead of editing one
    that has already run.
    """
    applied = []
    with conn.transaction():
        conn.execute("CREATE SCHEMA IF NOT EXISTS meta")
        conn.execute(
            "CREATE TABLE IF NOT EXISTS meta.schema_file "
            "(name text PRIMARY KEY, applied_at timestamptz NOT NULL DEFAULT now())"
        )
        done = {name for (name,) in conn.execute("SELECT name FROM meta.schema_file")}
        for path in sorted((sql_root / "schema").glob("*.sql")):
            if path.name in done:
                continue
            conn.execute(path.read_text())
            conn.execute("INSERT INTO meta.schema_file (name) VALUES (%s)", [path.name])
            applied.append(path.relative_to(sql_root).as_posix())
        # Views are rebuilt from scratch so a changed column list never blocks
        # CREATE OR REPLACE VIEW.
        conn.execute("DROP SCHEMA IF EXISTS mart CASCADE")
        conn.execute("CREATE SCHEMA mart")
        for path in sorted((sql_root / "views").glob("*.sql")):
            conn.execute(path.read_text())
            applied.append(path.relative_to(sql_root).as_posix())
    return applied


def refresh(conn: psycopg.Connection) -> None:
    """Recalculate the stored summary. Readers keep seeing the old one until it is done."""
    conn.execute("REFRESH MATERIALIZED VIEW CONCURRENTLY mart.area_type")

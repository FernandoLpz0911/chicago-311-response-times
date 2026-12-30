"""Write the mart views and the analysis queries to CSV files.

Tableau Public cannot read Postgres directly, so it uses the exported views. v_requests_clean is
not exported: it has millions of rows.
"""

from pathlib import Path

import psycopg

from pipeline.migrate import SQL_ROOT

EXPORT_VIEWS = (
    "v_city_month",
    "v_type_month",
    "v_area_type",
    "v_backlog",
    "v_origin",
    "v_area_centroid",
    "v_type_summary",
    "v_type_year_wait",
)


def export_views(conn: psycopg.Connection, out_dir: Path, min_minutes: int = 6) -> dict[str, int]:
    """Write one CSV per view, header included. Returns data-row counts by view.

    Completed requests closed sooner than min_minutes after being opened are left out;
    0 keeps them. The setting lasts only for this export's transaction."""
    out_dir.mkdir(parents=True, exist_ok=True)
    counts = {}
    with conn.transaction():
        conn.execute("SELECT set_config('chi311.min_minutes', %s, true)", [str(min_minutes)])
        for view in EXPORT_VIEWS:
            query = f"SELECT * FROM mart.{view} ORDER BY 1, 2"
            counts[view] = _write_csv(conn, query, out_dir / f"{view}.csv")
    return counts


def export_findings(
    conn: psycopg.Connection, out_dir: Path, sql_root: Path = SQL_ROOT
) -> dict[str, int]:
    """Run every query behind docs/findings.md on the same snapshot of the data and write one CSV
    each. Returns data-row counts by query."""
    out_dir.mkdir(parents=True, exist_ok=True)
    counts = {}
    with conn.transaction():
        conn.execute("SET TRANSACTION ISOLATION LEVEL REPEATABLE READ")
        for path in sorted((sql_root / "analysis").glob("*.sql")):
            query = path.read_text().rstrip().removesuffix(";")
            counts[path.stem] = _write_csv(conn, query, out_dir / f"{path.stem}.csv")
    return counts


def _write_csv(conn: psycopg.Connection, query: str, path: Path) -> int:
    with open(path, "wb") as f, conn.cursor() as cur:
        with cur.copy(f"COPY ({query}\n) TO STDOUT WITH (FORMAT csv, HEADER true)") as copy:
            for chunk in copy:
                f.write(chunk)
        return cur.rowcount

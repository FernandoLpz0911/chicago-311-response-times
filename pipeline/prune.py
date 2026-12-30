"""Find, and optionally remove, rows the portal has deleted since they were loaded.

The incremental load only sees rows that changed, so a deleted row stays in Postgres. Fetching
all 7.5 million ids on every run would be slow. Instead this compares row counts by month and
only fetches ids for the months that disagree.
"""

import time
from collections.abc import Callable
from dataclasses import dataclass
from datetime import date, timedelta

import psycopg
import requests

from pipeline.config import DATASET_URL, PAGE_SIZE, REREAD_WINDOW, SEED_DATE
from pipeline.extract import fetch_page

CONFIRM_BATCH = 200  # sr_numbers per query; keeps the URL well under the server's limit
MAX_SHARE = 0.01


class PruneError(RuntimeError):
    """So many rows look deleted that the portal's answer is probably wrong."""


@dataclass(frozen=True)
class PruneResult:
    months_checked: int
    missing: list[str]
    removed: int


def _next_month(month: date) -> date:
    return (month.replace(day=1) + timedelta(days=32)).replace(day=1)


def run_prune(
    conn: psycopg.Connection,
    session: requests.Session,
    *,
    apply: bool = False,
    app_token: str | None = None,
    url: str = DATASET_URL,
    seed_date: str = SEED_DATE,
    page_size: int = PAGE_SIZE,
    max_share: float = MAX_SHARE,
    settle: timedelta = REREAD_WINDOW,
    sleep: Callable[[float], None] = time.sleep,
    log: Callable[[str], None] = print,
) -> PruneResult:
    """List rows that are gone from the portal, and delete them when apply is true.

    Rows the portal stamped within settle of the newest one are left alone, because it can
    still be publishing them.
    """

    def query(**params: str) -> list[dict[str, str]]:
        return fetch_page(
            session,
            url,
            {f"${name}": value for name, value in params.items()},
            app_token=app_token,
            sleep=sleep,
        )

    def portal_ids(start: date, end: date) -> set[str]:
        ids: set[str] = set()
        last = ""
        while True:
            rows = query(
                select="sr_number",
                where=f"created_date >= '{start}' AND created_date < '{end}'"
                f" AND sr_number > '{last}'",
                order="sr_number",
                limit=str(page_size),
            )
            ids.update(row["sr_number"] for row in rows)
            if len(rows) < page_size:
                return ids
            last = rows[-1]["sr_number"]

    def still_there(ids: list[str]) -> set[str]:
        """Look ids up directly, in case a row only moved to another month."""
        found: set[str] = set()
        for i in range(0, len(ids), CONFIRM_BATCH):
            batch = ids[i : i + CONFIRM_BATCH]
            quoted = ",".join("'" + sr.replace("'", "''") + "'" for sr in batch)
            rows = query(
                select="sr_number", where=f"sr_number in ({quoted})", limit=str(page_size)
            )
            found.update(row["sr_number"] for row in rows)
        return found

    portal = {
        date.fromisoformat(row["month"][:10]): int(row["n"])
        for row in query(
            select="date_trunc_ym(created_date) as month,count(*) as n",
            where=f"created_date >= '{seed_date}'",
            group="month",
            order="month",
            limit="1000",
        )
    }
    local = dict(
        conn.execute(
            "SELECT date_trunc('month', created_date)::date, count(*) "
            "FROM raw.service_requests WHERE created_date >= %s::date GROUP BY 1 ORDER BY 1",
            [seed_date],
        ).fetchall()
    )
    different = [month for month, n in local.items() if portal.get(month) != n]

    missing: list[str] = []
    for month in different:
        end = _next_month(month)
        stored = conn.execute(
            "SELECT sr_number FROM raw.service_requests "
            "WHERE created_date >= greatest(%s, %s::date) AND created_date < %s "
            "AND source_updated_at < "
            "(SELECT max(source_updated_at) - %s FROM raw.service_requests)",
            [month, seed_date, end, settle],
        ).fetchall()
        gone = sorted({sr for (sr,) in stored} - portal_ids(month, end))
        gone = sorted(set(gone) - still_there(gone))
        missing += gone
        log(f"{month:%Y-%m}: {local[month]:,} here, {portal.get(month, 0):,} on the portal, "
            f"{len(gone):,} deleted there")

    removed = 0
    if apply and missing:
        limit = max_share * sum(local.values())
        if len(missing) > limit:
            raise PruneError(
                f"{len(missing):,} rows look deleted, more than {max_share:.0%} of the table. "
                "Nothing was removed. The portal may be republishing; try again later."
            )
        with conn.transaction():
            removed = conn.execute(
                "DELETE FROM raw.service_requests WHERE sr_number = ANY(%s)", [missing]
            ).rowcount
    return PruneResult(len(different), missing, removed)

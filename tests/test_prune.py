import json
import re
from collections import Counter
from datetime import timedelta
from urllib.parse import parse_qs, urlparse

import pytest
import requests
import responses

from pipeline import cli
from pipeline.prune import PruneError, PruneResult, run_prune

URL = "https://example.test/resource/abcd-1234.json"
DELETED = "SR24-00000003"


@pytest.fixture
def portal(raw_rows):
    """A small stand-in for the live API that answers the queries prune sends."""
    rows = [dict(r) for r in raw_rows]
    queries = []

    def answer(request):
        q = {k: v[0] for k, v in parse_qs(urlparse(request.url).query).items()}
        where = q["$where"]
        queries.append(where)
        if "$group" in q:
            months = Counter(r["created_date"][:7] for r in rows)
            body = [{"month": f"{m}-01T00:00:00.000", "n": str(n)} for m, n in months.items()]
        elif " in (" in where:
            wanted = re.findall(r"'([^']+)'", where)
            body = [{"sr_number": r["sr_number"]} for r in rows if r["sr_number"] in wanted]
        else:
            start, end, last = re.findall(r"'([^']*)'", where)
            ids = sorted(r["sr_number"] for r in rows if start <= r["created_date"] < end)
            body = [{"sr_number": i} for i in ids if i > last][: int(q["$limit"])]
        return 200, {}, json.dumps(body)

    with responses.RequestsMock() as mock:
        mock.add_callback(responses.GET, URL, callback=answer)
        yield rows, queries


def prune(conn, **options):
    defaults = {"url": URL, "seed_date": "2024-01-01", "max_share": 0.5,
                "settle": timedelta(0), "log": lambda line: None}
    return run_prune(conn, requests.Session(), **defaults | options)


def ids(conn):
    return {sr for (sr,) in conn.execute("SELECT sr_number FROM raw.service_requests")}


def drop(rows, sr_number):
    rows[:] = [r for r in rows if r["sr_number"] != sr_number]


def test_nothing_deleted_needs_one_query(loaded, portal):
    _, queries = portal
    assert prune(loaded) == PruneResult(0, [], 0)
    assert len(queries) == 1


def test_lists_deleted_rows_and_keeps_them_by_default(loaded, portal):
    rows, _ = portal
    drop(rows, DELETED)
    assert prune(loaded) == PruneResult(1, [DELETED], 0)
    assert DELETED in ids(loaded)


@pytest.mark.parametrize("page_size", [2, 50])
def test_apply_removes_only_the_deleted_row(loaded, portal, page_size):
    rows, _ = portal
    drop(rows, DELETED)
    before = ids(loaded)
    assert prune(loaded, apply=True, page_size=page_size).removed == 1
    assert ids(loaded) == before - {DELETED}


def test_a_row_that_moved_to_another_month_is_kept(loaded, portal):
    rows, _ = portal
    next(r for r in rows if r["sr_number"] == DELETED)["created_date"] = "2024-02-02T10:00:00.000"
    assert prune(loaded, apply=True) == PruneResult(2, [], 0)


def test_a_row_still_being_published_is_kept(loaded, portal):
    rows, _ = portal
    drop(rows, DELETED)
    assert prune(loaded, apply=True, settle=timedelta(days=1)).missing == []


def test_refuses_to_remove_a_large_share(loaded, portal):
    rows, _ = portal
    rows.clear()
    before = ids(loaded)
    with pytest.raises(PruneError, match="Nothing was removed"):
        prune(loaded, apply=True, max_share=0.01)
    assert ids(loaded) == before


@pytest.mark.parametrize(("args", "applied"), [([], False), (["--apply"], True)])
def test_command(conn, database_url, monkeypatch, capsys, args, applied):
    monkeypatch.setenv("DATABASE_URL", database_url)

    def fake(connection, session, apply, app_token):
        assert apply is applied
        return PruneResult(1, [DELETED], int(apply))

    monkeypatch.setattr(cli, "run_prune", fake)
    assert cli.main(["prune", *args]) == 0
    out = capsys.readouterr().out
    assert f"1 rows deleted on the portal, {int(applied)} removed" in out
    assert ("--apply" in out) is not applied

"""Waits that count open requests, checked by hand and against a second version in Python."""

import random
from datetime import datetime, timedelta

import pytest

from pipeline.load import load_page

START = datetime(2024, 1, 1)
AS_OF = datetime(2024, 6, 1)


def _load(conn, template, requests):
    """Load (created, hours to close or None) pairs, plus one info call that sets the date."""
    rows = [
        dict(
            template,
            sr_number=f"T{i:06}",
            status="Open" if hours is None else "Completed",
            created_date=created.isoformat(),
            closed_date=None if hours is None else (created + timedelta(hours=hours)).isoformat(),
        )
        for i, (created, hours) in enumerate(requests)
    ]
    newest = dict(template, sr_number="NEWEST", sr_type="311 INFORMATION ONLY CALL")
    newest |= {"created_date": AS_OF.isoformat(), "closed_date": AS_OF.isoformat()}
    load_page(conn, [*rows, newest])


def _wait(conn):
    return conn.execute(
        "SELECT requests, still_open, median_hours, p90_hours FROM mart.v_type_year_wait"
    ).fetchone()


def test_worked_out_by_hand(conn, raw_rows):
    # 5 requests: closed after 4, 10, 24 and 48 hours, and one still open after 30.
    # Still waiting: 4/5, then 3/5, then 2/5 at 24 hours, then 0 at 48.
    open_since = AS_OF - timedelta(hours=30)
    closed = [(START, hours) for hours in (4, 10, 24, 48)]
    _load(conn, raw_rows[0], [*closed, (open_since, None)])
    assert _wait(conn) == (5, 1, 24, 48)


def test_unknown_until_enough_have_closed(conn, raw_rows):
    _load(conn, raw_rows[0], [(START, 4), (START, None), (START, None)])
    assert _wait(conn) == (3, 2, None, None)


def test_half_closed_is_exactly_the_median(conn, raw_rows):
    _load(conn, raw_rows[0], [(START, 4), (START, 10), (START, None), (START, None)])
    assert _wait(conn) == (4, 2, 10, None)


@pytest.mark.parametrize("seed", range(5))
def test_agrees_with_a_plain_python_version(conn, raw_rows, seed):
    rng = random.Random(seed)
    requests = []
    for _ in range(300):
        created = START + timedelta(hours=rng.randrange(3000))
        hours = rng.randrange(1, 2000)  # whole hours, so some are tied
        so_far = (AS_OF - created) / timedelta(hours=1)
        requests.append((created, hours if hours <= so_far else None))
    _load(conn, raw_rows[0], requests)

    waits = [
        ((AS_OF - created) / timedelta(hours=1) if hours is None else hours, hours is not None)
        for created, hours in requests
    ]
    share, median, p90 = 1.0, None, None
    for hours in sorted({h for h, closed in waits if closed}):
        waiting = sum(h >= hours for h, _ in waits)
        share *= 1 - sum(h == hours and closed for h, closed in waits) / waiting
        if median is None and share <= 0.5 + 1e-9:
            median = hours
        if p90 is None and share <= 0.1 + 1e-9:
            p90 = hours
    assert _wait(conn)[2:] == (pytest.approx(median), p90 and pytest.approx(p90))


def test_area_range_holds_the_median_and_narrows_with_more_requests(conn, raw_rows):
    def width(count):
        _load(conn, raw_rows[0], [(START, 1 + i % 100) for i in range(count)])
        low, median, high = conn.execute(
            "SELECT median_low, median_hours, median_high FROM mart.v_area_type"
        ).fetchone()
        assert low <= median <= high
        return high - low

    assert width(100) == 19  # positions 40.2 and 59.8 of 100 round up to the 41st and 60th
    assert width(900) < 10

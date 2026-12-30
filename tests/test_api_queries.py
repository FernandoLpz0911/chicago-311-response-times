"""The Java API's own tests mock the database, so run its queries against the real views here."""

import re
from pathlib import Path

import pytest

from pipeline.migrate import refresh

API = Path(__file__).parent.parent / "chicago-311-api" / "src" / "main" / "java"
FLOAT8 = 701  # the only Postgres type the driver returns as a Java Double here


def queries():
    for path in sorted(API.rglob("*Repository.java")):
        java = path.read_text()
        doubles = set(re.findall(r'\(Double\) rs\.getObject\("(\w+)"\)', java))
        for name, sql in re.findall(r'String (\w+) = """(.*?)"""', java, re.S):
            yield pytest.param(sql, doubles, id=f"{path.stem}.{name}")


def test_finds_the_queries():
    assert len(list(queries())) >= 10


@pytest.mark.parametrize("sql, doubles", list(queries()))
def test_api_query_runs(loaded, sql, doubles):
    refresh(loaded)
    sql = sql.replace(":type", "%(type)s")
    cursor = loaded.execute(sql, {"type": "Pothole in Street Complaint"})

    assert cursor.fetchall()
    for column in cursor.description:
        if column.name in doubles:
            assert column.type_code == FLOAT8, f"{column.name} would fail the cast to Double"

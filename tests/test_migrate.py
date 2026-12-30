from pipeline.migrate import SQL_ROOT, apply_migrations, refresh

SCHEMA_FILES = [
    "schema/001_schemas.sql",
    "schema/002_raw_service_requests.sql",
    "schema/003_meta_load_state.sql",
    "schema/004_ref_community_areas.sql",
    "schema/005_request_indexes.sql",
]


def test_sql_root_points_at_repo_sql_dir():
    assert (SQL_ROOT / "schema" / "001_schemas.sql").is_file()


def test_migrations_create_tables(conn):
    rows = conn.execute(
        "SELECT table_schema || '.' || table_name FROM information_schema.tables "
        "WHERE table_schema IN ('raw', 'meta', 'ref') ORDER BY 1"
    ).fetchall()
    assert [r[0] for r in rows] == [
        "meta.load_state",
        "meta.schema_file",
        "raw.service_requests",
        "ref.community_areas",
    ]


def test_migrations_create_mart_schema(conn):
    row = conn.execute(
        "SELECT 1 FROM information_schema.schemata WHERE schema_name = 'mart'"
    ).fetchone()
    assert row == (1,)


def test_schema_files_run_once_and_in_order(conn):
    names = conn.execute("SELECT name FROM meta.schema_file ORDER BY applied_at, name").fetchall()
    assert [f"schema/{name}" for (name,) in names] == SCHEMA_FILES
    assert not any(path.startswith("schema/") for path in apply_migrations(conn))


def test_a_database_from_before_schema_files_were_tracked_keeps_its_rows(loaded):
    loaded.execute("DROP TABLE meta.schema_file")
    applied = apply_migrations(loaded)
    assert applied[: len(SCHEMA_FILES)] == SCHEMA_FILES
    assert loaded.execute("SELECT count(*) FROM raw.service_requests").fetchone() == (13,)


def test_the_stored_summary_changes_only_when_refreshed(loaded):
    def stored():
        return loaded.execute("SELECT * FROM mart.area_type ORDER BY 1, 3").fetchall()

    assert stored() == []  # made before the rows were loaded
    refresh(loaded)
    assert stored() == loaded.execute("SELECT * FROM mart.v_area_type ORDER BY 1, 3").fetchall()
    assert len(stored()) == 3


def test_load_state_allows_only_one_row(conn):
    conn.execute("INSERT INTO meta.load_state (id, updated_at, row_id) VALUES (1, 'a', 'b')")
    row = conn.execute(
        "SELECT count(*) FROM pg_constraint WHERE conname LIKE 'load_state_id_check%'"
    ).fetchone()
    assert row[0] == 1

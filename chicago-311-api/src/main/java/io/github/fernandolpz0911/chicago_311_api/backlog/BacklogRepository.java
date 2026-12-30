package io.github.fernandolpz0911.chicago_311_api.backlog;

import java.util.List;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Reads the open-request backlog from the {@code mart.v_backlog} view. */
@Repository
public class BacklogRepository {

    private static final String BACKLOG_SQL = """
            SELECT sr_type, age_bucket, open_requests
            FROM mart.v_backlog
            ORDER BY sr_type, age_bucket
            """;

    private final JdbcClient jdbcClient;

    public BacklogRepository(JdbcClient jdbcClient) {
        this.jdbcClient = jdbcClient;
    }

    /** Every open-request count, by type and age bucket. */
    public List<Backlog> backlog() {
        return jdbcClient.sql(BACKLOG_SQL)
                .query((rs, rowNum) -> new Backlog(
                        rs.getString("sr_type"),
                        rs.getString("age_bucket"),
                        rs.getLong("open_requests")))
                .list();
    }
}

package io.github.fernandolpz0911.chicago_311_api.type;

import java.util.List;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Reads the per-type summary from the {@code mart.v_type_summary} view. */
@Repository
public class TypeSummaryRepository {

    // Slowest types first so the long-waits view reads top to bottom; types with no
    // completed requests have a null median and fall to the end.
    private static final String SUMMARY_SQL = """
            SELECT sr_type, requests, completed, median_hours, p90_hours
            FROM mart.v_type_summary
            ORDER BY median_hours DESC NULLS LAST, requests DESC
            """;

    private final JdbcClient jdbcClient;

    public TypeSummaryRepository(JdbcClient jdbcClient) {
        this.jdbcClient = jdbcClient;
    }

    /** Every request type, those with the longest median wait first. */
    public List<TypeSummary> summary() {
        return jdbcClient.sql(SUMMARY_SQL)
                .query((rs, rowNum) -> new TypeSummary(
                        rs.getString("sr_type"),
                        rs.getLong("requests"),
                        rs.getLong("completed"),
                        (Double) rs.getObject("median_hours"),
                        (Double) rs.getObject("p90_hours")))
                .list();
    }
}

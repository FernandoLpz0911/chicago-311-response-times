package io.github.fernandolpz0911.chicago_311_api.type;

import java.time.LocalDate;
import java.util.List;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Reads the per-type summary and monthly series from the {@code mart.v_type_*} views. */
@Repository
public class TypeSummaryRepository {

    // Slowest types first so the long-waits view reads top to bottom; types with no
    // completed requests have a null median and fall to the end.
    private static final String SUMMARY_SQL = """
            SELECT sr_type, requests, completed, median_hours, p90_hours
            FROM mart.v_type_summary
            ORDER BY median_hours DESC NULLS LAST, requests DESC
            """;

    private static final String MONTHLY_SQL = """
            SELECT sr_type, month, requests, completed, median_hours, p90_hours
            FROM mart.v_type_month
            ORDER BY sr_type, month
            """;

    private static final String MONTHLY_FOR_TYPE_SQL = """
            SELECT sr_type, month, requests, completed, median_hours, p90_hours
            FROM mart.v_type_month
            WHERE sr_type = :type
            ORDER BY month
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

    /** The monthly series for every type, by type then month. */
    public List<TypeMonth> monthly() {
        return jdbcClient.sql(MONTHLY_SQL).query(MONTH_MAPPER).list();
    }

    /** The monthly series for one type, oldest month first. */
    public List<TypeMonth> monthly(String type) {
        return jdbcClient.sql(MONTHLY_FOR_TYPE_SQL).param("type", type).query(MONTH_MAPPER).list();
    }

    private static final RowMapper<TypeMonth> MONTH_MAPPER =
            (rs, rowNum) -> new TypeMonth(
                    rs.getString("sr_type"),
                    rs.getObject("month", LocalDate.class),
                    rs.getLong("requests"),
                    rs.getLong("completed"),
                    (Double) rs.getObject("median_hours"),
                    (Double) rs.getObject("p90_hours"));
}

package io.github.fernandolpz0911.chicago_311_api.city;

import java.time.LocalDate;
import java.util.List;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Reads the citywide monthly series from the {@code mart.v_city_month} view. */
@Repository
public class CityMonthRepository {

    private static final String MONTHLY_SQL = """
            SELECT month, requests, completed, median_hours, p90_hours
            FROM mart.v_city_month
            ORDER BY month
            """;

    private final JdbcClient jdbcClient;

    public CityMonthRepository(JdbcClient jdbcClient) {
        this.jdbcClient = jdbcClient;
    }

    /** Every month present in the data, oldest first. */
    public List<CityMonth> monthly() {
        return jdbcClient.sql(MONTHLY_SQL)
                .query((rs, rowNum) -> new CityMonth(
                        rs.getObject("month", LocalDate.class),
                        rs.getLong("requests"),
                        rs.getLong("completed"),
                        (Double) rs.getObject("median_hours"),
                        (Double) rs.getObject("p90_hours")))
                .list();
    }
}

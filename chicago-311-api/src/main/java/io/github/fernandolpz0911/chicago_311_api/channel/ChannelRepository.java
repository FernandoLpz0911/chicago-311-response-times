package io.github.fernandolpz0911.chicago_311_api.channel;

import java.util.List;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Reads response time by intake channel from the {@code mart.v_origin} view. */
@Repository
public class ChannelRepository {

    private static final String ALL_SQL = """
            SELECT origin, sr_type, requests, completed, median_hours, p90_hours
            FROM mart.v_origin
            ORDER BY origin, sr_type
            """;

    private static final String FOR_TYPE_SQL = """
            SELECT origin, sr_type, requests, completed, median_hours, p90_hours
            FROM mart.v_origin
            WHERE sr_type = :type
            ORDER BY origin
            """;

    private static final RowMapper<Channel> MAPPER = (rs, rowNum) -> new Channel(
            rs.getString("origin"),
            rs.getString("sr_type"),
            rs.getLong("requests"),
            rs.getLong("completed"),
            (Double) rs.getObject("median_hours"),
            (Double) rs.getObject("p90_hours"));

    private final JdbcClient jdbcClient;

    public ChannelRepository(JdbcClient jdbcClient) {
        this.jdbcClient = jdbcClient;
    }

    /** Every channel and type pair. */
    public List<Channel> channels() {
        return jdbcClient.sql(ALL_SQL).query(MAPPER).list();
    }

    /** Channels for one request type. */
    public List<Channel> channels(String type) {
        return jdbcClient.sql(FOR_TYPE_SQL).param("type", type).query(MAPPER).list();
    }
}

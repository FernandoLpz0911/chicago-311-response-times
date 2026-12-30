package io.github.fernandolpz0911.chicago_311_api.area;

import java.util.List;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Reads the per-area views {@code mart.v_area_type} and {@code mart.v_area_centroid}. */
@Repository
public class AreaRepository {

    // Slowest areas first for a given type; comparing areas across all types at once would
    // mostly reflect which kinds of requests each area files, so a type filter is offered.
    private static final String AREAS_SQL = """
            SELECT community_area, area_name, sr_type, requests, completed, median_hours, p90_hours
            FROM mart.v_area_type
            ORDER BY sr_type, median_hours DESC NULLS LAST
            """;

    private static final String AREAS_FOR_TYPE_SQL = """
            SELECT community_area, area_name, sr_type, requests, completed, median_hours, p90_hours
            FROM mart.v_area_type
            WHERE sr_type = :type
            ORDER BY median_hours DESC NULLS LAST
            """;

    private static final String CENTROIDS_SQL = """
            SELECT community_area, area_name, latitude, longitude, requests
            FROM mart.v_area_centroid
            ORDER BY community_area
            """;

    private static final RowMapper<AreaType> AREA_MAPPER = (rs, rowNum) -> new AreaType(
            rs.getInt("community_area"),
            rs.getString("area_name"),
            rs.getString("sr_type"),
            rs.getLong("requests"),
            rs.getLong("completed"),
            (Double) rs.getObject("median_hours"),
            (Double) rs.getObject("p90_hours"));

    private final JdbcClient jdbcClient;

    public AreaRepository(JdbcClient jdbcClient) {
        this.jdbcClient = jdbcClient;
    }

    /** Area and type pairs across the city. */
    public List<AreaType> areas() {
        return jdbcClient.sql(AREAS_SQL).query(AREA_MAPPER).list();
    }

    /** Areas for one request type, the longest median wait first. */
    public List<AreaType> areas(String type) {
        return jdbcClient.sql(AREAS_FOR_TYPE_SQL).param("type", type).query(AREA_MAPPER).list();
    }

    /** One point per community area, for a map. */
    public List<AreaCentroid> centroids() {
        return jdbcClient.sql(CENTROIDS_SQL)
                .query((rs, rowNum) -> new AreaCentroid(
                        rs.getInt("community_area"),
                        rs.getString("area_name"),
                        (Double) rs.getObject("latitude"),
                        (Double) rs.getObject("longitude"),
                        rs.getLong("requests")))
                .list();
    }
}

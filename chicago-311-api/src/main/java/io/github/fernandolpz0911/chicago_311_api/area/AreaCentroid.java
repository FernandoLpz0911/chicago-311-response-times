package io.github.fernandolpz0911.chicago_311_api.area;

/**
 * The average location of one community area's requests, as served by
 * {@code mart.v_area_centroid}, for plotting areas on a map.
 */
public record AreaCentroid(
        int communityArea,
        String areaName,
        Double latitude,
        Double longitude,
        long requests) {
}

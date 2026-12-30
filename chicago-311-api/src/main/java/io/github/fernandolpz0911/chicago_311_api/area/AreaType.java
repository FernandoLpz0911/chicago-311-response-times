package io.github.fernandolpz0911.chicago_311_api.area;

/**
 * One community area within one request type, as served by {@code mart.v_area_type}.
 *
 * <p>areaName is null when the area number is not in the reference table.
 * medianHours and p90Hours are null when nothing of that area and type has been completed.
 */
public record AreaType(
        int communityArea,
        String areaName,
        String type,
        long requests,
        long completed,
        Double medianHours,
        Double p90Hours) {
}

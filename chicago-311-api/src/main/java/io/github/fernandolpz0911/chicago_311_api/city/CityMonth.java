package io.github.fernandolpz0911.chicago_311_api.city;

import java.time.LocalDate;

/**
 * One month of citywide 311 activity, as served by {@code mart.v_city_month}.
 *
 * <p>medianHours and p90Hours are null for a month with no completed requests,
 * since a percentile over no rows is undefined.
 */
public record CityMonth(
        LocalDate month,
        long requests,
        long completed,
        Double medianHours,
        Double p90Hours) {
}

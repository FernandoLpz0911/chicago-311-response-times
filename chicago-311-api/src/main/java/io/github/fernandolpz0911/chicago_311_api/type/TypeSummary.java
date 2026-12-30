package io.github.fernandolpz0911.chicago_311_api.type;

/**
 * One service-request type over the whole period, as served by {@code mart.v_type_summary}.
 *
 * <p>medianHours and p90Hours are null for a type with no completed requests
 * (open or canceled only), since a percentile over no rows is undefined.
 */
public record TypeSummary(
        String type,
        long requests,
        long completed,
        Double medianHours,
        Double p90Hours) {
}

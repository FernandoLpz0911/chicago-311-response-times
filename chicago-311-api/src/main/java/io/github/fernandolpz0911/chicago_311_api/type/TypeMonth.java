package io.github.fernandolpz0911.chicago_311_api.type;

import java.time.LocalDate;

/**
 * One month of one service-request type, as served by {@code mart.v_type_month}.
 *
 * <p>medianHours and p90Hours are null for a month with no completed requests.
 */
public record TypeMonth(
        String type,
        LocalDate month,
        long requests,
        long completed,
        Double medianHours,
        Double p90Hours) {
}

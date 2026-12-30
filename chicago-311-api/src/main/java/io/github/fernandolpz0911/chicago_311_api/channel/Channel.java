package io.github.fernandolpz0911.chicago_311_api.channel;

/**
 * One intake channel within one request type, as served by {@code mart.v_origin}.
 *
 * <p>medianHours and p90Hours are null when nothing of that channel and type
 * has been completed.
 */
public record Channel(
        String origin,
        String type,
        long requests,
        long completed,
        Double medianHours,
        Double p90Hours) {
}

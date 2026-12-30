package io.github.fernandolpz0911.chicago_311_api.backlog;

/**
 * Open requests of one type in one age bucket, as served by {@code mart.v_backlog}.
 *
 * <p>Age is measured from the snapshot time (the latest created date in the data),
 * not from now, so the buckets do not drift between loads.
 */
public record Backlog(
        String type,
        String ageBucket,
        long openRequests) {
}

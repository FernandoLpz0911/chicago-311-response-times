-- Median and 90th percentile wait by type and year, with open requests counted.
--
-- A plain median can only use closed requests, and the slowest ones are the most likely to still
-- be open. This is the Kaplan-Meier estimate: an open request counts as "at least this long so
-- far", measured up to the newest request in the data. For every waiting time it takes the share
-- of requests that waited that long and closed right then. Multiplying the rest together gives the
-- share still waiting. exp(sum(ln())) is how SQL multiplies down a column.
--
-- The answer is NULL when too few requests have closed to know it yet. Canceled requests are left
-- out: nobody was meant to close them.
CREATE OR REPLACE VIEW mart.v_type_year_wait AS
WITH as_of AS (
    SELECT max(created_date) AS ts FROM raw.service_requests
),
waits AS (
    SELECT
        c.sr_type,
        extract(year FROM c.created_date)::int AS year,
        c.status = 'Completed' AS closed,
        coalesce(
            c.response_hours,
            extract(epoch FROM a.ts - c.created_date)::double precision / 3600
        ) AS hours
    FROM mart.v_requests_clean AS c
    CROSS JOIN as_of AS a
    WHERE c.status IN ('Open', 'Completed')
),
by_hours AS (
    SELECT
        sr_type,
        year,
        hours,
        count(*) AS requests,
        count(*) FILTER (WHERE closed) AS closed,
        sum(count(*)) OVER (PARTITION BY sr_type, year ORDER BY hours DESC) AS waiting
    FROM waits
    GROUP BY sr_type, year, hours
),
still_waiting AS (
    SELECT
        sr_type,
        year,
        hours,
        requests,
        closed,
        -- ln(0) is an error, so the last request to close is handled on its own.
        CASE
            WHEN bool_or(closed = waiting) OVER so_far THEN 0
            ELSE exp(
                sum(CASE WHEN closed < waiting THEN ln(1 - closed / waiting::double precision) END)
                    OVER so_far
            )
        END AS share
    FROM by_hours
    WINDOW so_far AS (PARTITION BY sr_type, year ORDER BY hours)
)
-- The tiny extra allows for rounding when the share lands exactly on 0.5 or 0.1.
SELECT
    sr_type,
    year,
    sum(requests)::bigint AS requests,
    sum(requests - closed)::bigint AS still_open,
    min(hours) FILTER (WHERE share <= 0.5 + 1e-9) AS median_hours,
    min(hours) FILTER (WHERE share <= 0.1 + 1e-9) AS p90_hours
FROM still_waiting
GROUP BY sr_type, year;

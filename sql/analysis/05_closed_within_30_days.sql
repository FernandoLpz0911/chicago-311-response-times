-- The same question as 03, with open requests counted. A median can only use requests that have
-- closed, so recent years look faster than they are. The share closed within 30 days can count a
-- request that is still open as "not yet", as long as it was opened at least 30 days before the
-- newest request in the data. Canceled requests are left out: nobody was meant to close them.
WITH top_types AS (
    SELECT sr_type
    FROM mart.v_requests_clean
    GROUP BY sr_type
    ORDER BY count(*) DESC
    LIMIT 10
),
as_of AS (
    SELECT max(created_date) AS ts FROM raw.service_requests
),
old_enough AS (
    SELECT
        c.sr_type,
        extract(year FROM c.created_date) AS year,
        coalesce(c.response_hours <= 30 * 24, false) AS in_time
    FROM mart.v_requests_clean AS c
    JOIN top_types AS t USING (sr_type)
    CROSS JOIN as_of AS a
    WHERE c.status IN ('Open', 'Completed')
      AND c.created_date <= a.ts - interval '30 days'
)
SELECT
    sr_type,
    count(*) AS requests,
    round(100 * avg(in_time::int) FILTER (WHERE year = 2023), 1) AS pct_2023,
    round(100 * avg(in_time::int) FILTER (WHERE year = 2024), 1) AS pct_2024,
    round(100 * avg(in_time::int) FILTER (WHERE year = 2025), 1) AS pct_2025,
    round(100 * avg(in_time::int) FILTER (WHERE year = 2026), 1) AS pct_2026
FROM old_enough
GROUP BY sr_type
ORDER BY requests DESC;

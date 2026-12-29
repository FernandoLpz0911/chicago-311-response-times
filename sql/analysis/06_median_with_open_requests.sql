-- Finding 3 again, with open requests counted as "at least this long so far". See
-- sql/views/100_v_type_year_wait.sql for how. An empty year means fewer than half of its requests
-- have closed, so the median is not known yet.
WITH top_types AS (
    SELECT sr_type
    FROM mart.v_requests_clean
    GROUP BY sr_type
    ORDER BY count(*) DESC
    LIMIT 10
)
SELECT
    w.sr_type,
    sum(w.requests) AS requests,
    sum(w.still_open) AS still_open,
    round((max(w.median_hours) FILTER (WHERE w.year = 2023))::numeric, 1) AS median_2023,
    round((max(w.median_hours) FILTER (WHERE w.year = 2024))::numeric, 1) AS median_2024,
    round((max(w.median_hours) FILTER (WHERE w.year = 2025))::numeric, 1) AS median_2025,
    round((max(w.median_hours) FILTER (WHERE w.year = 2026))::numeric, 1) AS median_2026
FROM mart.v_type_year_wait AS w
JOIN top_types AS t USING (sr_type)
GROUP BY w.sr_type
ORDER BY requests DESC;

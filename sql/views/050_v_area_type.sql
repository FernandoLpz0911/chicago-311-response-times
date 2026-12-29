-- Response time by community area within each request type. Comparing areas across all
-- types at once would mostly reflect which kinds of requests each area files.
--
-- median_low and median_high are a 95% range for the median: with n completed requests it lies
-- between the ones at positions n/2 - 0.98 * sqrt(n) and n/2 + 0.98 * sqrt(n), sorted by wait.
-- Few requests give a wide range.
CREATE OR REPLACE VIEW mart.v_area_type AS
WITH counted AS (
    SELECT
        community_area,
        sr_type,
        response_hours,
        count(response_hours) OVER (PARTITION BY community_area, sr_type) AS completed
    FROM mart.v_requests_clean
    WHERE community_area IS NOT NULL
)
SELECT
    c.community_area,
    a.name AS area_name,
    c.sr_type,
    count(*) AS requests,
    c.completed,
    percentile_cont(0.5) WITHIN GROUP (ORDER BY c.response_hours) AS median_hours,
    percentile_cont(0.9) WITHIN GROUP (ORDER BY c.response_hours) AS p90_hours,
    percentile_disc(greatest(0, 0.5 - 0.98 / sqrt(nullif(c.completed, 0))))
        WITHIN GROUP (ORDER BY c.response_hours) AS median_low,
    percentile_disc(least(1, 0.5 + 0.98 / sqrt(nullif(c.completed, 0))))
        WITHIN GROUP (ORDER BY c.response_hours) AS median_high
FROM counted AS c
LEFT JOIN ref.community_areas AS a ON a.area_number = c.community_area
GROUP BY c.community_area, a.name, c.sr_type, c.completed;

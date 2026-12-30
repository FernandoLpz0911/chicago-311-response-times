-- What the other numbers are based on.
SELECT
    (SELECT max(created_date) FROM raw.service_requests) AS newest_request,
    (SELECT count(*) FROM raw.service_requests) AS requests_loaded,
    count(*) AS requests_after_cleaning,
    count(response_hours) AS completed
FROM mart.v_requests_clean;

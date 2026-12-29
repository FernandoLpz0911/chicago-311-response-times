-- Status and community area have too few distinct values for an index to help, and the new index
-- also covers lookups by type alone.
DROP INDEX IF EXISTS raw.service_requests_status_idx;
DROP INDEX IF EXISTS raw.service_requests_community_area_idx;
DROP INDEX IF EXISTS raw.service_requests_sr_type_idx;
CREATE INDEX IF NOT EXISTS service_requests_type_created_idx
    ON raw.service_requests (sr_type, created_date);

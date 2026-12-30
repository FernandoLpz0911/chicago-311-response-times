-- A stored copy of v_area_type, so one area can be looked up without reading every request.
-- chi311 refresh recalculates it, and every load does that too. The unique index lets it be read
-- during a refresh.
CREATE MATERIALIZED VIEW mart.area_type AS SELECT * FROM mart.v_area_type;
CREATE UNIQUE INDEX area_type_key ON mart.area_type (community_area, sr_type);

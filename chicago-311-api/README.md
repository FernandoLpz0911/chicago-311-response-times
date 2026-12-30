# Chicago 311 API

A small Spring Boot service that serves the response-time figures built by the SQL
views in `sql/`. It reads from the `mart` views over JDBC and returns JSON.

## Endpoints

### GET /api/city/monthly

Citywide request volume and response time, one row per month, oldest first. Backed by
`mart.v_city_month`.

Each item has:

- `month`: first day of the month
- `requests`: all requests created that month
- `completed`: how many of those have been closed
- `medianHours`: median hours from open to close (null when nothing completed)
- `p90Hours`: 90th-percentile hours from open to close (null when nothing completed)

Example:

    GET /api/city/monthly

    [
      { "month": "2024-01-01", "requests": 1000, "completed": 800, "medianHours": 12.5, "p90Hours": 72.0 },
      { "month": "2024-02-01", "requests": 1200, "completed": 900, "medianHours": 10.0, "p90Hours": 60.0 }
    ]

### GET /api/types

Each service-request type over the whole period, the longest median wait first. Backed by
`mart.v_type_summary`. A type with no completed requests keeps a null median and sorts last.

Each item has:

- `type`: the service-request type
- `requests`: all requests of that type
- `completed`: how many have been closed
- `medianHours`: median hours from open to close (null when nothing completed)
- `p90Hours`: 90th-percentile hours from open to close (null when nothing completed)

Example:

    GET /api/types

    [
      { "type": "Pothole in Street Complaint", "requests": 5000, "completed": 4800, "medianHours": 48.0, "p90Hours": 240.0 },
      { "type": "Graffiti Removal Request", "requests": 3000, "completed": 2950, "medianHours": 12.0, "p90Hours": 36.0 }
    ]

### GET /api/types/monthly

The monthly series for every type, or for one type with `?type=`. Backed by `mart.v_type_month`.
Fields match `/api/city/monthly` with an added `type`.

    GET /api/types/monthly?type=Pothole%20in%20Street%20Complaint

    [
      { "type": "Pothole in Street Complaint", "month": "2024-01-01", "requests": 500, "completed": 480, "medianHours": 48.0, "p90Hours": 240.0 }
    ]

### GET /api/backlog

Requests still open, grouped by type and how long they have waited. Backed by `mart.v_backlog`.
Age is measured from the snapshot time (the latest created date in the data), not from now, so
the buckets do not drift between loads.

Each item has:

- `type`: the service-request type
- `ageBucket`: one of `1: <1 day`, `2: 1-7 days`, `3: 7-30 days`, `4: 30-90 days`, `5: 90+ days`
- `openRequests`: open requests of that type in that bucket

Example:

    GET /api/backlog

    [
      { "type": "Pothole in Street Complaint", "ageBucket": "4: 30-90 days", "openRequests": 120 },
      { "type": "Pothole in Street Complaint", "ageBucket": "5: 90+ days", "openRequests": 45 }
    ]

### GET /api/channels

Response time by how a request came in (phone, web, app) within each type, or for one type
with `?type=`. Backed by `mart.v_origin`.

Each item has `origin`, `type`, `requests`, `completed`, `medianHours` and `p90Hours`.

    GET /api/channels?type=Pothole%20in%20Street%20Complaint

    [
      { "origin": "Mobile Device", "type": "Pothole in Street Complaint", "requests": 1500, "completed": 1480, "medianHours": 40.0, "p90Hours": 180.0 },
      { "origin": "Phone Call", "type": "Pothole in Street Complaint", "requests": 2000, "completed": 1900, "medianHours": 60.0, "p90Hours": 300.0 }
    ]

### GET /api/areas

Response time by Chicago community area, for every type or for one type with `?type=`. Backed by
`mart.v_area_type`. Comparing areas within a single type is the meaningful view; across all types
it mostly reflects which kinds of requests each area files. `areaName` is null for an area number
not in the reference table.

    GET /api/areas?type=Pothole%20in%20Street%20Complaint

    [
      { "communityArea": 8, "areaName": "NEAR NORTH SIDE", "type": "Pothole in Street Complaint", "requests": 400, "completed": 390, "medianHours": 50.0, "p90Hours": 220.0 }
    ]

### GET /api/areas/map

One point per community area (the average location of its requests), for plotting on a map.
Backed by `mart.v_area_centroid`.

    GET /api/areas/map

    [
      { "communityArea": 8, "areaName": "NEAR NORTH SIDE", "latitude": 41.9, "longitude": -87.63, "requests": 400 }
    ]

## Running

    ./mvnw spring-boot:run

The service needs a Postgres with the `mart` views loaded. Point it at one with the
standard Spring datasource properties (`spring.datasource.url`, `username`, `password`).

## Tests

    ./mvnw test

The controller has a web-layer test that mocks the data access, so it runs without a
database. The full context test uses Testcontainers and needs Docker.

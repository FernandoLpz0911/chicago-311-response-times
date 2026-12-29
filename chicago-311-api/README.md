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

## Running

    ./mvnw spring-boot:run

The service needs a Postgres with the `mart` views loaded. Point it at one with the
standard Spring datasource properties (`spring.datasource.url`, `username`, `password`).

## Tests

    ./mvnw test

The controller has a web-layer test that mocks the data access, so it runs without a
database. The full context test uses Testcontainers and needs Docker.

# Approval Workflow REST API (HttpOnly JWT Cookie + CSRF)

Spring Boot 3.5 + Java 21 + MongoDB REST API with Spring Security, HttpOnly `accessToken` cookie JWT authentication, and `XSRF-TOKEN` / `X-XSRF-TOKEN` CSRF protection.

## Quick Start

1. Start MongoDB and import the included sample data:
   ```bash
   docker compose up -d
   mongoimport --db approval_flow_db --collection users --file sample-data/users.json --jsonArray --drop
   mongoimport --db approval_flow_db --collection requests --file sample-data/requests.json --jsonArray --drop
   ```
2. Run the application:
   ```bash
   mvn spring-boot:run
   ```
3. Open Swagger UI at `http://localhost:8080/swagger-ui.html`.

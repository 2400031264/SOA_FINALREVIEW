# GridPulse – Enterprise Smart Grid Energy Telemetry & Anomaly Monitoring System

Spring Boot 3.2 / Spring Cloud 2023.0 microservices project (Java 17, Maven multi-module).

| Module | Port | Role |
|---|---|---|
| eureka-server | 8761 | Service discovery |
| api-gateway | 8080 | Single entry point: routing (lb://), CORS, **JWT validation + role checks** |
| auth-service | 8081 | Register / login, BCrypt, **JWT generation**, Spring Security |
| meter-service | 8082 | Meter registration & CRUD (Meter table) |
| usage-service | 8083 | Telemetry ingestion (single + batch), history, usage reports (Usage table) |
| alert-service | 8084 | Threshold rules, breach evaluation (Alert table) |

Inter-service communication (OpenFeign + Eureka + Spring Cloud LoadBalancer):
`Usage → Meter` (validates the meter is ACTIVE) → saves reading → `Usage → Alert` (threshold evaluation) → `Alert → Meter` (validates meter).

## Database (PostgreSQL)
Every service has its **own PostgreSQL database** (database-per-service) and connects with Spring Data JPA + the `org.postgresql` driver:

| Service | Database | Table |
|---|---|---|
| auth-service | `gridpulse_auth` | `users` |
| meter-service | `gridpulse_meter` | `meters` |
| usage-service | `gridpulse_usage` | `meter_usage` |
| alert-service | `gridpulse_alert` | `alerts` |

(columns exactly as in the question: meter_id, user_id, location, status / usage_id, meter_id, consumption_units, timestamp / alert_id, meter_id, threshold_value, alert_status).
The usage table is named `meter_usage` because `usage` is a reserved word in SQL.

### Setup (one time)
1. Install PostgreSQL 14+ and make sure it is running on `localhost:5432`.
2. Create the role and the four databases (run as the `postgres` superuser):
```bash
psql -U postgres -f database/schema.sql
```
This creates role `gridpulse` / password `gridpulse123` and the 4 databases + tables.
Tables are also created/updated automatically by Hibernate (`ddl-auto: update`), so only the role and databases are strictly required.
3. Start the services. Demo users and meters are seeded automatically on first start.

### Connection settings
Each service's `application.yml` contains:
```yaml
spring:
  datasource:
    url: ${DB_URL:jdbc:postgresql://localhost:5432/gridpulse_auth}   # gridpulse_meter / _usage / _alert for the others
    driver-class-name: org.postgresql.Driver
    username: ${DB_USER:gridpulse}
    password: ${DB_PASSWORD:gridpulse123}
```
Using your own PostgreSQL user instead (for example `postgres`)? Set environment variables before starting:
```bash
export DB_USER=postgres
export DB_PASSWORD=your_password
# different host/port -> set DB_URL=jdbc:postgresql://myhost:5432/<database> (per service)
```
`database/data.sql` is an optional sample-data script (not needed, services seed themselves).

## Run (Java 17 + Maven + PostgreSQL)
```bash
mvn clean install -DskipTests
# one terminal each, in this order:
mvn -pl eureka-server spring-boot:run
mvn -pl auth-service  spring-boot:run
mvn -pl meter-service spring-boot:run
mvn -pl usage-service spring-boot:run
mvn -pl alert-service spring-boot:run
mvn -pl api-gateway   spring-boot:run
```
Eureka dashboard: http://localhost:8761   |   API: http://localhost:8080

## Demo accounts
`admin / admin123` (ADMIN), `john / john123` (USER, owns meters 1,2), `priya / priya123` (USER, owns meter 3)

## Demo calls (all through the gateway, port 8080)
```bash
# 1. login
TOKEN=$(curl -s -X POST localhost:8080/auth/login -H 'Content-Type: application/json' \
  -d '{"username":"admin","password":"admin123"}' | sed 's/.*"token":"\([^"]*\)".*/\1/')

# 2. admin: register a meter, configure a threshold
curl -X POST localhost:8080/api/meters -H "Authorization: Bearer $TOKEN" -H 'Content-Type: application/json' \
  -d '{"userId":2,"location":"Home - Tadepalle","status":"ACTIVE"}'
curl -X POST localhost:8080/api/alerts -H "Authorization: Bearer $TOKEN" -H 'Content-Type: application/json' \
  -d '{"meterId":1,"thresholdValue":100}'

# 3. push telemetry (single / batch) – breach triggers an alert
curl -X POST localhost:8080/api/usage -H "Authorization: Bearer $TOKEN" -H 'Content-Type: application/json' \
  -d '{"meterId":1,"consumptionUnits":150.5}'
curl -X POST localhost:8080/api/usage/batch -H "Authorization: Bearer $TOKEN" -H 'Content-Type: application/json' \
  -d '[{"meterId":1,"consumptionUnits":10},{"meterId":1,"consumptionUnits":20}]'

# 4. reports and alerts
curl localhost:8080/api/usage/meter/1/report -H "Authorization: Bearer $TOKEN"
curl localhost:8080/api/usage/meter/1?from=2026-11-01T00:00:00 -H "Authorization: Bearer $TOKEN"
curl localhost:8080/api/alerts/meter/1 -H "Authorization: Bearer $TOKEN"
curl 'localhost:8080/api/alerts?status=TRIGGERED' -H "Authorization: Bearer $TOKEN"

# 5. security checks
curl -i localhost:8080/api/meters                       # 401 no token
# login as john -> POST /api/meters returns 403 (needs ADMIN); GET /api/meters returns only john's meters
```

## API summary
| Method & path | Who |
|---|---|
| POST /auth/register, POST /auth/login | public |
| GET /auth/validate | any authenticated |
| GET /auth/users, POST /auth/users/admin | ADMIN |
| POST/PUT/PATCH/DELETE /api/meters… | ADMIN |
| GET /api/meters, /my, /user/{id}, /{id} | authenticated (USER sees own only) |
| POST /api/usage, POST /api/usage/batch | authenticated |
| GET /api/usage/meter/{id}, /report | authenticated (USER: own meters only) |
| POST/PUT/PATCH/DELETE /api/alerts… | ADMIN |
| GET /api/alerts/meter/{id}, /{id} | authenticated (USER: own meters only) |
| GET /api/alerts[?status=] | ADMIN |

## Tests
`mvn test` – JUnit 5 + AssertJ + Mockito + Spring Boot Test (MockMvc, in-memory H2 so **no PostgreSQL is needed to run tests**, Feign clients mocked):
JWT generation/validation/expiry, auth flow (register/login/401/403), gateway filter (401/403/pass-through),
meter CRUD + ownership, usage ingestion/batch/report/error paths, alert evaluation and rules.

## Notes for the review / demo
* Rubric mapping: Eureka + gateway lb:// routes (service discovery, load balancing) · JWT with expiry, role-based access, protected endpoints, uniform JSON error handling · Feign inter-service calls with 404/409/503 mapping · Spring Data JPA CRUD, query methods, JPQL aggregates, `@Transactional` · PostgreSQL (database-per-service).
* Clients should call only the gateway (8080); the business services are reached through it.
* Change `JWT_SECRET` for anything beyond a demo (gateway and auth-service must share it).
* Alert "notification" is a log line (`THRESHOLD BREACH ...`) in `AlertService.trigger` – plug in e-mail/SMS there if required.
* Create a GitHub repo and commit per team member (Review 1/2 rubric asks for visible individual contributions).

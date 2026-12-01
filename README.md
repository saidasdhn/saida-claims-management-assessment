# Chubb Claims Management Assessment

The Java 21 Spring Boot backend uses Spring MVC, Data JPA, Spring Security,
Bean Validation and embedded H2. Milestone 2 supports claim submission,
claimant ownership, and officer pickup.

## Verify the backend

From the project root in PowerShell:

```powershell
Set-Location backend
.\mvnw.cmd -B clean verify
```

The first run needs HTTPS access to Maven Central for the wrapper distribution
and project dependencies. In the restricted terminal, use scoped network
permission for that command.

## Run the local API

From `backend`, run `.\mvnw.cmd spring-boot:run` and connect to
`http://127.0.0.1:8080`. The in-memory H2 database resets on restart.
The built-in HTTP Basic users are fictional demo accounts.

| Role | Username | Demo password |
| --- | --- | --- |
| Claimant | `claimant` | `claimant-demo` |
| Officer | `officer` | `officer-demo` |

Send HTTP Basic credentials on each request. Before a write, call
`GET /api/csrf`, retain its session cookie, and send the returned `token`
in the header named by `headerName`.

| Endpoint | Access and result |
| --- | --- |
| `POST /api/claims` | Claimant. Creates a claim and returns `201` with its location. |
| `GET /api/claims` | Claimant. Lists their own claims, newest first. |
| `GET /api/claims/{id}` | Claimant owner or officer. Returns details and status history. |
| `GET /api/officer/claims` | Officer. Lists claims awaiting pickup, oldest first. |
| `POST /api/officer/claims/{id}/pickup` | Officer. Assigns the claim to the authenticated officer and moves it to `UNDER_REVIEW`. A second pickup returns `409`. |

Example submission body:

```json
{"type":"MOTOR","market":"MALAYSIA","claimedAmount":1250.50,"description":"Fictional collision damage"}
```

Use `MOTOR` or `PROPERTY` and the uppercase country name from the market
list below. The server derives currency from the market and validates monetary
precision. Errors use JSON Problem Details. A claim owned by another claimant
returns `404` to the requesting claimant.

## Planned scope

The backend will expose REST APIs from a modular monolith with local demo
accounts and server-side role and ownership checks. Officers will review claims,
request additional information, and record a settlement decision or rejection.
Claimants will submit claims and respond to information requests. A settlement
decision records an amount payable. Payment execution is outside the MVP.

The six illustrative market and currency pairs are Malaysia/MYR, Singapore/SGD,
Thailand/THB, Indonesia/IDR, Philippines/PHP and Vietnam/VND. Financial summaries
will report amounts separately by currency.

Kafka is deferred because the MVP uses synchronous operations within one
application and has no external event consumers. The Angular frontend follows
verification of the backend functionality and tests.

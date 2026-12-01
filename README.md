# Chubb Claims Management Assessment

The Java 21 Spring Boot backend uses Spring MVC, Data JPA, Spring Security,
Bean Validation and embedded H2. The backend supports claim submission,
officer review and decisions, and workload and financial exposure reporting.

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
For a persistent local demo, run
`.\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=demo"` from `backend`.
The `demo` profile stores data in the ignored `backend/data/` directory and
updates the local schema on startup. Use one application process per database
file. Automated tests use the default isolated in-memory database.
The built-in HTTP Basic users are fictional demo accounts.

| Role | Username | Demo password |
| --- | --- | --- |
| Claimant | `claimant` | `claimant-demo` |
| Officer | `officer` | `officer-demo` |

Send HTTP Basic credentials on each request. Immediately before each write, call
`GET /api/csrf`, retain its session cookie, and send the returned `token`
in the header named by `headerName`. A later authenticated request can rotate
that session's token.

| Endpoint | Access and result |
| --- | --- |
| `POST /api/claims` | Claimant. Creates a claim and returns `201` with its location. |
| `GET /api/claims` | Claimant. Lists their own claims, newest first. |
| `GET /api/claims/{id}` | Claimant owner or officer. Returns details and status history. |
| `GET /api/officer/claims` | Officer. Lists claims awaiting pickup, oldest first. |
| `POST /api/officer/claims/{id}/pickup` | Officer. Assigns the claim to the authenticated officer and moves it to `UNDER_REVIEW`. A second pickup returns `409`. |
| `POST /api/officer/claims/{id}/information-requests` | Assigned officer. Send `{"message":"…"}` to request information and move the claim to `AWAITING_INFORMATION`. |
| `POST /api/claims/{id}/information-responses` | Claimant owner. Send `{"requestId":3,"message":"…"}` using the ID from `pendingInformationRequest` in claim details. Returns the claim to `UNDER_REVIEW`. |
| `POST /api/officer/claims/{id}/rejection` | Assigned officer. Send `{"reason":"…"}` to reject a claim under review. |
| `POST /api/officer/claims/{id}/settlement` | Assigned officer. Send `{"settlementAmount":900.00,"reason":"…"}` to record a settlement decision for a claim under review. |
| `GET /api/officer/dashboard` | Officer. Returns the unassigned queue, counts by status, assigned open workload, completed-decision counts, and outstanding claimed amounts by currency. |

Example submission body:

```json
{"type":"MOTOR","market":"MALAYSIA","claimedAmount":1250.50,"description":"Fictional collision damage"}
```

Use `MOTOR` or `PROPERTY` and the uppercase country name from the market
list below. The server derives currency from the market and validates monetary
precision. Errors use JSON Problem Details. A claim owned by another claimant
returns `404` to the requesting claimant.

## Workflow and reporting

The REST API runs in a modular monolith with local demo accounts and server-side
role and ownership checks. Each status history entry records the actor and time.
Information exchanges and decisions also record the submitted text. A stale or
duplicate information response returns `409`. A claimant may reply only to the
current request, and an officer may modify only claims assigned to them after
pickup.

`REJECTED` and `SETTLEMENT_DECIDED` are terminal. The settlement amount must be
positive, use the claim currency's precision, and be at most the claimed amount
under this fictional MVP rule. The decision records an approved amount only.
Payment execution is outside the MVP.

The six illustrative market and currency pairs are Malaysia/MYR, Singapore/SGD,
Thailand/THB, Indonesia/IDR, Philippines/PHP and Vietnam/VND. The dashboard
reports the claimed amounts of `SUBMITTED`, `UNDER_REVIEW` and
`AWAITING_INFORMATION` claims separately by currency. Completed claims contribute
to decision counts and are excluded from outstanding claimed amounts.

Kafka is deferred because the MVP uses synchronous operations within one
application and has no external event consumers. The Angular frontend follows
verification of the backend functionality and tests.

## Angular integration

- Use relative `/api` URLs and configure Angular's dev proxy to forward them to
  the Spring Boot loopback address. This keeps the browser on one origin and
  lets it retain the backend's session cookie.
- Keep the demo credentials in memory. Attach the HTTP Basic header to the
  application's API requests only. Clear credentials and cached CSRF state
  when switching users or signing out.
- Fetch `GET /api/csrf` with Basic credentials immediately before each write,
  then send the returned token under its `headerName` with the same session
  cookie. Serialize token-and-write pairs and avoid sending other API requests
  between the two calls. Basic authentication can rotate the session's CSRF
  token on each authenticated request. Use an interceptor for this token
  contract. Angular's default cookie-based XSRF handling does not read a token
  from this response.
- Treat `401` as a sign-in requirement and surface the Problem Details body
  for `403` and `409`. On an explicit CSRF token error, obtain a fresh token
  before retrying the user action. Keep the CSRF filter and backend
  authorisation enabled.

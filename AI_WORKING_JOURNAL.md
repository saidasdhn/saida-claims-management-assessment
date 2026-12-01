# AI working journal

## Planning and approval

- The user verified Java, Git, the portable Node.js runtime and npm, and the
  requested VS Code packs. Codex checked the local tools and used read-only
  HTTPS requests to verify registry and Spring Initializr reachability outside
  the restricted terminal.
- Codex proposed a small Spring Security demo setup, server-side ownership
  checks, separate totals by currency, and a distinction between settlement
  decisions and payments.
- The user approved a Java 21 modular monolith with H2 and REST, named the six
  market and currency pairs, and required the claim workflow to include an
  additional-information request and response. The user deferred Kafka and
  Angular for this milestone and authorised only the backend foundation.

## Milestone 1

- Codex initialised the repository locally, generated the backend with Spring
  Initializr, and added repository ignore rules and a README. The scaffold
  includes the Maven Wrapper and a Spring application context smoke test.
- Codex used scoped permissions for the Initializr and Maven Central downloads.
  Initializr generated the parent version `4.2.0.RELEASE`, which Maven could
  not resolve. Codex checked Maven Central and changed it to the published
  `4.2.0` coordinate. The generated H2 console dependency was removed because
  this foundation only needs the embedded database.
- The retry, `.\mvnw.cmd -B --no-transfer-progress clean verify`, completed at
  2:16:15 PM MYT on 1 December 2026. The generated `contextLoads` smoke test
  passed and Maven packaged an executable JAR. Java 21 emitted a warning about
  Mockito dynamically attaching its agent.
- The first verified commit's Git timestamp is the baseline for later elapsed
  wall-clock reporting. That span does not measure total assessment work time.

## Milestone 2

- The user accepted Milestone 1 and authorised the core claims backend through
  officer pickup. Codex implemented motor and property claims in H2 with request
  and response DTOs, a service and a JPA repository. The server derives the
  currency and claimant identity, validates amounts, and records who changed
  each status and when.
- Codex seeded two local HTTP Basic demo accounts and retained CSRF protection
  for writes. Claimant reads are scoped to the owner. The officer queue lists
  submitted claims, and pickup locks the claim row so assignment and the
  history update commit in the same transaction.
- The restricted shell failed to start the wrapper. The offline build ran with
  scoped access to the existing Maven cache. The first test run exposed a
  Jackson 3 enum configuration mismatch. Codex moved the option to the enum
  datatype configuration and verified that numeric enum values are rejected.
  A validation test also exposed Spring Boot's generic error handler taking
  precedence, so the claim-specific handler was ordered first.
- At 2:21:57 PM MYT on 1 December 2026,
  `.\mvnw.cmd -o -B --no-transfer-progress clean verify` passed 12 tests with
  zero failures, errors or skips. Tests covered all six market currencies,
  ownership, access rules, validation, CSRF and competing officer pickup.
  The Mockito dynamic-agent warning also appeared in this run.
- Codex launched the packaged JAR on a temporary loopback port. A claimant
  submitted a fictional Vietnam property claim (HTTP 201, VND), and an officer
  picked it up (HTTP 200, `UNDER_REVIEW`, two history entries). The test process
  was stopped after verification.

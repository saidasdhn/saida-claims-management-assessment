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

## Milestone 3

- The user accepted the core backend and authorised the information loop,
  decisions, reporting, backend tests, and frontend integration documentation.
  Codex reused the existing transactional claim lock for workflow writes.
  Information responses reference the active request ID so a delayed retry
  cannot answer a later request. Claim detail reads fetch history together
  with the claim.
- Codex added reasoned rejections and terminal settlement decisions. For this
  fictional MVP, a settlement must be positive, use the claim currency's
  precision, and stay within the claimed amount. The officer dashboard derives
  all its counts and sums from one query and groups open exposure by currency.
- Codex added an opt-in file-backed H2 demo profile. Tests explicitly select
  separate in-memory databases, so they do not clear the persistent demo
  database even if the demo profile is active.
- The first packaged-app smoke test reused the CSRF token and returned 403 on
  the second officer write. Spring Security trace output confirmed that Basic
  authentication rotated the token. Codex gave CSRF and authorisation errors
  distinct messages, documented the fresh-token request before each write, and
  added a regression test for a stale token followed by a successful refresh.
- At 2:30:43 PM MYT on 1 December 2026,
  `.\mvnw.cmd -o -B --no-transfer-progress clean verify` passed all 18 tests
  with zero failures, errors or skips. The 12 prior tests passed alongside new
  tests for the information loop, ownership and assignment rules, terminal
  transitions, amount and reason validation, currency grouping, and CSRF
  rotation. Verification used the existing Maven cache outside the sandbox
  and emitted the same Mockito agent warning as before.
- With fresh CSRF tokens, the packaged JAR accepted submission, pickup,
  an information request and response, a MYR 450.00 settlement decision, and
  a separate rejection. The dashboard returned two completed decisions and
  separate outstanding totals of MYR 200.00 and SGD 120.00. After restarting
  with the same temporary demo database, the settlement and all five history
  entries were still available. The demo process and test database were removed.

## Milestone 4

- The user accepted Milestone 3 and authorised a local Angular demo for both
  roles. Codex used the existing portable Node.js 24.13.0 and npm 11.6.2,
  pinned the local Angular CLI to 21.2.31, and committed the npm lockfile.
  The Angular dev server binds to loopback and proxies relative API requests.
- Codex split the interface into a workspace, a reusable claim list, a detail
  component, and a typed API service. The service keeps Basic authentication
  in memory and serializes requests so each write immediately follows its
  fresh CSRF token fetch. The backend security configuration was preserved.
- The first Chrome run stalled on a bad password because the Basic challenge
  prevented the sign-in form from receiving a usable error. Codex used
  Angular's Fetch backend to omit browser-managed credentials on read
  requests while still sending the explicit Basic header. CSRF fetches and
  writes retain the same-origin cookie. Chrome then displayed the HTTP 401
  error in the form. A later browser check initially read the old status
  before a write completed. Codex changed the harness to wait for the new
  status text.
- At 2:37:19 PM MYT on 1 December 2026, Maven offline `clean verify` passed
  all 18 backend tests with zero failures, errors, or skips. Mockito still
  emitted its dynamic agent warning.
- A clean `npm.cmd ci` installed the locked dependencies. The production
  build passed at 2:40:35 PM MYT with Angular CLI 21.2.31 and Angular core
  21.2.26.
- Codex ran automated headless Chrome against the Angular dev proxy and
  packaged Spring Boot API. The browser verified failed and successful
  sign-in, both claim types, all six market choices, the claimant's list and
  history, officer pickup, information request and response, settlement,
  rejection, and separate MYR and SGD exposure. The browser observed 10
  successful writes, each preceded by a fresh CSRF token fetch. A tokenless
  write returned 403, and a reload required sign-in with empty local and
  session storage. Playwright was installed temporarily outside the project
  for the run.

## User manual verification

- After accepting Milestone 4, the user personally completed the browser
  walkthrough with fictional Claim #1. The claimant submitted a Malaysia
  motor claim for MYR 1,200. The officer picked it up, moved it to
  `UNDER_REVIEW`, and requested more information. The claimant replied and
  the claim returned to `UNDER_REVIEW`.
- The officer recorded a MYR 950 settlement decision with a reason. The
  dashboard showed one completed settlement, zero assigned open claims and
  no outstanding open exposure. The claimant saw the amount, reason and full
  five-event history. The user reported that the walkthrough passed.

## Milestone 5

- Codex audited the local Git history and tracked files for submission
  readiness and clarified prerequisites, local startup and demo limitations
  in the README. The audit left application code unchanged.
- The frontend production build passed again at 2:51:36 PM MYT on
  1 December 2026. The first backend clean build hit a Windows file lock
  because the walkthrough process still held the packaged JAR. Codex stopped
  the local demo processes and reran offline Maven verification. It passed at
  2:52:39 PM MYT with 18 tests and zero failures, errors or skips.
- Codex restarted both applications using the README commands. Angular
  returned HTTP 200 and the proxy returned the existing Claim #1 settlement
  and all five history entries. Read-only dashboard verification matched the
  user's result. The file-backed demo database was retained.
- The local repository had no configured remote. History review found no
  confidential assessment document, generated output, database files or
  live secrets. The documented fictional demo accounts are intentionally
  tracked. The audit performed no push or deployment.

## Retrospective clarification — use of ChatGPT

The entries above primarily document implementation work with Codex. I also
used ChatGPT in separate conversations during preparation, development, and
post-development review.

- **Preparation.** I used ChatGPT to interpret the assessment brief, review
  prompts before giving them to Codex, and identify considerations that my
  initial planning might have missed.
- **Development.** I used ChatGPT as a sounding board to understand technical
  decisions and their trade-offs. The milestone entries above record the
  implementation and verification work carried out with Codex.
- **Post-development review.** After the application was complete, I asked
  ChatGPT for a separate review of Codex’s final evaluation.

This clarification was written retrospectively. It summarizes how I used
ChatGPT without reconstructing individual prompts or attributing specific
decisions or disagreements to those conversations.

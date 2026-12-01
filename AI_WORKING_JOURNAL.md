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

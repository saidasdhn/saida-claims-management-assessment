# Chubb Claims Management Assessment

Milestone 1 provides the Java 21 Spring Boot backend foundation with Spring MVC,
Data JPA, Spring Security, Bean Validation and embedded H2.

## Verify the backend

From the project root in PowerShell:

```powershell
Set-Location backend
.\mvnw.cmd -B clean verify
```

The first run needs HTTPS access to Maven Central for the wrapper distribution
and project dependencies. In the restricted terminal, use scoped network
permission for that command.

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

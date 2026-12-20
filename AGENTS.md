# Repository Guidelines

## Project Structure

This Gradle project contains eight independent Spring Boot applications and one plain Java module. Each application exposes `GET /status` using the shared `ServiceStatus` record in `common-library`. Gateway routing, persistence, and feed logic remain unimplemented.

- Keep service code in `<module>/src/main/java/com/aifeed/` and mirror its package structure under `src/test/java/`.
- Configure each application's name and port in `src/main/resources/application.properties`. See `README.md` for default ports.
- Register modules in `settings.gradle`. Keep shared build settings in the root `build.gradle` and service-specific dependencies in the module's `build.gradle`.

## Build, Test, and Run

Set `JAVA_HOME` to JDK 21. Run the Gradle wrapper from the repository root. In Windows PowerShell, replace `./gradlew` with `.\gradlew.bat`.

| Command | Purpose |
| --- | --- |
| `./gradlew clean build` | Remove previous outputs, compile, test, and package all modules. |
| `./gradlew test` | Run all test suites. |
| `./gradlew :user-service:test` | Run only the user service tests. |
| `./gradlew :user-service:bootRun` | Start the user service on port 8081 by default. |
| `./gradlew :feed-service:bootJar` | Create an executable JAR in `feed-service/build/libs/`. |

Run each application in a separate terminal. Set `SERVER_PORT` to override its port. Check the user service with `curl http://localhost:8081/status`. Expect `{"service":"user-service","status":"UP"}`.

## Coding Style and Naming

Use four spaces for Java indentation and place opening braces on the declaration line. Use PascalCase for classes and lowerCamelCase for methods and variables. Follow the mapping from `user-service` to `com.aifeed.userservice` and `UserServiceApplication`. No formatter or linter is configured.

## Testing Guidelines

Applications use JUnit Jupiter and Spring Boot Test. Name test classes `*Tests`, following `UserServiceApplicationTests`. The existing `contextLoads()` test checks startup. When changing an endpoint, add assertions for the HTTP status and response body. No coverage threshold is configured.

## Commits and Pull Requests

With no commit history yet, use short imperative subjects such as `user-service: Test the status response`. In pull requests, identify affected modules, explain behavior changes, link relevant issues, and list test commands and results. Include sample responses for API changes.

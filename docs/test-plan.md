# RUP Test Document — dom1no (Midterm)

## 1. Purpose

This document records the official midterm test scope, strategy, environment, commands, and verified results for the current repository state.

## 2. Test scope

- DUC-01: Play a domino match
- DUC-02: Send a friend request

Current implementation status in this branch:

- DUC-01 backend and client gameplay path are implemented and automated.
- DUC-02 backend and client social path are implemented and automated.

## 3. Test strategy

- Behavior tests: Gherkin feature scenarios executed through Cucumber JVM on JUnit 5 (`:server:test`).
- Unit/integration tests: JUnit 5 tests in `:client` and `:server`.
- Persistence/runtime integration: Spring Boot + Testcontainers PostgreSQL 16 for server tests.
- Data format checks: Protobuf serialization/deserialization contracts from `:shared`.

## 4. Test environment

- OS: macOS
- Java: JDK 17
- Build tool: Gradle wrapper (`./gradlew`)
- Database for tests: PostgreSQL 16 (Testcontainers)
- Container runtime: Docker Desktop (required by Testcontainers)
- Additional test DB: H2 is available in dependencies for lightweight tests where applicable

## 5. Execution commands

Run from repository root (`dom1no/`):

```sh
./gradlew clean check
```

Optional focused command for DUC-02 behavior tests:

```sh
./gradlew :server:test --tests "*FriendRequestFeatureTest"
```

## 6. Verified execution result

- Command executed: `./gradlew clean check`
- Final status: `BUILD SUCCESSFUL`
- Build duration: `1m 15s`
- Gradle summary: `29 actionable tasks: 29 executed`

## 7. Observed test metrics

### 7.1 Cucumber JVM feature tests

- DUC-01 (`DUC-01-play-domino-match.feature`): `17/17` passed
- Breakdown: `7` direct scenarios + `10` scenario-outline example rows (`TEST-Examples-1..4.xml`)
- DUC-02 (`DUC-02-send-friend-request.feature`): `12/12` passed
- Cucumber total: `29/29` passed

### 7.2 JUnit 5 unit/integration tests

- `:server`: `132/132` passed
- `:client`: `35/35` passed
- `:shared`: `4/4` passed
- JUnit total: `171/171` passed

### 7.3 Overall automated suite

- Total executed test cases: `200`
- Total passed: `200`
- Total failed: `0`

## 8. Evidence links

- DUC-01 feature specification: `docs/features/DUC-01-play-domino-match.feature`
- DUC-02 feature specification: `docs/features/DUC-02-send-friend-request.feature`
- Cucumber test wiring and execution notes: `server/src/cucumber/README.md`
- Cucumber step definitions: `server/src/cucumber/kotlin`
- Server unit/integration tests: `server/src/test/kotlin`
- Client desktop tests: `client/src/desktopTest/kotlin`
- Shared module tests: `shared/src/jvmTest/kotlin`

## 9. Notes and limitations

- Docker must be running before executing server tests; otherwise Testcontainers cannot initialize PostgreSQL.
- The `17` DUC-01 Cucumber count is split across one feature suite XML and four generated `Examples` XML suites produced by scenario outlines.

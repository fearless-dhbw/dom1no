# RUP Test Document — dom1no (Midterm)

## 1. Purpose

This document records the official midterm test scope, strategy, environment, commands, and verified results for the current repository state.

## 2. Test scope

- DUC-01: Play a domino match
- DUC-02: Send a friend request

Current implementation status in this branch:

- DUC-02 backend and client integration path are implemented and automated.
- DUC-01 behavior is documented in use-case, activity, and sequence artifacts, but no executable DUC-01 code/tests are present in this branch.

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
- Build duration: `20s`

## 7. Observed test metrics

### 7.1 Cucumber JVM feature tests

- DUC-02 (`feature_classpath_DUC-02-send-friend-request.feature`): `12/12` passed
- DUC-01: `0` executable feature tests in this branch
- Cucumber total: `12/12` passed

### 7.2 JUnit 5 unit/integration tests

- `:client` (`FriendsViewModelTest`, `JvmHttpSocialApiClientTest`): `5/5` passed
- `:server` (`FriendControllerIntegrationTest`): `10/10` passed
- `:shared`: no test cases discovered in this branch (`0`)
- JUnit total: `15/15` passed

### 7.3 Overall automated suite

- Total executed test cases: `27`
- Total passed: `27`
- Total failed: `0`

## 8. Evidence links

- Client HTML report: `client/build/reports/tests/test/index.html`
- Server HTML report: `server/build/reports/tests/test/index.html`
- DUC-02 Cucumber XML: `server/build/test-results/test/TEST-feature_classpath_DUC-02-send-friend-request.feature.xml`
- Server integration XML: `server/build/test-results/test/TEST-dom1no.server.social.FriendControllerIntegrationTest.xml`
- Client XML: `client/build/test-results/test/TEST-dom1no.client.social.FriendsViewModelTest.xml`
- Client XML: `client/build/test-results/test/TEST-dom1no.client.social.JvmHttpSocialApiClientTest.xml`

## 9. Notes and limitations

- Docker must be running before executing server tests; otherwise Testcontainers cannot initialize PostgreSQL.
- Midterm expectation examples that mention `29/29` (DUC-01 `17` + DUC-02 `12`) do not match this branch's implemented automated scope. The verified branch-specific evidence is `12/12` Cucumber and `27/27` total tests.

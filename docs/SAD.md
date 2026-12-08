# dom1no — Software Architecture Document (SAD)

**Authors:** Darío, Sahil, Mohammed

**Status:** Midterm architecture documentation (8 December 2026). Reflects the implemented DUC-01 gameplay backend, DUC-02 PostgreSQL friends backend, Compose Desktop client, and executable Cucumber JVM and JUnit 5 test suites.

**Course:** Software Engineering I, DHBW

---

## 1. Introduction

### 1.1 Purpose

This document describes the software architecture of **dom1no** using the Rational Unified Process (RUP) Software Architecture Document template. It translates the requirements in the [Software Requirements Specification](SRS.md) and [Domino Rules](game-rules.md) into architectural layers, UML diagrams, and a PostgreSQL database schema.

### 1.2 Scope

The architecture covers the five semester Use Cases defined in the SRS—playing a match, joining an online match, inviting players to a private match, sending friend requests, and chatting with friends—plus supporting authentication. Class-level design focuses on the two detailed Use Cases ([DUC-01: Play a Domino Match](use-cases/DUC-01-play-domino-match.md) and [DUC-02: Send a Friend Request](use-cases/DUC-02-send-friend-request.md)) while keeping transport and persistence ready for matchmaking, private rooms, and friend chat.

### 1.3 Definitions, Acronyms, and Abbreviations

| Term                     | Meaning                                                                                                      |
| ------------------------ | ------------------------------------------------------------------------------------------------------------ |
| **Authoritative Server** | Server holding the single accepted match state and validating every game action before broadcasting results. |
| **JPA**                  | Jakarta Persistence API, used through Spring Data JPA for relational mapping and repository generation.      |
| **KMP**                  | Kotlin Multiplatform, sharing Kotlin code across modules and client targets.                                 |
| **Protobuf**             | Protocol Buffers binary serialization format, used via `kotlinx.serialization-protobuf`.                     |

### 1.4 References

- [Software Requirements Specification (SRS)](SRS.md)
- [Domino Rules](game-rules.md)
- [DUC-01 — Play a Domino Match](use-cases/DUC-01-play-domino-match.md) and [Gherkin scenarios](features/DUC-01-play-domino-match.feature)
- [DUC-02 — Send a Friend Request](use-cases/DUC-02-send-friend-request.md) and [Gherkin scenarios](features/DUC-02-send-friend-request.feature)
- [UML Diagrams Index](diagrams/README.md)

### 1.5 Overview

Section 2 explains how MVC applies to dom1no's client and server architecture. Section 3 records the chosen frameworks, Gradle module structure, CRUD capabilities, and constraints. Section 4 links the Overall Use Case Diagram and realizations. Section 5 provides the high-level component architecture and class diagram with marked regions. Section 7 presents the deployment topology, and Section 9 defines the PostgreSQL EER database model. Sections 6, 8, 10, and 11 are N/A for the current milestone.

---

## 2. Architectural Representation

### 2.1 MVC and Separation of Concerns

**Model–View–Controller (MVC)** separates presentation (**View**), interaction coordination (**Controller**), and domain state/rules (**Model**) so each layer can change and be tested independently.

### 2.2 Application to dom1no

dom1no is a multiplayer game with an **authoritative server**: the server owns match state and rule validation so no client can forge a move or inspect hidden hands (`SRS FR-ONL-06`, `FR-GAME-04`). Accordingly, dom1no applies MVC across two complementary, framework-native patterns—**MVVM** on the Compose Multiplatform client (`:client`) and **Controller–Service–Repository** on the Spring Boot server (`:server`):

| Classic MVC Concern | Client (`:client`, Compose Multiplatform — MVVM)                                                                                                      | Server (`:server`, Spring Boot — Controller–Service–Repository)                                                                                                       |
| ------------------- | ----------------------------------------------------------------------------------------------------------------------------------------------------- | --------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| **View**            | Declarative Compose desktop screens (`Dom1noApp`, `MatchScreen`, `FriendsScreen`) plus custom Canvas board rendering (`DominoTileCanvas`, `DominoBoardLayout`) and desktop SFX (`DesktopGameAudio`) | N/A (headless server returning Protobuf payloads)                                                                                                                     |
| **Controller**      | ViewModels (`AppViewModel`, `MatchViewModel`, `FriendsViewModel`) holding `StateFlow` UI state and exposing confirmed, rejected, or unconfirmed feedback | REST and WebSocket entry points (`AuthController`, `MatchController`, `MatchWebSocketHandler`, `FriendController`) handling transport and authenticated identity (`PlayerPrincipal`) |
| **Model**           | Client transport (`MatchSocketClient`, `MatchApiClient`, `HttpSocialApiClient`) serializing `:shared` Protobuf payloads over WebSockets and HTTP       | Services (`AuthService`, `MatchGateway`, `MatchService`, `FriendService`), pure-Kotlin rules engine (`Match`, `Board`, `Seat`, `Tile`), JPA entities, and Spring Data Repositories |

---

## 3. Architectural Goals and Constraints

### 3.1 Chosen Frameworks and Technologies

| Layer / Concern   | Technology                                           | Architectural Role                                                                                                                                                       |
| ----------------- | ---------------------------------------------------- | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------ |
| **Client**        | Kotlin Multiplatform + Compose Multiplatform (MVVM)  | Shared Kotlin client UI and state management; the Desktop JVM target is implemented for the Midterm, with other KMP targets open for later work.                           |
| **Server**        | Kotlin + Spring Boot (Controller–Service–Repository) | Dependency injection, HTTP endpoints, WebSocket handling, bearer-token authentication, and transactions.                                                                   |
| **Persistence**   | Spring Data JPA (Hibernate) + PostgreSQL 16 + Flyway | Versioned SQL migrations (`V1`, `V2`) and relational storage for accounts, friend requests, friendships, and finished match outcomes (with chat and rooms planned for Semester 2). |
| **Communication** | HTTP + WebSockets + `kotlinx.serialization-protobuf` | Shared Kotlin `@Serializable` wire models in `:shared` serialized as binary Protocol Buffers; HTTP for request/response resources, WebSockets for real-time match turns. |
| **Build System**  | Gradle with Kotlin DSL                               | Three-module project layout: `:shared` (Protobuf wire models), `:server` (Spring Boot), and `:client` (Compose Multiplatform).                                           |
| **Deployment**    | Docker Compose                                       | Reproducible local and hosted container setup running the Spring Boot server and PostgreSQL together.                                                                    |
| **Testing**       | Cucumber JVM + JUnit 5 + Testcontainers              | Executable Gherkin feature tests (29 scenarios across DUC-01 and DUC-02) alongside `:shared`, `:server`, and `:client` unit and integration tests.                        |

### 3.2 Framework CRUD Capabilities and Authoritative Gameplay Boundary

Spring Boot with **Spring Data JPA** provides convention-over-configuration **CRUD (Create, Read, Update, Delete)** support:

- **Repository generation:** Extending `JpaRepository<Entity, UUID>` (`PlayerRepository`, `FriendRequestRepository`, `FriendshipRepository`, `MatchOutcomeRepository`) generates standard CRUD operations (`save()`, `findById()`, `findAll()`, `deleteById()`) alongside derived and JPQL queries for username search and pair lookups.
- **REST resource mapping:** Spring `@RestController` endpoints expose HTTP verbs backed by these services and repositories:
  - **Implemented (Midterm):** `POST /api/auth/register`, `POST /api/auth/login`, and `POST /api/auth/logout` for bearer sessions; `GET /api/players?q=...`, `POST /api/friend-requests`, `GET /api/friend-requests`, and `GET /api/friends` (`DUC-02`); `POST /api/matches` to create a prearranged match before players join over WebSocket (`DUC-01`).
  - **Planned (Semester 2):** `PUT /api/friend-requests/{id}/accept`, `PUT /api/friend-requests/{id}/decline`, `DELETE /api/friends/{friendId}`, matchmaking queues, private rooms, and friend chat endpoints.
- **Authoritative gameplay boundary:** Live domino turns (`DUC-01`) use typed WebSocket commands (`PlaceTile`, `DrawTile`, `PassTurn`) over `/ws/matches`. `MatchService` synchronizes access per match (`FR-ONL-09`), validates identity, turn order, and domino rules against authoritative in-memory state, and sends each connected participant a private `MatchState` projection containing only their own hand (`FR-GAME-04`, `FR-ONL-07`). Finished results are persisted via `MatchOutcomeRepository`.

### 3.3 Key Constraints

- **Authoritative validation:** Clients show actions as unconfirmed until the server confirms acceptance or explains rejection (`FR-ONL-10`).
- **Hidden information:** Opponents' unplayed tiles and boneyard order remain strictly on the server (`FR-GAME-04`).
- **UI-independent rules:** Core domino rules (`Match`, `Board`, `Seat`, `Tile`) have no Spring, JPA, or Compose dependencies, enabling deterministic JUnit 5 and Cucumber JVM tests (`NFR-TEST-01`, `NFR-TEST-02`).
- **Executable acceptance tests:** Cucumber JVM and JUnit 5 execute all 17 `DUC-01` scenarios (`DUC01FeatureTest`) against the real match engine and client transport, and all 12 `DUC-02` scenarios (`FriendRequestFeatureTest`) against the Spring Boot server and Testcontainers PostgreSQL 16.

---

## 4. Use-Case View

The semester scope comprises five Use Cases, with authentication as supporting access. Full functional requirements are maintained in the [SRS](SRS.md).

![Overall Use Case Diagram](diagrams/overall-use-cases.svg)

[Editable PlantUML](diagrams/overall-use-cases.puml)

### 4.1 Use-Case Realizations

The two detailed Use Cases exercise both communication paths of the architecture:

- **[DUC-01 — Play a Domino Match](use-cases/DUC-01-play-domino-match.md)** ([Activity](diagrams/gameplay-activity.svg) · [Sequence](diagrams/gameplay-sequence.svg) · [Scenarios](features/DUC-01-play-domino-match.feature)): Exercises the **WebSocket + Protobuf** path (`MatchScreen` → `MatchViewModel` → `MatchSocketClient` → `MatchWebSocketHandler` / `MatchController` → `MatchGateway` → `MatchService` → `Match`/`Board`/`Seat`/`Tile`), broadcasting per-player projections and persisting finished results via `MatchOutcomeRepository`.
- **[DUC-02 — Send a Friend Request](use-cases/DUC-02-send-friend-request.md)** ([Activity](diagrams/friends-activity.svg) · [Sequence](diagrams/friends-sequence.svg) · [Scenarios](features/DUC-02-send-friend-request.feature)): Exercises the **HTTP + Spring Data JPA CRUD** path (`FriendsScreen` → `FriendsViewModel` → `HttpSocialApiClient` → `FriendController` → `FriendService` → `PlayerRepository`, `FriendRequestRepository`, `FriendshipRepository`).

---

## 5. Logical View

### 5.1 Overview

The high-level component diagram shows the client MVVM layers (`:client`), shared Protobuf wire contracts (`:shared`), server Controller–Service–Repository layers (`:server`), and PostgreSQL persistence.

![High-level architecture](diagrams/architecture-overview.svg)

[Editable PlantUML](diagrams/architecture-overview.puml)

### 5.2 Architecturally Significant Design Packages

The class diagram groups dom1no's core classes into client MVVM regions and server Controller–Service–Repository regions.

![Architectural class diagram](diagrams/architecture-class-diagram.svg)

[Editable PlantUML](diagrams/architecture-class-diagram.puml)

#### Package Responsibilities

| Architectural Region                                          | Key Implemented Classes                                                                                                                       | Responsibilities                                                                                                                                                                                                                                                                                                                                                                                |
| ------------------------------------------------------------- | --------------------------------------------------------------------------------------------------------------------------------------------- | ----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| **Client — View (`:client`)**                                 | `Dom1noApp`, `MatchScreen`, `FriendsScreen`, `DominoTileCanvas`, `DominoBoardLayout`, `DesktopGameAudio`                                     | Custom Compose Desktop tabletop UI displaying the snaking Canvas domino board, own hand, active seat, search results, pending states, textual rejection feedback (`NFR-ACC-01`), and procedural sound effects.                                                                                                                                                                                 |
| **Client — ViewModel (`:client`)**                            | `AppViewModel`, `MatchViewModel`, `FriendsViewModel`                                                                                         | Hold `StateFlow` UI state for auth, gameplay, and social screens; track pending/unconfirmed actions (`FR-ONL-10`); and translate UI intents into transport calls.                                                                                                                                                                                                                               |
| **Client — Model / Transport (`:client` + `:shared`)**        | `MatchSocketClient`, `MatchApiClient`, `HttpSocialApiClient`, `AuthApiClient`                                                                 | Manage Ktor WebSocket and HTTP connections with bearer tokens and serialize `:shared` models with `kotlinx.serialization-protobuf`.                                                                                                                                                                                                                                                            |
| **Server — Controller (`:server`)**                           | `AuthController`, `MatchController`, `MatchWebSocketHandler`, `FriendController`                                                              | Authenticate requests (`PlayerPrincipal`), bind Protobuf payloads, delegate to services, and return HTTP responses or per-player WebSocket frames.                                                                                                                                                                                                                                             |
| **Server — Service & Authoritative Domain Model (`:server`)** | `AuthService`, `MatchGateway`, `MatchService`, `FriendService`, `Match`, `Board`, `Seat`, `Tile`, `MatchOutcomeEntity`, `Player`, `FriendRequest`, `Friendship` | Enforce domino rules, turn order, per-match locking, private-hand projections (`MatchProjection`), and friendship invariants. `Match`, `Board`, `Seat`, and `Tile` stay pure Kotlin with no JPA or Spring dependencies; `MatchGateway` persists finished outcomes through `MatchOutcomeEntity`. `Board.place(tile, end)` rotates a legal tile automatically so the matching pip touches the chosen end ([Domino Rules](game-rules.md)). |
| **Server — Repository (`:server`)**                           | `MatchOutcomeRepository`, `PlayerRepository`, `FriendRequestRepository`, `FriendshipRepository`                                               | Extend Spring Data's `JpaRepository<T, ID>` to provide CRUD persistence and domain queries against PostgreSQL.                                                                                                                                                                                                                                                                                  |

---

## 6. Process View

**N/A.** Automated deployment processes are deferred to Semester 2 per the Week 8 course guidelines.

---

## 7. Deployment View

Compose Multiplatform clients connect to a Docker Compose host running the Spring Boot server and PostgreSQL.

![UML deployment diagram](diagrams/deployment-diagram.svg)

[Editable PlantUML](diagrams/deployment-diagram.puml)

- **Player Device (`1..*`):** Runs the Compose Desktop JVM client (`dom1no-client`, launched via `./gradlew :client:run` or `./gradlew :client:run --args="2"` for local multi-window play).
- **Server Host (`1`):** Runs Docker Compose (`docker compose up --build`) with two containers on an internal bridge network:
  - **`app-server`:** Runs `dom1no-server.jar` (Kotlin + Spring Boot) and applies Flyway migrations (`V1`, `V2`) on startup. Local development uses plain HTTP/WS; public deployments enforce HTTPS and WSS via TLS termination (`NFR-SEC-05`).
  - **`postgres-db`:** Runs PostgreSQL 16 with a persistent volume (`dom1no_db`), accessible only to `app-server` over JDBC/TCP.

No public server is deployed yet; local Docker Compose hosts the live Midterm demonstration.

---

## 8. Implementation View

**N/A.** Deferred per the Week 8 course guidelines.

---

## 9. Data View

### 9.1 Enhanced Entity-Relationship (EER) Database Model

![EER database model](diagrams/eer-data-model.svg)

[Editable PlantUML](diagrams/eer-data-model.puml)

### 9.2 Class-to-Table Mapping and Persistence Boundary

| Table                | Primary Key               | Key Constraints & Requirement Basis                                                                                                                                                                                                                                                                        |
| -------------------- | ------------------------- | ---------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| `players`            | `player_id` (UUID)        | `username` `UNIQUE NOT NULL` (`FR-AUTH-03`); `password_hash` stores a salted password hash (`NFR-SEC-01`).                                                                                                                                                                                                 |
| `friend_requests`    | `request_id` (UUID)       | `CHECK (sender_id <> recipient_id)`; partial unique index on `(LEAST(sender_id, recipient_id), GREATEST(sender_id, recipient_id)) WHERE status = 'PENDING'` enforcing one pending request per pair (`FR-FRD-03`).                                                                                          |
| `friendships`        | `friendship_id` (UUID)    | `CHECK (player_low_id < player_high_id)` and `UNIQUE (player_low_id, player_high_id)` so each friendship is stored once (`FR-FRD-06`–`09`).                                                                                                                                                                |
| `conversations`      | `conversation_id` (UUID)  | `CHECK (player_low_id < player_high_id)` and `UNIQUE (player_low_id, player_high_id)` (`FR-CHAT-01`). Linked to `players` rather than `friendships` so unfriending does not force a cascade delete while chat retention remains open.                                                                      |
| `chat_messages`      | `message_id` (UUID)       | Foreign keys to `conversations` and `players` (`sender_id`) storing message text and timestamp (`FR-CHAT-02`–`05`).                                                                                                                                                                                        |
| `matches`            | `match_id` (UUID)         | Stores `configuration`, `visibility` (`PUBLIC`/`PRIVATE`), optional unique `invite_code`, optional `host_player_id`, `status` (`WAITING`/`ACTIVE`/`FINISHED`), and `end_reason` (`EMPTY_HAND`/`BLOCKED`) (`FR-ONL-01`, `FR-INV-01`–`04`, `FR-GAME-16`).                                                    |
| `match_participants` | `(match_id, seat_number)` | `CHECK (seat_number BETWEEN 1 AND 4)`, `UNIQUE (match_id, player_id)`; stores `team_number` (`1` or `2` for 4-player play), `remaining_pips` for blocked games, and per-participant `outcome` (`WIN`, `LOSS`, `DRAW`) so 2-player, 3-player ties, and 4-player team results are all represented uniformly. |

**Migration status and access boundaries:** Flyway migrations currently manage `players`, `friend_requests`, and `friendships` (`V1__create_players_and_friends.sql`) plus `matches` and `match_participants` for finished outcomes (`V2__match_outcomes.sql`). The `conversations`, `chat_messages`, and room-invitation columns shown in the EER model remain planned for Semester 2 (`UC-03`–`UC-05`). Live match state (dealt hands, boneyard order, placed tile chain, active seat, and consecutive pass count) stays in authoritative server memory inside `MatchService`. Service-layer checks enforce data visibility independently of database foreign keys: `password_hash` is never sent to clients, each player receives only their own hand (`FR-GAME-04`), and conversations are readable only by their two participants (`FR-CHAT-06`). Product decisions such as persistent match recovery, invitation expiration, and chat retention remain open in [SRS §7](SRS.md#7-open-decisions).

---

## 10. Size and Performance

**N/A.** Proposed, unmeasured timing targets (`NFR-PER-01`, `NFR-PER-02`) are recorded in [SRS §5](SRS.md#5-quality-requirements); formal sizing and benchmarks are scheduled for Semester 2 (`DOM-79`).

---

## 11. Quality

**N/A.** Quality requirements (`NFR-SEC-01`, `NFR-SEC-02`, `NFR-SEC-05`, `NFR-ACC-01`, `NFR-TEST-01`, `NFR-TEST-02`) are maintained in [SRS §5](SRS.md#5-quality-requirements) and supported directly by password hashing, server-side authorization checks, TLS termination on public hosts, textual UI feedback, and the UI-independent Kotlin rules engine.

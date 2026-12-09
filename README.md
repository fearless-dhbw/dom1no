# dom1no

An online domino game for two or three individual players, or four players in partnerships. Players choose a configuration and wait for that match; the system never silently switches variants.

This repository contains the Software Engineering I specification and design work, an authoritative gameplay backend (DUC-01), a PostgreSQL friends backend (DUC-02), and a Compose desktop client covering both use cases. Both detailed use cases have executable Cucumber/JUnit tests.

## Understand the project

1. [SRS: purpose, five semester goals and requirements](docs/SRS.md)
2. [Domino rules: setup, drawing/passing and how a match ends](docs/game-rules.md)
3. Detailed use cases: [Play a match](docs/use-cases/DUC-01-play-domino-match.md) and [Send a friend request](docs/use-cases/DUC-02-send-friend-request.md), with activities, wireframes and scenarios
4. [Gherkin scenarios and IDE evidence](docs/features/README.md)
5. [Software Architecture Document (SAD): stack, MVC/MVVM, UML and EER data model](docs/SAD.md)
6. [RUP Test Document: strategy, environment and verified results](docs/test-plan.md)

Only two of the five semester goals are detailed now. The [SRS open decisions](docs/SRS.md#7-open-decisions) distinguish remaining proposals from agreed behavior.

## Run Cucumber scenarios

DUC-01 runs all 17 gameplay examples, including communication failures, with JDK 17+:

```sh
./gradlew :server:test --tests 'dom1no.server.acceptance.DUC01FeatureTest'
```

The [DUC-01 acceptance guide](server/src/cucumber/README.md) explains the real engine/client coverage and reports.

DUC-02 additionally requires Docker:

```sh
./gradlew :server:test --tests "*FriendRequestFeatureTest"
```

This executes the DUC-02 Gherkin scenarios through Cucumber JVM + JUnit 5 against the actual Spring Boot implementation.

## Run the server

Requires Docker. Copy `.env.example` to `.env`, choose a `POSTGRES_PASSWORD`, then:

```sh
docker compose up --build
```

This starts PostgreSQL 16 and the Spring Boot server on port 8080. The DUC-02 endpoints (`GET /api/players?q=`, `POST /api/friend-requests`, `GET /api/friend-requests`, `GET /api/friends`) accept Bearer session tokens (used by the desktop client via `/api/auth/register` and `/api/auth/login`) as well as HTTP Basic authentication, using `application/x-protobuf` bodies defined in `:shared`. With `SPRING_PROFILES_ACTIVE=dev`, demo accounts `PLAYER1` and `PLAYER2` are created for local testing. Run the full integration suite (JDK 17 and Docker required) with `./gradlew check`.

## Play locally

Use JDK 17+ and Docker Desktop. From this repository:

1. Copy `.env.example` to `.env` (`cp .env.example .env`) and replace `POSTGRES_PASSWORD=change-me` with your own local database password. Keep `POSTGRES_USER=dom1no`.
2. Start the server and database in a terminal:

   ```sh
   docker compose up --build
   ```

3. In a second terminal, start two independent player windows:

   ```sh
   ./gradlew :client:run --args="2"
   ```

   Use `"3"` for three-player individual draw or `"4"` for partnership block. Omitting the argument opens one window. For a server on another host, prefix the command with `DOM1NO_SERVER_URL=http://HOST:8080` (use HTTPS outside local development).
4. Register a different account in each window (username 3–32 characters; password at least 6), or sign in to existing accounts. Use the **Friends** tab to search players by username, send friend requests, and view incoming/outgoing pending requests.
5. In the window that will host, choose the configuration, find each other player by username under **Add player by username…** and add them to the open seats, then select **Start Match**. That window connects automatically and the table header offers **Copy Table Code**. Paste the code into each other window's **JOIN TABLE → Table Code** field and select **Join Table**. In partnership play, seats 1 & 3 oppose seats 2 & 4.
6. Follow the **ACTIVE** seat indicator. On your turn, select a tile, choose its left/right board end and place it. Use **Draw** or **Pass** when appropriate; the server decides whether the action is legal. The board, hands, counts and result update from server messages.

Controls are disabled until a server snapshot arrives, while awaiting confirmation, outside your turn and after the game ends. A send does not move tiles locally. **Rejected** means the server rejected the specific command; **not sent** means no send was attempted; **unconfirmed** means acceptance is unknown and the displayed snapshot may be stale. Reconnect requests fresh state without automatically retrying the move or claiming it succeeded. After a finished match, use **Leave finished match** to create another. Closing any player window exits the local multi-window session.

Build the client and server with `./gradlew :client:desktopJar :server:bootJar`. Native app packaging (`:client:createDistributable`) is optional; the Gradle launch above does not require it.

## Use the gameplay backend

With the server running, register or sign in through `/api/auth/register` or `/api/auth/login` using the shared `AuthCredentials` Protobuf message. The response is an `AuthSession` with a bearer token and player UUID.

1. `POST /api/matches` with `Authorization: Bearer <token>` and an `application/x-protobuf` `CreateMatchRequest`. Supply the chosen configuration and a seat-ordered list of two, three or four registered player UUIDs, including the caller. The response is `CreatedMatch(matchId)`. This is an explicitly prearranged match; it does not queue players or send invitations.
2. Each participant connects to `/ws/matches?matchId=<id>` with their own bearer token in the `Authorization` header. The existing handshake also accepts `token` as a query parameter; prefer the header to keep tokens out of URLs.
3. Decode binary frames as the shared sealed `MatchServerMessage` type. The initial `MatchState` contains only the recipient's hand. Encode actions as the sealed `MatchCommand` type, including the match ID, last confirmed version and a unique `commandId`. Accepted actions send a fresh private projection carrying `acceptedCommandId` to every connected participant; rejections echo `commandId` only to the sender. A newer state alone is not proof that a particular command succeeded.

Finished results are stored through JPA in `matches` and `match_participants` (Flyway V2). Live hands and board state remain in memory, as defined in the SAD. A database or connection failure after submission leaves acceptance unconfirmed; automatic retry and restart recovery are not implemented. An outcome write failure closes the sender's socket without claiming rejection; a later snapshot retries persistence.

Run the Docker-free gameplay transport and engine regression tests with:

```sh
./gradlew :shared:check :client:check :server:test \
  --tests 'dom1no.server.domain.*' --tests 'dom1no.server.service.*' \
  --tests 'dom1no.server.auth.*' --tests 'dom1no.server.gameplay.MatchTransportIntegrationTest'
```

`MatchTransportIntegrationTest` uses real HTTP/WebSocket connections and H2 in PostgreSQL mode, applying the production V2 migration. With Docker available, `./gradlew :server:test --tests 'dom1no.server.gameplay.MatchPostgresIntegrationTest'` runs the same tests against PostgreSQL and the complete Flyway migration chain.

## Edit diagrams

UML sources and their committed SVG renders are in [docs/diagrams](docs/diagrams/README.md). Update the `.puml` source and render the SVG together; readers do not need PlantUML installed. The [gameplay](docs/mockups/gameplay.svg) and [friends](docs/mockups/friends.svg) wireframes are themselves editable SVG sources: open them in a browser and edit them as XML or in an SVG editor. Their labeled panels are examples, not a complete match transcript.

## Working principles

Adopted on 9 November 2026.

1. **Finish a small playable core before adding extras.** Make one complete game work before adding computer opponents, profile customization or statistics.
2. **Specify behavior once and keep examples consistent.** The rules explain behavior; diagrams, wireframes and scenarios illustrate it. Update affected examples when a rule changes.
3. **Make claims only as strong as the evidence.** A rendered diagram is not a working game, and an in-memory demonstration is not an application test. Report concrete changes and observed results.

Each new blog update should briefly explain what supported or challenged these principles, linking the relevant work rather than repeating their definitions.

## Reporting and evidence

- [Project management](docs/project-management.md) — current sprint, time reports and verified IDE/Git integration
- [Team blog](https://dom1no.nulkode.dev) — published progress and peer comments
- [Week 6: Making Our Project Work Visible](https://dom1no.nulkode.dev/2026/11/11/week-6-making-our-project-work-visible/) — sprint planning, time reports and verified IDE/Git integration
- [Week 7: Retrospective](https://dom1no.nulkode.dev/2026/11/18/week-7-retrospective/) — team retrospective and next steps
- [Week 8: Choosing Our Stack and Designing dom1no’s Architecture](https://dom1no.nulkode.dev/2026/11/25/week-8-choosing-our-stack-and-designing-dom1nos-architecture/) — stack decision, MVC/MVVM architecture, CRUD, UML and EER diagrams
- [Week 9: First Working Version and Real Cucumber Tests](https://dom1no.nulkode.dev/2026/12/03/week-9-first-working-version-and-real-cucumber-tests/) — integrated DUC-01 and DUC-02 app demo, real Cucumber JVM screencast (29/29) and integration fixes

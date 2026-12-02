# dom1no

An online domino game for two or three individual players, or four players in partnerships. Players choose a configuration and wait for that match; the system never silently switches variants.

This repository contains the Software Engineering I specification and design work, an authoritative gameplay backend for all three configurations, and the DUC-02 backend with executable Cucumber/JUnit tests. The gameplay client and remaining DUC-01 acceptance coverage are still in progress.

## Understand the project

1. [SRS: purpose, five semester goals and requirements](docs/SRS.md)
2. [Domino rules: setup, drawing/passing and how a match ends](docs/game-rules.md)
3. Detailed use cases: [Play a match](docs/use-cases/DUC-01-play-domino-match.md) and [Send a friend request](docs/use-cases/DUC-02-send-friend-request.md), with activities, wireframes and scenarios
4. [Gherkin scenarios and IDE evidence](docs/features/README.md)
5. [Software Architecture Document (SAD): stack, MVC/MVVM, UML and EER data model](docs/SAD.md)

Only two of the five semester goals are detailed now. The [SRS open decisions](docs/SRS.md#7-open-decisions) distinguish remaining proposals from agreed behavior.

## Run DUC-02 Cucumber scenarios

Use JDK 17+ and Docker:

```sh
./gradlew :server:test --tests "*FriendRequestFeatureTest"
```

This executes the DUC-02 Gherkin scenarios through Cucumber JVM + JUnit 5 against the actual Spring Boot implementation.

## Run the server (DUC-02 backend)

Requires Docker. Copy `.env.example` to `.env`, choose a `POSTGRES_PASSWORD`, then:

```sh
docker compose up --build
```

This starts PostgreSQL 16 and the Spring Boot server on port 8080. The DUC-02 endpoints (`GET /api/players?q=`, `POST /api/friend-requests`, `GET /api/friend-requests`, `GET /api/friends`) use HTTP Basic authentication and `application/x-protobuf` bodies defined in `:shared`. With `SPRING_PROFILES_ACTIVE=dev`, demo accounts `PLAYER1` and `PLAYER2` are created for local testing. Run the integration tests (JDK 17 and Docker required) with `./gradlew build`.

## Use the gameplay backend

With the server running, register or sign in through `/api/auth/register` or `/api/auth/login` using the shared `AuthCredentials` Protobuf message. The response is an `AuthSession` with a bearer token and player UUID.

1. `POST /api/matches` with `Authorization: Bearer <token>` and an `application/x-protobuf` `CreateMatchRequest`. Supply the chosen configuration and a seat-ordered list of two, three or four registered player UUIDs, including the caller. The response is `CreatedMatch(matchId)`. This is an explicitly prearranged match; it does not queue players or send invitations.
2. Each participant connects to `/ws/matches?matchId=<id>` with their own bearer token in the `Authorization` header. The existing handshake also accepts `token` as a query parameter; prefer the header to keep tokens out of URLs.
3. Decode binary frames as the shared sealed `MatchServerMessage` type. The initial `MatchState` contains only the recipient's hand. Encode actions as the sealed `MatchCommand` type, including the match ID and last confirmed version. Accepted actions send a fresh private projection to every connected participant; rejections go only to the sender.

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

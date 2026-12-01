# Gherkin feature narratives

These narratives accompany the two detailed user goals. DUC-02 now has executable Cucumber JVM + JUnit 5 step definitions in `:server`; DUC-01 remains descriptive for now.

| Feature                                                   | Detailed use case                                    | Paths described                                                                                                                                                    |
| --------------------------------------------------------- | ---------------------------------------------------- | ------------------------------------------------------------------------------------------------------------------------------------------------------------------ |
| [Play a Domino Match](DUC-01-play-domino-match.feature)   | [DUC-01](../use-cases/DUC-01-play-domino-match.md)   | Deal/open, legal/rejected placement, turns, draw/pass, blocked results and ties, empty-hand victory, communication uncertainty                                     |
| [Send Friend Request](DUC-02-send-friend-request.feature) | [DUC-02](../use-cases/DUC-02-send-friend-request.md) | Username/substring search, sender exclusion, send, no results, existing friend, outgoing duplicate, incoming request, self-request, cancellation, unconfirmed save |

Playing starts with a full, configured match: dealing and opening are part of this goal, but joining a queue or room is not. Configurations and outcomes follow the [game rules](../game-rules.md). Accepting/declining a request is supporting friendship behavior, not part of sending one. The use-case pages embed the corresponding activity diagrams and explain remaining recovery and privacy questions.

## Run executable DUC-02 scenarios

```sh
./gradlew :server:test --tests "*FriendRequestFeatureTest"
```

Use JDK 17+ and Docker (Testcontainers starts PostgreSQL for test execution). The DUC-02 feature runs against the real Spring Boot + JPA implementation.

DUC-01 remains descriptive at this stage; executable step definitions for DUC-01 are later work.

## IDE evidence

- [Gameplay Gherkin highlighting](../evidence/week6-gherkin-gameplay-highlighting.png)
- [Friends Gherkin highlighting](../evidence/week6-gherkin-friends-highlighting.png)
- [Step-definition autocomplete](../evidence/week6-cucumber-step-autocomplete.png)

The captures demonstrate highlighting and completion on an earlier revision of the feature text, not application behavior.

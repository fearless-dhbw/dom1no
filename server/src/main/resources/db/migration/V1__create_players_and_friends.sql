-- DUC-02 tables from the EER model (docs/diagrams/eer-data-model.puml).

CREATE TABLE players (
    player_id     UUID         PRIMARY KEY,
    username      VARCHAR(32)  NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    created_at    TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT uq_players_username UNIQUE (username)
);

CREATE TABLE friend_requests (
    request_id   UUID        PRIMARY KEY,
    sender_id    UUID        NOT NULL REFERENCES players (player_id),
    recipient_id UUID        NOT NULL REFERENCES players (player_id),
    status       VARCHAR(16) NOT NULL,
    created_at   TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT ck_friend_requests_not_self CHECK (sender_id <> recipient_id),
    CONSTRAINT ck_friend_requests_status CHECK (status IN ('PENDING', 'ACCEPTED', 'DECLINED'))
);

-- One pending request per unordered account pair (SRS FR-FRD-03).
CREATE UNIQUE INDEX ux_friend_requests_pending_pair
    ON friend_requests (LEAST(sender_id, recipient_id), GREATEST(sender_id, recipient_id))
    WHERE status = 'PENDING';

CREATE INDEX ix_friend_requests_recipient_pending
    ON friend_requests (recipient_id)
    WHERE status = 'PENDING';

CREATE TABLE friendships (
    friendship_id  UUID        PRIMARY KEY,
    player_low_id  UUID        NOT NULL REFERENCES players (player_id),
    player_high_id UUID        NOT NULL REFERENCES players (player_id),
    created_at     TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT ck_friendships_ordered CHECK (player_low_id < player_high_id),
    CONSTRAINT uq_friendships_pair UNIQUE (player_low_id, player_high_id)
);

CREATE INDEX ix_friendships_high ON friendships (player_high_id);

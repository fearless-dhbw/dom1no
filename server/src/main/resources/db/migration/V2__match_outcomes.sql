-- Live games remain in memory. Persist only finished matches and their public results.
CREATE TABLE matches (
    match_id UUID PRIMARY KEY,
    configuration VARCHAR(32) NOT NULL CHECK (configuration IN
        ('TWO_PLAYER_INDIVIDUAL', 'THREE_PLAYER_INDIVIDUAL', 'FOUR_PLAYER_PARTNERSHIP')),
    status VARCHAR(16) NOT NULL CHECK (status = 'FINISHED'),
    end_reason VARCHAR(16) NOT NULL CHECK (end_reason IN ('EMPTY_HAND', 'BLOCKED'))
);

CREATE TABLE match_participants (
    match_id UUID NOT NULL REFERENCES matches(match_id),
    seat_number INTEGER NOT NULL CHECK (seat_number BETWEEN 1 AND 4),
    player_id UUID NOT NULL REFERENCES players(player_id),
    team_number INTEGER CHECK (team_number IN (1, 2)),
    remaining_pips INTEGER CHECK (remaining_pips >= 0),
    outcome VARCHAR(8) NOT NULL CHECK (outcome IN ('WIN', 'LOSS', 'DRAW')),
    PRIMARY KEY (match_id, seat_number),
    UNIQUE (match_id, player_id)
);

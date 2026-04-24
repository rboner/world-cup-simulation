-- World Cup 2026 Simulator — schema v1
-- Physical table names use plurals where SQL reserved words would collide
-- (MATCH, GROUP are reserved in H2 / SQL-standard).

CREATE TABLE tournament (
    id                 BIGINT       NOT NULL PRIMARY KEY,
    name               VARCHAR(255) NOT NULL,
    stage              VARCHAR(32)  NOT NULL,
    champion_team_id   BIGINT,
    tournament_version INT          NOT NULL DEFAULT 1
);

CREATE TABLE groups (
    id            BIGINT      NOT NULL AUTO_INCREMENT PRIMARY KEY,
    name          VARCHAR(8)  NOT NULL,
    tournament_id BIGINT      NOT NULL,
    CONSTRAINT uk_groups_name UNIQUE (name),
    CONSTRAINT fk_groups_tournament
        FOREIGN KEY (tournament_id) REFERENCES tournament(id)
);

CREATE TABLE team (
    id            BIGINT      NOT NULL AUTO_INCREMENT PRIMARY KEY,
    name          VARCHAR(128) NOT NULL,
    code          VARCHAR(8)  NOT NULL,
    flag_emoji    VARCHAR(16),
    confederation VARCHAR(32) NOT NULL,
    group_id      BIGINT,
    rating        DOUBLE,
    CONSTRAINT uk_team_code UNIQUE (code),
    CONSTRAINT fk_team_group
        FOREIGN KEY (group_id) REFERENCES groups(id)
);

-- Now that team exists, wire up tournament's champion FK.
ALTER TABLE tournament
    ADD CONSTRAINT fk_tournament_champion
    FOREIGN KEY (champion_team_id) REFERENCES team(id);

CREATE TABLE player (
    id            BIGINT       NOT NULL AUTO_INCREMENT PRIMARY KEY,
    team_id       BIGINT       NOT NULL,
    name          VARCHAR(128) NOT NULL,
    position      VARCHAR(16)  NOT NULL,
    sub_position  VARCHAR(16),
    age           INT          NOT NULL,
    jersey_number INT,
    attributes    CLOB         NOT NULL,
    photo_url     VARCHAR(512),
    CONSTRAINT fk_player_team
        FOREIGN KEY (team_id) REFERENCES team(id)
);
CREATE INDEX idx_player_team ON player(team_id);

CREATE TABLE matches (
    id             BIGINT       NOT NULL AUTO_INCREMENT PRIMARY KEY,
    stage          VARCHAR(16)  NOT NULL,
    home_team_id   BIGINT,
    away_team_id   BIGINT,
    home_source    VARCHAR(128),
    away_source    VARCHAR(128),
    matchday       INT,
    group_id       BIGINT,
    kickoff_order  INT          NOT NULL,
    status         VARCHAR(16)  NOT NULL,
    home_score     INT,
    away_score     INT,
    played_at      TIMESTAMP,
    CONSTRAINT fk_matches_home
        FOREIGN KEY (home_team_id) REFERENCES team(id),
    CONSTRAINT fk_matches_away
        FOREIGN KEY (away_team_id) REFERENCES team(id),
    CONSTRAINT fk_matches_group
        FOREIGN KEY (group_id) REFERENCES groups(id)
);
CREATE INDEX idx_matches_stage     ON matches(stage);
CREATE INDEX idx_matches_status    ON matches(status);
CREATE INDEX idx_matches_matchday  ON matches(matchday);

CREATE TABLE match_event (
    id                   BIGINT       NOT NULL AUTO_INCREMENT PRIMARY KEY,
    match_id             BIGINT       NOT NULL,
    match_minute         INT          NOT NULL,  -- `minute` is an H2 2.x reserved keyword
    type                 VARCHAR(32)  NOT NULL,
    primary_player_id    BIGINT,
    secondary_player_id  BIGINT,
    team_id              BIGINT       NOT NULL,
    description          VARCHAR(512),
    CONSTRAINT fk_me_match
        FOREIGN KEY (match_id) REFERENCES matches(id) ON DELETE CASCADE,
    CONSTRAINT fk_me_primary
        FOREIGN KEY (primary_player_id) REFERENCES player(id),
    CONSTRAINT fk_me_secondary
        FOREIGN KEY (secondary_player_id) REFERENCES player(id),
    CONSTRAINT fk_me_team
        FOREIGN KEY (team_id) REFERENCES team(id)
);
CREATE INDEX idx_match_event_match ON match_event(match_id);

-- One row per player the server has seen. A player who chose a language has it in chosen, and a player who
-- never chose one still has a row once their client reported a language: that is what lets the next server
-- they reach open in the right language before their first message is drawn.
CREATE TABLE IF NOT EXISTS {prefix}player (
    player_id VARCHAR(36) NOT NULL,
    chosen    VARCHAR(35),
    client    VARCHAR(35),
    PRIMARY KEY (player_id)
);

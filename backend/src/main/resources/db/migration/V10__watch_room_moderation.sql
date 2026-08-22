CREATE TABLE watch_room_bans (
    id BIGSERIAL PRIMARY KEY,
    club_id BIGINT NOT NULL REFERENCES clubs(id) ON DELETE CASCADE,
    user_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    banned_by BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    reason VARCHAR(500),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT uk_watch_room_ban UNIQUE (club_id, user_id)
);

CREATE INDEX idx_watch_room_bans_club ON watch_room_bans(club_id);
CREATE INDEX idx_watch_room_bans_user ON watch_room_bans(user_id);

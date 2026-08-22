ALTER TABLE club_watch_nights ADD COLUMN completed_at TIMESTAMPTZ;

CREATE TABLE club_watch_night_ratings (
    id BIGSERIAL PRIMARY KEY,
    watch_night_id BIGINT NOT NULL REFERENCES club_watch_nights(id) ON DELETE CASCADE,
    user_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    rating INTEGER NOT NULL CHECK (rating BETWEEN 1 AND 5),
    reaction VARCHAR(20),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT uk_watch_night_rating_user UNIQUE (watch_night_id, user_id),
    CONSTRAINT ck_watch_night_reaction CHECK (reaction IS NULL OR reaction IN ('LOVED','GOOD','MEH','NOT_FOR_ME'))
);

CREATE INDEX idx_watch_night_ratings_event ON club_watch_night_ratings(watch_night_id);

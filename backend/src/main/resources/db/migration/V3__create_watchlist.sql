CREATE TABLE watchlist_items (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    tmdb_id BIGINT NOT NULL,
    title VARCHAR(500) NOT NULL,
    poster_url VARCHAR(1000),
    release_date VARCHAR(30),
    tmdb_rating DOUBLE PRECISION,
    added_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),

    CONSTRAINT uk_watchlist_user_movie UNIQUE (user_id, tmdb_id)
);

CREATE INDEX idx_watchlist_user_id
    ON watchlist_items(user_id);

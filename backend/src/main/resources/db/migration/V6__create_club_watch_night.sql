CREATE TABLE club_movie_nominations (
    id BIGSERIAL PRIMARY KEY,
    club_id BIGINT NOT NULL REFERENCES clubs(id) ON DELETE CASCADE,
    tmdb_id BIGINT NOT NULL,
    nominated_by BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    title VARCHAR(500) NOT NULL,
    poster_url VARCHAR(1000),
    release_date VARCHAR(30),
    tmdb_rating DOUBLE PRECISION,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),

    CONSTRAINT uk_club_nomination_movie
        UNIQUE (club_id, tmdb_id)
);

CREATE TABLE club_movie_votes (
    id BIGSERIAL PRIMARY KEY,
    nomination_id BIGINT NOT NULL
        REFERENCES club_movie_nominations(id) ON DELETE CASCADE,
    user_id BIGINT NOT NULL
        REFERENCES users(id) ON DELETE CASCADE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),

    CONSTRAINT uk_nomination_user_vote
        UNIQUE (nomination_id, user_id)
);

CREATE INDEX idx_club_nomination_club
    ON club_movie_nominations(club_id);

CREATE INDEX idx_club_vote_nomination
    ON club_movie_votes(nomination_id);

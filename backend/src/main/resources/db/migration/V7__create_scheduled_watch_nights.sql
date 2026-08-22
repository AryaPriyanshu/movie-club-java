CREATE TABLE club_watch_nights (
    id BIGSERIAL PRIMARY KEY,

    club_id BIGINT NOT NULL
        REFERENCES clubs(id)
        ON DELETE CASCADE,

    nomination_id BIGINT NOT NULL
        REFERENCES club_movie_nominations(id)
        ON DELETE CASCADE,

    scheduled_for TIMESTAMPTZ NOT NULL,

    created_by BIGINT NOT NULL
        REFERENCES users(id)
        ON DELETE CASCADE,

    status VARCHAR(20) NOT NULL DEFAULT 'SCHEDULED',

    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),

    CONSTRAINT ck_watch_night_status
        CHECK (status IN ('SCHEDULED', 'CANCELLED', 'COMPLETED'))
);

CREATE INDEX idx_watch_nights_club
    ON club_watch_nights(club_id);

CREATE INDEX idx_watch_nights_scheduled_for
    ON club_watch_nights(scheduled_for);

CREATE UNIQUE INDEX uk_active_watch_night_per_club
    ON club_watch_nights(club_id)
    WHERE status = 'SCHEDULED';

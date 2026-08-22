ALTER TABLE club_watch_nights
    ADD COLUMN live_started_at TIMESTAMPTZ;

ALTER TABLE club_watch_nights
    DROP CONSTRAINT IF EXISTS ck_watch_night_status;

ALTER TABLE club_watch_nights
    ADD CONSTRAINT ck_watch_night_status
        CHECK (status IN ('SCHEDULED', 'LIVE', 'CANCELLED', 'COMPLETED'));

DROP INDEX IF EXISTS uk_active_watch_night_per_club;
CREATE UNIQUE INDEX uk_active_watch_night_per_club
    ON club_watch_nights(club_id)
    WHERE status IN ('SCHEDULED', 'LIVE');

CREATE INDEX idx_watch_nights_active_lifecycle
    ON club_watch_nights(status, scheduled_for)
    WHERE status IN ('SCHEDULED', 'LIVE');

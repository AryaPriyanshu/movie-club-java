ALTER TABLE club_movie_nominations ADD COLUMN archived_at TIMESTAMPTZ;
ALTER TABLE club_movie_nominations DROP CONSTRAINT IF EXISTS uk_club_nomination_movie;
CREATE UNIQUE INDEX uk_active_club_nomination_movie
    ON club_movie_nominations(club_id, tmdb_id)
    WHERE archived_at IS NULL;
CREATE INDEX idx_club_nomination_active
    ON club_movie_nominations(club_id, archived_at);

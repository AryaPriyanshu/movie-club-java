-- Phase 5.5: isolate every Watch Room by Watch Night event and add privacy controls.

ALTER TABLE clubs
    ADD COLUMN visibility VARCHAR(20) NOT NULL DEFAULT 'PUBLIC',
    ADD COLUMN watch_room_access VARCHAR(20) NOT NULL DEFAULT 'MEMBERS';

ALTER TABLE clubs
    ADD CONSTRAINT ck_club_visibility
        CHECK (visibility IN ('PUBLIC', 'INVITE_ONLY')),
    ADD CONSTRAINT ck_watch_room_access
        CHECK (watch_room_access IN ('MEMBERS', 'INVITE_ONLY'));

ALTER TABLE club_members
    ADD COLUMN joined_via_invite BOOLEAN NOT NULL DEFAULT FALSE;

-- Owners always retain access; other existing members become normal members until they use an invite link.
UPDATE club_members SET joined_via_invite = (role = 'OWNER');

ALTER TABLE watch_room_messages
    ADD COLUMN watch_night_id BIGINT REFERENCES club_watch_nights(id) ON DELETE CASCADE;

CREATE INDEX idx_watch_room_messages_event_created
    ON watch_room_messages(watch_night_id, created_at DESC)
    WHERE watch_night_id IS NOT NULL;

ALTER TABLE watch_room_bans
    ADD COLUMN watch_night_id BIGINT REFERENCES club_watch_nights(id) ON DELETE CASCADE;

ALTER TABLE watch_room_bans
    DROP CONSTRAINT IF EXISTS uk_watch_room_ban;

CREATE UNIQUE INDEX uk_watch_room_ban_event_user
    ON watch_room_bans(watch_night_id, user_id)
    WHERE watch_night_id IS NOT NULL;

CREATE INDEX idx_watch_room_bans_event
    ON watch_room_bans(watch_night_id, created_at DESC)
    WHERE watch_night_id IS NOT NULL;

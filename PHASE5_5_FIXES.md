# Movie Club v2 — Phase 5.5 fixes

Phase 5.5 is a stabilization and privacy pass built on Phase 5.4.

## Watch Night / Watch Room lifecycle

- Every Watch Room is now scoped to a specific Watch Night event ID instead of only the club ID.
- Chat history, room bans, WebSocket presence, and WebRTC signaling no longer leak into later Watch Nights.
- Ending, cancelling, replacing, or auto-completing a Watch Night actively closes that room and disconnects connected participants.
- Clients release microphone, camera, screen capture, peer connections, and the WebSocket when a room closes.
- The active nomination ballot is archived as the Watch Night becomes live, so the winning ballot does not remain displayed as the current leader.
- The nominations endpoint also refreshes event lifecycle state before returning the current ballot, preventing stale ballot races around the scheduled start time.
- Once a Watch Night is scheduled, the ballot is immediately replaced by a confirmed-event view and nomination/vote changes are rejected server-side, including from stale tabs.

## Watch Room UX

- Host/moderator member actions render in a viewport-level menu so they are not clipped by the People panel.
- The menu automatically opens upward when there is insufficient space below it.
- Enter sends a chat message; Shift+Enter inserts a newline.
- Temporary notices automatically dismiss; errors also clear after a short delay.
- Backend moderation errors are converted into readable messages rather than exposing HTTP status text.
- Fullscreen controls fade when inactive and reappear when the pointer moves.
- Room access is revalidated for WebSocket actions so privacy changes are enforced server-side.
- Local development now supports both `localhost` and `127.0.0.1`; the latter loads interactive Next.js assets and connects Watch Room WebSockets directly to the backend on port 8080.

## Club and Watch Room privacy

- Clubs can be `PUBLIC` or `INVITE_ONLY`.
- Invite-only clubs are hidden from Explore and reject direct join attempts.
- Existing members can still access a club after it becomes private.
- Watch Rooms can allow all club members or only the host, moderators, and invite-authorized members.
- Members who already belong to a club can open a valid invite link later to unlock an invite-only Watch Room.
- Club pages show privacy badges and owners can change privacy from Club Settings.
- Invite links can now be revoked directly from the invite dialog.

## Accessibility / polish

- End Watch Night now uses a high-contrast destructive button style.
- Privacy state is shown clearly with compact badges.
- Login accepts either a username or an email address while remaining compatible with older email-only clients.
- Account menus work with keyboard focus and touch, movie/club cards expose real accessible controls, and dialog close buttons have descriptive labels.
- Temporary movie-catalog failures show a readable message and an in-place retry action.
- Dynamic posters and avatars use the Next.js image component with explicit dimensions to prevent layout shifts and remove image-performance warnings.
- Existing account security, email verification, delete-account, AI, notifications, ratings, and media privacy fixes from Phase 5.4 remain intact.

## Database

Flyway migration `V18__watch_room_sessions_and_privacy.sql` adds:

- club visibility
- Watch Room access mode
- invite-origin membership tracking
- Watch Night IDs on room messages
- Watch Night IDs on room bans
- event-scoped indexes/uniqueness for room state

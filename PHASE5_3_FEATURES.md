# Movie Club Phase 5.3 — Social Watch Night Release

## New features

### Immersive Watch Room
- Fullscreen Watch Stage button and double-click fullscreen toggle.
- Shared screens become the primary stage for every participant, including remote viewers.
- Screen shares use `object-fit: contain` to avoid cropping.
- Live member media indicators show who is using mic/camera or sharing a screen.
- Existing host/moderator kick, ban, promote and unban controls are preserved.
- Mic/camera/screen tracks are explicitly stopped and released on disable, leave, navigation, and unexpected realtime disconnects.

### Club invites
- Club owners can generate secure 7-day invite links (the backend also permits trusted club moderators).
- Public invite preview page at `/invite/{token}`.
- Logged-out visitors can log in and return to the pending invite automatically.
- Accepting an invite joins the club and notifies the owner.

### Notifications
- Notification bell across Discover, Clubs, Club Detail, Profile and Watch Room.
- Unread count, latest 50 notifications, mark-one-read and mark-all-read.
- Notifications for discussion replies, new club members, Watch Night scheduling/cancellation/completion, and 30-minute Watch Night reminders.

### Watch Night history + ratings
- Club owners can mark an event watched after its scheduled start.
- Completed events move into Past Watch Nights.
- Members can give 1–5 stars plus Loved / Good / Meh / Not for me reactions.
- Club-wide average rating and rating count are shown.
- History summary includes total watched, average Watch Night rating and highest-rated watched title.
- Completing a Watch Night archives the ballot so the next Watch Night starts with a clean slate while history remains intact.

### Smarter Gemini recommendations
- Home AI recommendations now use the signed-in user's watchlist and past Watch Night ratings when available.
- Club AI suggestions consider club description, completed Watch Nights, group ratings and current ballot.
- Gemini's verified default is `gemini-3.5-flash-lite`; a leftover `-lite-lite` fallback typo was corrected.
- TMDB still verifies and renders all movie data.

## Database migrations
- V11 — club invites
- V12 — notifications
- V13 — Watch Night completion and ratings
- V14 — Watch Night reminder state
- V15 — recurring ballot rounds / archived nominations

## Deliberately not included
- JustWatch Partner API / provider availability remains on hold.
- No API keys or `.env` files are included in the distributable ZIP.

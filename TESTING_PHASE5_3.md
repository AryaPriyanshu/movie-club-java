# Phase 5.3 testing checklist

## Startup
1. Copy your existing `backend/.env` into this build.
2. Backend: `set -a; source .env; set +a; mvn spring-boot:run`
3. Frontend: `cd frontend && npm install && npm run dev`
4. Confirm Flyway applies V11 through V15.

## Club invite
- As club owner, click **Invite members**.
- Copy link and open it in another browser/private window.
- Verify public preview loads.
- Log in and accept the invite.
- Verify the account joins the club and owner gets a notification.

## Notifications
- Reply to another user's discussion and confirm the author gets a notification.
- Schedule and cancel a Watch Night and confirm other club members get the appropriate notifications.
- Confirm notification unread count, open-item behavior, and **Mark all read**.

## Watch Night history
- Schedule an event for a time a few minutes ahead (or use a test database value in the past).
- After start time, owner clicks **Mark watched**.
- Confirm current event disappears and appears under **Club watch history**.
- Confirm old ballot disappears and a fresh nomination round is available.
- Rate the watched movie with multiple accounts; verify average/rating count update.
- Add a quick reaction and refresh to verify persistence.

## AI personalization
- Save several movies to a user's watchlist and rate at least one completed Watch Night.
- Use **Ask AI what to watch** and confirm recommendations still resolve to real TMDB movie cards.
- Open Watch Night nomination AI suggestions and confirm watched/currently nominated movies are avoided where appropriate.

## Watch Room
- Join with two browser sessions/accounts.
- Test Mic on/off and Camera on/off; confirm macOS privacy indicators release after stopping capture.
- Share screen from one session. Confirm the other session automatically presents it as the large primary stage without cropping.
- Double-click the shared stage and test **Fullscreen** / Esc.
- Stop sharing via both Movie Club button and the browser's native stop-sharing control.
- Verify member mic/camera/share indicators update.
- Test host/moderator kick, ban, promote/demote and unban.
- Leave the room and confirm all media capture is released.
- With mic/camera enabled, stop the backend or otherwise close the realtime connection and confirm capture is released automatically.

## Regression
- Club edit/delete three-dot menus.
- Discussion/comment edit/delete menus.
- Profanity/NSFW moderation.
- Profile image upload/removal and automatic redirect after save.
- TMDB discovery/search/watchlist.

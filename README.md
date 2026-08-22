# Movie Club v2 — Phase 5.6

Movie Club is a full-stack social movie-discovery app built around TMDB, clubs, AI recommendations, Watch Nights, and live Watch Rooms.

## Stack

- **Backend:** Java 21, Spring Boot 4.1, Spring Security/JWT, JPA/Hibernate, PostgreSQL, Flyway
- **Frontend:** Next.js App Router, React, TypeScript
- **Movie data:** TMDB
- **Optional AI:** Google Gemini (`gemini-3.5-flash-lite` by default)
- **Realtime Watch Room:** WebSocket signaling/chat + browser WebRTC for mic, camera, screen sharing, and fullscreen viewing

## Phase 5.6 highlights

- Login accepts a username or email address and authentication now uses a Secure, HttpOnly, SameSite session cookie rather than a JavaScript-readable token.
- Unsafe browser requests and Watch Room WebSocket handshakes are restricted to configured application origins.
- Login, registration, resend-verification, and invite-accept endpoints have abuse rate limits.
- Watch Room WebRTC obtains short-lived TURN credentials from the authenticated backend; a production coturn service is included.
- Docker production services include PostgreSQL, backend, frontend, TURN, Prometheus, and Caddy-managed HTTPS.
- Readiness/liveness probes, Prometheus metrics and alerts, request IDs, graceful shutdown, verified database backup/restore scripts, and production SMTP configuration are included.
- Playwright acceptance tests cover Chrome, Firefox, Safari/WebKit, Pixel 7, and iPhone 15 profiles.
- The scheduled Watch Night regression is locked down in both the UI and automated tests: the active ballot disappears and voting remains closed after scheduling.

Phase 5.5 remains fully included:

- Event-isolated Watch Rooms: chat, presence, bans, and signaling belong to a specific Watch Night and cannot leak into the next event.
- Clean room teardown when a Watch Night ends/cancels/replaces, including media/WebRTC cleanup on connected clients.
- Host/moderator member menu fixed so Promote/Kick/Ban/Unban controls are visible and usable.
- Enter-to-send / Shift+Enter multiline chat, auto-dismissing notices, and cleaner moderation errors.
- Public vs private/invite-only clubs with backend-enforced visibility and membership rules.
- Watch Room access can be all club members or invite-authorized members/moderators only.
- Secure 7-day invite links with revoke support.
- Watch Night ballot cleanup at LIVE transition, high-contrast End Watch Night action, fullscreen auto-hide controls.
- Scheduled Watch Nights show a confirmed event instead of a still-active ballot, with stale voting blocked server-side.
- Login accepts a username or email address, and key navigation/cards now work better with keyboard and touch input.
- Phase 5.4 account security remains included: username availability, stronger passwords, email verification infrastructure, resend verification, and Delete Account.
- Existing Gemini recommendations, AI Watch Night suggestions, discussion moderation/summaries, notifications, history, ratings/reactions, profile avatar uploads, and three-dot content menus remain included.

JustWatch/provider availability remains intentionally deferred.

## Repository history

The original Java command-line edition remains available under `backend/legacy-v1/`. The production-oriented Phase 5.6 web application is the primary project in this repository.

## Local setup

### 1. Backend

Copy your existing local `backend/.env` into this project (the distributable ZIP intentionally does not contain secrets).

```bash
cd backend
set -a
source .env
set +a
mvn clean spring-boot:run
```

Backend: `http://localhost:8080`

Flyway automatically applies migrations through **V18**.

### 2. Frontend

Open a second terminal:

```bash
cd frontend
npm install
npm run dev
```

Frontend: `http://localhost:3000`

The Next.js development server proxies `/backend/*` to Spring Boot on port 8080.

## Secrets

The distributable project must not contain `.env`, TMDB tokens, Gemini keys, database passwords, or JWT secrets. See `backend/.env.example` for configuration names.

## Testing and deployment

See `TESTING_PHASE5_6.md` for local and real-device checks, `DEPLOYMENT_PHASE5_6.md` for production setup, and `VALIDATION_PHASE5_6.md` for the completed acceptance results.

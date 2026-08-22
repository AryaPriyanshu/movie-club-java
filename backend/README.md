# Movie Club API — Phase 5.3

Spring Boot backend for Movie Club.

## Core services

- PostgreSQL + JPA/Hibernate
- Flyway database migrations
- JWT authentication with Spring Security
- TMDB catalog integration via `RestClient`
- Optional Gemini recommendations, summaries, and moderation
- Club discussions/comments and moderation
- Watch Night nominations, voting, scheduling, reminders, history, ratings, and recurring ballots
- Watch Room persistent chat, moderation, WebSocket signaling, and WebRTC presence state
- Club invites and notifications
- Profile avatar uploads under the local `uploads/` runtime directory

## Environment

Start with `.env.example`. At minimum, local development normally needs:

- `TMDB_BEARER_TOKEN`
- PostgreSQL settings (`DB_URL`, `DB_USERNAME`, `DB_PASSWORD`)
- `MOVIECLUB_JWT_SECRET` (use a long random secret; 32+ bytes is recommended)

Optional:

- `GEMINI_API_KEY`
- `GEMINI_MODEL` (defaults to `gemini-3.5-flash-lite`)

Load the file before starting Spring:

```bash
set -a
source .env
set +a
mvn spring-boot:run
```

## Useful endpoints

Public catalog:

- `GET /api/v1/catalog/search?query=Interstellar&page=1`
- `GET /api/v1/catalog/popular?page=1`
- `GET /api/v1/catalog/top-rated?page=1`
- `GET /api/v1/catalog/movies/{tmdbId}`

AI availability:

- `GET /api/v1/ai/status`

Health:

- `GET /actuator/health`

Watch Room signaling endpoint:

- `/ws/watch-room`

## Notes

Gemini is optional: the backend still starts without a Gemini key and local profanity/NSFW checks continue to work. Browser media is sent peer-to-peer through WebRTC; the Spring server handles membership, persistent chat, moderation, and signaling rather than relaying movie video.

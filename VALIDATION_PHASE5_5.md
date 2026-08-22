# Phase 5.5 validation notes

Validation performed before packaging:

- `npx tsc --noEmit`: **0 TypeScript errors**.
- `npm run lint`: **0 ESLint errors and 0 warnings**.
- Java Compiler API parse pass: **113 Java source files parsed, 0 Java syntax errors**.
- Flyway migration chain reviewed through **V18**.
- Watch Room message/ban repositories and REST/WebSocket routes are event-scoped by Watch Night ID.
- Source reference scan found no remaining old club-scoped Watch Room history/ban routes.
- Scheduled Watch Night UI validation confirmed the upcoming event remains visible while the ballot, nomination action, vote controls, and leader badge are absent.
- Scheduled-ballot API validation confirmed nominate, vote, and remove-vote calls return `409` with a readable closed-voting message.
- Username and legacy email login both succeeded against the running backend; invalid identifiers return a neutral `401` response.
- Browser validation confirmed username login, keyboard/touch account menus, accessible movie/club controls, dialog close labels, catalog retry behavior, and correctly rendered optimized posters.
- Live two-user moderation testing passed for Promote, Demote, Kick/rejoin, Ban/rejoin rejection, Unban/re-entry, clean moderation errors, Enter-to-send, Shift+Enter multiline chat, blank-message rejection, room teardown, and replacement-event isolation.
- The viewport-level moderation menu remained fully inside a 1280×720 browser viewport.
- Both `http://localhost:3000` and `http://127.0.0.1:3000` now hydrate correctly in development; Watch Room WebSockets connect to port 8080 on either loopback hostname.
- `mvn clean test`: **8 tests passed**, 0 failures and 0 errors, including authentication and scheduled-ballot regressions.
- `npm run build`: **successful production build**, including TypeScript, page-data collection, and all static/dynamic routes.
- `npm audit --omit=dev`: **0 vulnerabilities**.
- Spring Boot started successfully on Java 26/Maven 3.9.16, connected to PostgreSQL 17, validated all 18 Flyway migrations, and reported actuator health `UP`.
- Distribution archive is cleaned of `.env`, `node_modules`, `.next`, Maven `target`, `.DS_Store`, runtime uploads, and macOS metadata.

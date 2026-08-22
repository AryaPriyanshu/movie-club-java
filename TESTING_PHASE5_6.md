# Phase 5.6 testing

## Automated checks

Backend:

```bash
cd backend
mvn clean test
```

Frontend:

```bash
cd frontend
npm ci
npm run lint
npm run typecheck
npm run test:e2e
```

`npm run test:e2e` creates a production standalone build and tests desktop Chrome, Firefox, Safari/WebKit, Pixel 7, and iPhone 15 profiles.

## Local clean-database acceptance

1. Create an empty PostgreSQL database and point `DB_URL` at it.
2. Start the backend. Flyway must apply V1 through V18 and readiness must return `UP`:

   ```bash
   curl --fail http://localhost:8080/actuator/health/readiness
   ```

3. Register and verify a new account.
4. Log in once with the username and once with the email address.
5. Confirm the login response does not expose an access token, the response sets an HttpOnly cookie, `/api/v1/me` works with that cookie, and fails without it.
6. Create a club, nominate a movie, and schedule a Watch Night.
7. Confirm the club page says `Watch Night scheduled`, says voting is closed, and contains no Vote or Nominate controls.

## Two-user Watch Room acceptance

This final check requires two physical devices and a publicly reachable deployment with TURN enabled.

1. Put device A on Wi-Fi and device B on mobile data or a different network.
2. Use separate host and member accounts. Join the same club and schedule a Watch Night for the current time.
3. Enter the Watch Room on both devices. Allow camera and microphone access.
4. Confirm both participants appear and can hear/see each other. Toggle microphone, camera, and screen share one at a time.
5. On the host, open the member's `•••` menu near every edge of the People panel. Promote the member, then demote if appropriate; confirm the menu is never clipped.
6. Kick the member. Confirm device B leaves the room and device A removes the participant immediately.
7. Rejoin on device B, then ban it. Confirm it is disconnected and cannot re-enter by URL or WebSocket.
8. Unban the member from the host controls and confirm re-entry works.
9. Send chat with Enter, create a newline with Shift+Enter, and confirm temporary notices disappear.
10. End the Watch Night. Confirm both devices release camera/microphone/screen share, leave the room, and no old participant/chat state appears in a newly scheduled event.

## TURN confirmation

While the two devices are connected, inspect the selected WebRTC candidate pair in browser WebRTC diagnostics. At least one restrictive-network test should select a `relay` candidate. If it never does, verify DNS, UDP/TCP 3478, UDP 49160-49200, the public IP, realm, and shared secret.

## Mobile and accessibility pass

- Test portrait and landscape on current iOS Safari and Android Chrome.
- Check home, login/register, club list/detail, nomination/scheduling dialogs, notifications, profile, and Watch Room.
- Verify no horizontal scrolling, controls remain reachable above the mobile keyboard, focus is visible, and dialogs can be dismissed.
- Repeat the primary club and Watch Room flow in current desktop Chrome, Firefox, and Safari.

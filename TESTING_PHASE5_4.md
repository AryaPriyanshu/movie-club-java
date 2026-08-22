# Phase 5.4 Test Checklist

## New account
1. Start backend and frontend.
2. Open a private browser window.
3. Open Create account.
4. Type a username already in use — it should show unavailable before submit.
5. Try a password shorter than 8 characters — Create account should remain disabled.
6. Register with a new username, email, and 8+ character password.
7. If SMTP is configured, open the verification email. If not, click the local development verification link shown after signup.
8. Complete verification, then log in.
9. Join a club and continue the two-user Watch Room test.

## Delete account
1. Open Edit Profile.
2. Scroll to Danger Zone.
3. Click Delete account.
4. Enter an incorrect password — deletion must fail.
5. Enter the correct password but not `DELETE` — deletion must remain disabled/fail.
6. Enter the correct password and `DELETE` — account should be removed and the browser should return to Discover logged out.

## Watch Night lifecycle
1. Schedule a Watch Night a few minutes in the future.
2. Before the scheduled time it should say Upcoming Watch Night.
3. At/after the scheduled time refresh the club page — it should say Live Watch Night / LIVE NOW, not Upcoming.
4. The host should see End Watch Night instead of Reschedule/Cancel.
5. End it — it should leave the active card and appear in Watch Night history.
6. Existing events older than the configured live window should automatically disappear from Upcoming/Live and move to history after lifecycle processing.

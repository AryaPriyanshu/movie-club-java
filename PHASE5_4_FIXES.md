# Movie Club Phase 5.4 — Account Security & Watch Night Lifecycle

## Account creation
- Registration validation now returns useful 4xx errors instead of a generic 500.
- Usernames are checked live while typing and are enforced case-insensitively on the backend.
- Username format is limited to 3–50 letters, numbers, dots, underscores, or hyphens.
- Passwords require at least 8 characters (maximum 128) and obviously predictable passwords are rejected.
- The signup UI includes password-strength feedback.
- Email uniqueness is enforced and checked during signup.

## Email verification
- New accounts are created unverified and cannot log in until their email is verified.
- Verification tokens are random, stored only as SHA-256 hashes, expire after 24 hours by default, and are single-use.
- The app can send verification email through any SMTP provider.
- Local development has a safe fallback: when SMTP is disabled, the signup success screen shows a one-time development verification link, and the backend logs it too.
- Verification emails can be resent with a one-minute cooldown.
- Existing pre-Phase-5.4 accounts remain verified during migration.

### Real email delivery
Add SMTP settings to `backend/.env` and restart the backend:

```env
MAIL_ENABLED=true
MAIL_CONSOLE_FALLBACK=false
MAIL_FROM=your_email@example.com
MAIL_HOST=smtp.gmail.com
MAIL_PORT=587
MAIL_USERNAME=your_email@example.com
MAIL_PASSWORD=your_app_password
MAIL_STARTTLS=true
MOVIECLUB_PUBLIC_BASE_URL=http://localhost:3000
```

For Gmail, use a Google App Password rather than the normal account password.

## Account deletion
- Edit Profile now includes a Danger Zone.
- Deletion requires both the current password and typing `DELETE`.
- The user's avatar is removed and database foreign-key cascades clean up their personal data.
- Clubs owned by the deleted user are also deleted, which is clearly warned in the UI.

## Watch Night lifecycle
Watch Nights now use a real lifecycle:

`SCHEDULED → LIVE → COMPLETED`

- A future event is shown as **Upcoming Watch Night**.
- At its scheduled start time the backend moves it to **LIVE** and the UI changes to **Live Watch Night / LIVE NOW**.
- The host gets an **End Watch Night** action while it is live.
- A forgotten live event is automatically completed after 6 hours by default and moved into Watch Night history.
- Very old events that were stuck as `SCHEDULED` are repaired automatically the next time lifecycle processing runs.
- A live Watch Night cannot be silently replaced by scheduling another event.
- The live window is configurable with `WATCH_NIGHT_LIVE_WINDOW_HOURS`.

## Database migrations
- `V16__account_security_and_verification.sql`
- `V17__watch_night_live_lifecycle.sql`

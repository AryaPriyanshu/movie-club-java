# Phase 5.5 test checklist

Use two isolated browser sessions for multiplayer checks (for example, normal Safari + Private Safari/Chrome).

## 1. Regression startup

- Backend starts and Flyway reaches V18.
- Frontend starts and login works with either an existing username or email address.
- Gemini status is enabled when the Gemini key is loaded.

## 2. Watch Night ballot lifecycle

1. Nominate at least two movies.
2. Schedule the current leader a few minutes in the future.
3. Confirm the ballot, Vote controls, nomination action, and `#1 CURRENT LEADER` badge disappear immediately while the confirmed upcoming event remains visible.
4. From a stale tab or direct API call, confirm nominations and vote changes are rejected while the event is scheduled.
5. When the event becomes LIVE, refresh the club page and confirm the old ballot remains archived.
6. Confirm new nominations can be made for the next Watch Night while the current event is live.

## 3. Watch Room session isolation

1. Enter a live Watch Room with Account A and Account B.
2. Send chat messages from both accounts.
3. End the Watch Night as the host.
4. Confirm both clients leave/close the old room and release media.
5. Schedule a new Watch Night.
6. Enter the new room with Account A only.
7. Confirm old chat is absent and Account B is not shown until it explicitly joins.

## 4. Chat UX

- Enter sends.
- Shift+Enter inserts a newline.
- Whitespace-only messages do not send.
- A profanity/moderation error shows a human-readable message without `400 BAD_REQUEST` text.
- Temporary success/status banners disappear automatically.

## 5. Host/moderator controls

- Open the `•••` menu for a member near the bottom of the People panel.
- Confirm the menu is fully visible and is not clipped.
- Promote member to moderator.
- Demote moderator (host only).
- Kick member and confirm they can rejoin.
- Ban member and confirm they cannot rejoin that Watch Night.
- Unban member and confirm re-entry works.

## 6. Club privacy

### Public club
- Club appears in Explore Clubs.
- A signed-in nonmember can open it and join normally.

### Invite-only club
- Change the club to Private / Invite-only.
- Confirm it disappears from Explore for nonmembers.
- Confirm direct join is rejected.
- Generate an invite and accept it from Account B.
- Confirm Account B joins and can open the private club.
- Revoke the invite and confirm the same unused link can no longer be accepted by another account.

## 7. Watch Room privacy

1. Set Watch Room access to `All club members`; confirm a normal member can enter.
2. Change it to `Invite-only members + moderators`.
3. Confirm a normal member without invite authorization is rejected.
4. Let that existing member open a fresh club invite link and accept it.
5. Confirm the member can now enter the invite-only Watch Room.
6. Confirm host and moderators retain access.

## 8. Media/privacy regression

- Mic on/off updates the macOS privacy indicator correctly.
- Camera on/off updates the macOS privacy indicator correctly.
- Screen share start/stop works remotely.
- Fullscreen works and controls fade after inactivity.
- Leaving or ending the room releases all active browser media tracks.

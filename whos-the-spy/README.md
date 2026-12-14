# Who's the Spy for Yuna

A mobile-first, real-time multiplayer party game served from the same HTTPS origin as its Socket.IO connection. The Android Yuna screen passes a Firebase ID token through the trusted WebView bridge; the server verifies it with Firebase Admin before allowing a socket connection.

## Deploy on Render

1. Push this repository branch to GitHub.
2. In Render, create a new Blueprint and select this repository.
3. Set `YUNA_FIREBASE_PROJECT_ID` to the Firebase project ID used by Yuna.
4. Set `FIREBASE_SERVICE_ACCOUNT_JSON` to the JSON contents of a dedicated Firebase service account key with permission to verify Firebase Authentication ID tokens. Keep it private and never commit it.
5. Set `AGORA_APP_ID` and `AGORA_APP_CERTIFICATE` from the Agora project. Keep the App Certificate in Render's secret environment settings; it is never sent to clients.
6. Deploy the `yuna-whos-the-spy` web service. Check `https://YOUR-SERVICE.onrender.com/api/health`.
7. Build the Android app with the resulting HTTPS origin:
   `./gradlew :app:assembleDebug -PWHOS_SPY_URL=https://YOUR-SERVICE.onrender.com`

The Android integration accepts only a clean HTTPS origin and keeps the Firebase token out of URLs and logs.

## Game flow

- Create a room or join with a five-character code.
- At least three and at most twelve authenticated Yuna users can play.
- Each round privately assigns one spy; other players receive the same secret word.
- Players submit one clue, the host opens voting, and each player votes once.
- The result reveals the spy and word; the host can start another round.

## Room voice behavior

- Every player automatically joins the Agora audio channel for their game room after joining the room.
- Players can speak and hear one another during the lobby and clue/discussion phase.
- When voting starts, every client disables its microphone track while staying connected to the audio channel.
- When voting ends and the result phase begins, microphones automatically reopen. A player who manually muted remains muted.
- Each player can manually mute/unmute or leave voice.

## Operations and limits

- `GET /api/health` is the Render health check.
- Room state is held in memory. Keep the service at one instance; restarting the service clears active rooms. Horizontal scaling needs shared room state and a Socket.IO adapter.
- Firebase Admin verifies revoked tokens. Configure credentials through the hosting provider's secure environment settings; do not commit service-account keys.
- Agora RTC tokens are generated only by the server for authenticated members of the active game room. Tokens currently have a one-hour lifetime and are renewed by the client before expiry.
- Test with multiple real Yuna accounts and physical Android devices before enabling the game for everyone.

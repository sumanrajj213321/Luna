# Who's the Spy for Yuna

A mobile-first, real-time multiplayer party game served from the same HTTPS origin as its Socket.IO connection. The Android Yuna screen passes a Firebase ID token through the trusted WebView bridge; the server verifies it with Firebase Admin before allowing a socket connection.

## Deploy on Render

1. Push this repository branch to GitHub.
2. In Render, create a new Blueprint and select this repository's `feature/whos-spy-yuna-integration` branch. Render reads the root `render.yaml` and prepares the `yuna-whos-the-spy` Docker web service in Singapore.
3. In the service's Environment settings, add the four secret values marked `sync: false`: `YUNA_FIREBASE_PROJECT_ID`, `FIREBASE_SERVICE_ACCOUNT_JSON`, `AGORA_APP_ID`, and `AGORA_APP_CERTIFICATE`. Use the Firebase project ID used by Yuna and a dedicated Firebase service account key with permission to verify Firebase Authentication ID tokens. Keep the service-account JSON and Agora App Certificate private; never commit or paste them into chat.
4. Manually deploy the service from Render after all four values are saved. Check `https://YOUR-SERVICE.onrender.com/api/health` and confirm it returns `{ ok: true, service: "yuna-whos-the-spy" }`.
5. Build the Android app with the resulting HTTPS origin:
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

# Who's the Spy for Yuna

A mobile-first, real-time multiplayer party game served from the same HTTPS origin as its Socket.IO connection. The Android Yuna screen passes a Firebase ID token through the trusted WebView bridge; the server verifies it with Firebase Admin before allowing a socket connection.

## Deploy on Render

1. Push this repository branch to GitHub.
2. In Render, create a new Blueprint and select this repository.
3. Set `YUNA_FIREBASE_PROJECT_ID` to the Firebase project ID used by Yuna.
4. Set `FIREBASE_SERVICE_ACCOUNT_JSON` to the JSON contents of a dedicated Firebase service account key with permission to verify Firebase Authentication ID tokens. Keep it private and never commit it.
4. Deploy the `yuna-whos-the-spy` web service. Check `https://YOUR-SERVICE.onrender.com/api/health`.
5. Build the Android app with the resulting HTTPS origin:
   `./gradlew :app:assembleDebug -PWHOS_SPY_URL=https://YOUR-SERVICE.onrender.com`

The Android integration accepts only a clean HTTPS origin and keeps the token out of URLs and logs.

## Game flow

- Create a room or join with a five-character code.
- At least three and at most twelve authenticated Yuna users can play.
- Each round privately assigns one spy; other players receive the same secret word.
- Players submit one clue, the host opens voting, and each player votes once.
- The result reveals the spy and word; the host can start another round.

## Operations and limits

- `GET /api/health` is the Render health check.
- Room state is held in memory. Keep the service at one instance; restarting the service clears active rooms. Horizontal scaling needs shared room state and a Socket.IO adapter.
- The Firebase Admin service uses the server's runtime credentials and verifies revoked tokens. Do not upload service-account keys or expose the session secret in the Android app.
- Configure Firebase Admin credentials through the hosting provider's supported service identity/credentials mechanism. Do not commit credentials.
- Test with multiple real Yuna accounts before enabling the game for all users.

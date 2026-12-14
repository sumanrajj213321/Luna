# Who's the Spy integration

The Android integration is isolated on `feature/whos-spy-yuna-integration`. Do not merge it into `main` without explicit approval.

## Android configuration

The Yuna Home screen's **Games** shortcut opens the native `Who's the Spy` screen. The screen hosts the multiplayer web game in an Android WebView and forwards the signed-in Firebase user's ID token to the game's trusted JavaScript bridge.

Set the HTTPS game origin when building:

```bash
./gradlew :app:assembleDebug -PWHOS_SPY_URL=https://YOUR-GAME-HOST
```

The WebView blocks file access, third-party cookies, geolocation, mixed content, and navigation away from the configured HTTPS host. Microphone permission is requested only after the player chooses **Join voice**, and only audio capture from the trusted game origin is granted. Camera access is not granted.

## Game hosting requirements

Deploy the `whos-the-spy` directory as a single-instance Docker web service. Configure these environment variables in the hosting provider's secure settings:

- `YUNA_FIREBASE_PROJECT_ID`: the Firebase project ID used by Yuna.
- `FIREBASE_SERVICE_ACCOUNT_JSON`: service-account JSON with permission to verify Firebase Authentication ID tokens.
- `AGORA_APP_ID`: the Agora project App ID.
- `AGORA_APP_CERTIFICATE`: the Agora App Certificate. Store this as a secret; never commit it or expose it to the browser.

The server verifies Firebase ID tokens before accepting Socket.IO connections. Only an authenticated member of the active game room can request a room-scoped Agora token. The server chooses the Agora UID and channel name; the App Certificate remains server-side. The browser automatically connects every player to the room's Agora audio channel after they enter the game room. Microphones remain enabled during the lobby, clue/discussion phase, and result screen. When the room phase changes to voting, every client disables its local microphone track while keeping the Agora connection active, so players cannot discuss or speak during voting. When voting ends and the result phase begins, microphones automatically reopen unless a player had manually muted themselves. Players retain individual mute and leave controls. The Android screen passes the Firebase ID token only through the trusted JavaScript bridge, never through a URL or local storage.

The Render Blueprint is `whos-the-spy/render.yaml`; its health check is `/api/health`. Set all four environment variables above in the Render service. The Agora browser SDK is loaded from Agora's CDN.

## Voice and room limitations

All connected players in the same game room join one Agora audio channel. Each participant can mute or leave voice independently. Agora tokens currently have a one-hour lifetime; a voice session must reconnect to obtain a fresh token after expiry.

Room/player/game state currently lives in process memory (`Map` objects). Use exactly one running service instance. A server restart clears active rooms, and horizontal scaling is not supported until shared room state and a Socket.IO adapter are implemented.

## Verification boundary

The server validation workflow runs Node tests, browser JavaScript syntax checks, and a Docker image build. These checks do not replace a deployed, multi-account voice test on physical Android devices. Confirm Agora project credentials and microphone permission behavior after deployment.

## Current status

- Android navigation, secure WebView hosting, Firebase identity handoff, and WebView cleanup are on this feature branch.
- In-game Agora voice controls and authenticated server-side token issuance are added on this feature branch.
- The game URL is not hardcoded; build with `-PWHOS_SPY_URL=...` after deploying the companion web service.
- No changes have been made to Yuna's `main` branch, and no merge has been performed.
- A production APK or live multiplayer voice test has not yet been produced.

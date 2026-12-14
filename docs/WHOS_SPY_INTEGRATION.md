# Who's the Spy integration

The Android integration is isolated on `feature/whos-spy-yuna-integration`. Do not merge it into `main` without explicit approval.

## Android configuration

The Yuna Home screen's **Games** shortcut opens the native `Who's the Spy` screen. The screen hosts the multiplayer web game in an Android WebView and forwards the signed-in Firebase user's ID token to the game's trusted JavaScript bridge.

Set the HTTPS game origin when building:

```bash
./gradlew :app:assembleDebug -PWHOS_SPY_URL=https://YOUR-GAME-HOST
```

If `WHOS_SPY_URL` is not set, the screen displays a configuration message instead of loading an unsafe or guessed URL. The WebView blocks file-URL access, third-party cookies, geolocation, mixed content, and navigation away from the configured HTTPS host; Safe Browsing is enabled where supported.

## Game hosting requirements

Deploy the `whos-the-spy` directory as a single-instance Docker web service. Configure these environment variables on the host:

- `YUNA_FIREBASE_PROJECT_ID`: the Firebase project ID used by Yuna.
- `FIREBASE_SERVICE_ACCOUNT_JSON`: service-account JSON with permission to verify Firebase Authentication ID tokens. Keep this secret in the hosting provider's secret/environment settings; never commit it or paste it into source files.

The server verifies each Firebase ID token using Firebase Admin SDK before accepting a Socket.IO connection. The Android screen passes the token only after the trusted page reports `window.yunaGameReady === true`; the page then calls `window.onYunaIdentityToken(firebaseIdToken)`. Tokens are not placed in URLs or local storage.

The Render Blueprint is `whos-the-spy/render.yaml`; its health check is `/api/health`. Set the two environment variables above in the Render service before expecting authenticated gameplay to work.

## Room-state limitation

Room/player/game state currently lives in process memory (`Map` objects). Use exactly one running service instance. A server restart clears active rooms, and horizontal scaling is not supported until shared room storage and a Socket.IO adapter are implemented. No SQLite persistence is currently implemented.

## Verification boundary

The server validation workflow runs the Node tests, browser JavaScript syntax check, and Docker image build. These checks do not replace a deployed, multi-account end-to-end test.

## Current status

- Android navigation, secure WebView hosting, Firebase identity handoff, and WebView cleanup are added on this feature branch.
- The game URL is intentionally not hardcoded; deploy the companion web project and pass its HTTPS URL with `-PWHOS_SPY_URL=...` when building.
- No changes have been made to Yuna's `main` branch, and no merge has been performed.
- A production APK or live multiplayer test has not yet been produced.

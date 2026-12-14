# Who's the Spy integration

The Android integration is isolated on `feature/whos-spy-yuna-integration`. Do not merge it into `main` without explicit approval.

## Android configuration

The Yuna Home screen's **Games** shortcut opens the native `Who's the Spy` screen. The screen hosts the multiplayer web game in an Android WebView and forwards the signed-in Firebase user's ID token to the game's trusted JavaScript bridge.

Set the HTTPS game origin when building:

```bash
./gradlew :app:assembleDebug -PWHOS_SPY_URL=https://YOUR-GAME-HOST
```

If `WHOS_SPY_URL` is not set, the screen displays a configuration message instead of loading an unsafe or guessed URL. The WebView also blocks file-URL access, third-party cookies, and geolocation; enables Safe Browsing where Android supports it; and requires a user gesture for media playback.

## Game hosting requirements

The web game must be deployed with its Socket.IO server reachable in production. Configure the game host with:

- `YUNA_FIREBASE_PROJECT_ID`: the Firebase project used by Yuna.
- `YUNA_FIRESTORE_DATABASE_ID`: the Firestore database ID used by Yuna (normally `(default)`).
- `YUNA_SESSION_SECRET`: a private random secret of at least 32 characters.
- `NEXT_PUBLIC_APP_URL` and `NEXT_PUBLIC_SOCKET_URL`: production HTTPS/WSS origins as required by the deployment.

The Android screen sends the Firebase ID token only after the trusted page reports `window.yunaGameReady === true`; the game then calls `window.onYunaIdentityToken(firebaseIdToken)`. The game exchanges it server-side and uses its short-lived signed game session for Socket.IO. Never put Firebase ID tokens in URLs or logs.

## Hosting the game server

The companion Who's the Spy web project includes a Dockerfile and Render Blueprint for a single-instance Socket.IO deployment with a persistent SQLite disk. Deploy that web project first, set `YUNA_FIREBASE_PROJECT_ID` to Yuna's Firebase project ID, and copy the resulting HTTPS service URL into the Android build's `WHOS_SPY_URL` property. Render generates `YUNA_SESSION_SECRET`; keep it server-side. The web project health check is `/api/health`.

Keep the game server at one instance while room state is held in memory. Horizontal scaling requires shared room state and a Socket.IO adapter, which are not configured here.

## Verification boundary

The Android integration has been committed, but no production build or end-to-end multiplayer test has been confirmed. The hosting blueprint is prepared separately; it still requires a GitHub source repository and a Render deployment with the Firebase project ID configured.

## Current status

- Android navigation, secure WebView hosting, Firebase identity handoff, and WebView cleanup are added on this feature branch.
- The game URL is intentionally not hardcoded; deploy the companion web project and pass its HTTPS URL with `-PWHOS_SPY_URL=...` when building.
- No changes have been made to Yuna's `main` branch, and no merge has been performed.
- A production APK or live multiplayer test has not yet been produced.

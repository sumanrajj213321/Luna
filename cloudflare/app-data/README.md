# Yuna app-data migration foundation

This database is intentionally separate from `yuna-catalog`. The catalogue Worker and its D1 database remain unchanged.

## What this migration does first

- Preserves Firestore document IDs, collection names, parent paths, timestamps, and REST-format field JSON in `app_documents`. The composite key includes `parent_path`, so same-named documents in different subcollections do not collide.
- Adds indexes for per-user and collection/time lookups.
- Adds an idempotency table for retry-safe transactional operations.
- Adds a coin-ledger table for auditable balance changes.
- Tracks import batches so an import can be validated before any app cutover.

## Important boundaries

1. This is a schema foundation, **not a live cutover**. The Android app still reads/writes Firestore.
2. Do not delete or disable Firestore. Keep it as the source of truth until the D1 import, API, app integration, and reconciliation all pass.
3. The current catalogue Worker is read-only and is not reused for user data.
4. Do not put a service-account key, access token, user export, or private message content in this repository.
5. Firestore REST-format fields must be decoded by a typed converter; do not cast integer values through JavaScript Number where values may exceed Number.MAX_SAFE_INTEGER. The ledger stores `amount_decimal` as decimal text so large coin amounts are not rounded or truncated; validate and perform decimal-safe arithmetic in the API.
6. Coin balance changes, gift sends, and ownership purchases must be implemented as authenticated, idempotent D1 transactions. Never trust client-supplied sender IDs, prices, balances, or recipient ownership.
7. Firestore subcollections are not represented by a top-level collection export unless they were explicitly traversed. Inventory and migrate them separately.
8. Presence, voice-seat state, and chat delivery need a realtime design; D1 alone does not provide Firestore snapshot listeners.

## Next implementation stages

- Preflight the private export locally: collection counts, duplicate document paths, parent paths, missing required IDs, and subcollection coverage. `scripts/prepare-import.mjs` now creates 100-document SQL batches plus a counts-only SHA-256 summary. Keep the export and generated SQL files local; never commit them.
- Create a dedicated `yuna-app-data` D1 database and bind it as `APP_DATA_DB` only to a new app-data Worker.
- Add Firebase ID-token verification and per-document authorization before any read/write route.
- Import in idempotent batches; verify per-collection counts and deterministic checksums.
- Implement transactional coin/gift/ownership APIs and cursor-paginated history APIs.
- Migrate app repositories behind a feature flag; validate with dual-read comparisons before switching writes.
- Retain rollback to Firestore until production reconciliation is complete.

## Prepare the private export locally

Run from the repository root (Node.js 18+):

```bash
node cloudflare/app-data/scripts/prepare-import.mjs /path/to/firestore-backup.json ./d1-import
```

Review `d1-import/preflight-summary.json` for collection counts and the total document count. The generated SQL files contain user data: keep the directory private and do not commit or share it. The script only prepares batches; it does not connect to Cloudflare or perform a live import. Run the regression checks with `node --test cloudflare/app-data/scripts/prepare-import.test.mjs`.

## Apply

From `cloudflare/app-data`, after creating the separate D1 database and updating its database ID in a new `wrangler.toml`:

```bash
wrangler d1 migrations apply yuna-app-data --remote
```

Do not run this against `yuna-catalog`.

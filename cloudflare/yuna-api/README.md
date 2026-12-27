# Yuna D1 API — staged relationship read foundation

This Worker adds an authenticated, read-only D1 endpoint for the relationship/BFF
projection. It does not change Android reads or relationship writes yet.

## Deploy prerequisites
1. Create a Cloudflare D1 database named `yuna-app`.
2. Replace the placeholder `database_id` in `wrangler.toml` with the real ID.
3. From this directory run `npm install`, then `npm run migrate:remote`, then
   `npm run deploy`.
4. Check `/health` and then test `GET /v1/relationship-tags` with a valid
   Firebase ID token.

## Important cutover boundary
The existing app still writes relationship data to Firestore. This endpoint returns
only rows present in D1. Do not switch Android to this endpoint until the existing
Firestore `relationship_public_tags` and partner profile data have been backfilled,
counts/reconciliation have passed, and a write-sync strategy is deployed.
The schema intentionally contains only the read projection needed for the first
migration slice; it does not move coin balances, purchases, invites, or relationship
transactions.

Firebase Authentication remains the identity provider. The Worker validates Firebase
ID tokens before returning user-scoped relationship rows. No service-account key or
API secret is stored in this repository.

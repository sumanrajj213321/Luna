# Yuna D1 API — staged relationship read foundation

This Worker provides an authenticated, read-only D1 endpoint for the relationship/BFF projection.

## Deploy prerequisites
1. Create a Cloudflare D1 database named `yuna-app`.
2. Replace the placeholder `database_id` in `wrangler.toml` with the real ID.
3. From this directory run `npm install`, then `npm run migrate:remote`, then `npm run deploy`.
4. Check `/health` and then test `GET /v1/relationship-tags` with a valid Firebase ID token.

## Backfill export (read-only)
From the repository root, with a trusted Firebase Admin service account available as
`FIREBASE_SERVICE_ACCOUNT_JSON`:

```sh
npm install --prefix functions --no-package-lock --ignore-scripts
NODE_PATH=functions/node_modules node scripts/export-relationship-d1-sql.js > relationship-d1-backfill.sql
```

Review the generated SQL and stderr counts before importing. Then, from this directory:

```sh
npx wrangler d1 execute yuna-app --remote --file ../../relationship-d1-backfill.sql
```

The exporter reads active `relationship_public_tags` in document-ID pages and fetches
the referenced user profiles in batches. It does not write to Firestore or D1. Keep
the SQL file private because it contains user profile data. Re-run the export before
cutover to capture changes made during the first backfill.

## Important cutover boundary
The Android app still reads and writes relationship data in Firestore. This endpoint
returns only rows present in D1. Do not switch Android to this endpoint until the
backfill has been imported, counts and sample records reconciled, and a write-sync
strategy is deployed. This first slice does not migrate coin balances, purchases,
invites, or relationship transactions.

Firebase Authentication remains the identity provider. The Worker validates Firebase
ID tokens before returning user-scoped relationship rows. No service-account key or
API secret is stored in this repository.

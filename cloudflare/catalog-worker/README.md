# Yuna Catalog Worker (Cloudflare D1)

This Worker is a read-only catalogue API foundation. It supports gift, frame, title, badge, charm, room-background and VIP catalogue records in D1. It does not move balances, purchases, ownership, gifts, transactions, chats, profiles or live-room state out of Firestore.

## Database setup

Create a D1 database named `yuna-catalog`, then set its ID in `wrangler.toml` (or use the GitHub deployment workflow). Apply migrations:

```sh
npx wrangler@4 d1 migrations apply yuna-catalog --remote
npx wrangler@4 deploy
```

The migration creates `catalog_items` and an index for active catalogue reads. Insert approved catalogue rows using parameterized D1 statements; `payload` stores additional display metadata as JSON.

## API

- `GET /health` — health check.
- `GET /v1/catalog?type=gift|frame|title|badge|charm|room_background|vip` — requires a Firebase ID token in `Authorization: Bearer <token>`.

The Worker validates Firebase token signature and standard claims against the configured Firebase project before returning active rows. The API is read-only; no client write route exists.

## Scope and cost safeguards

D1 free-tier usage is subject to Cloudflare's current account limits and shared account usage. This code does not add a payment method, enable paid services or configure billing. Do not insert live economy or private user data into this database.

The migrations seed the current gift/VIP defaults, profile titles and frames, and the 12 badge shop defaults. Migration `0004` rebuilds the catalogue table to add the `badge` type while preserving existing rows.

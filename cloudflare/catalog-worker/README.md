# Yuna Catalog Worker (Cloudflare D1)

This Worker is a read-only catalogue API foundation. It supports gift, frame, title, badge, charm, room-cover, room-background and VIP catalogue records in D1. It does not move balances, purchases, ownership, gifts, transactions, chats, profiles or live-room state out of Firestore.

## Database setup

Create a D1 database named `yuna-catalog`; its ID is configured in `wrangler.toml`.

For deployment through GitHub Actions, add these repository Actions secrets:
- `CLOUDFLARE_API_TOKEN`: a Cloudflare API token with permission to deploy Workers and edit D1 databases for the account.
- `CLOUDFLARE_ACCOUNT_ID`: the Cloudflare account ID.

Then open **Actions → Deploy Yuna Catalog Worker → Run workflow**. The workflow applies pending D1 migrations remotely and deploys the Worker. Do not paste API tokens into chat or commit them to the repository.

For manual deployment, run:

```sh
npx wrangler@4 d1 migrations apply yuna-catalog --remote
npx wrangler@4 deploy
```

The migration creates `catalog_items` and an index for active catalogue reads. The migrations seed the current gift/VIP defaults, profile titles and frames, charm milestones, room covers, and the animated room-background themes. Migration `0004` rebuilds the catalogue table to add the `badge` type while preserving existing rows.

## API

- `GET /health` — health check.
- `GET /v1/catalog?type=gift|frame|title|badge|charm|room_cover|room_background|vip (or `types=` with comma-separated values)` — requires a Firebase ID token in `Authorization: Bearer <token>`.

The Worker validates Firebase token signature and standard claims against the configured Firebase project before returning active rows. The API is read-only; no client write route exists.

## Scope and cost safeguards

D1 free-tier usage is subject to Cloudflare's current account limits and shared account usage. This code does not add a payment method, enable paid services or configure billing. Do not insert live economy or private user data into this database.

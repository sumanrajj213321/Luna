# Yuna Music Library Worker (Cloudflare R2)

The Worker stores new private music uploads and public community contributions in Cloudflare R2 Standard storage. The Android API paths remain unchanged. Existing DBByte tracks can remain readable during migration when the optional legacy `DBBYTE_API_KEY` and `DBBYTE_BUCKET` settings are still configured; DBByte is not required for new R2-only uploads.

## Free-tier limits and safeguards

Cloudflare R2 Standard includes monthly allowances of 10 GB-month storage, 1 million Class A operations, 10 million Class B operations, and free egress. This Worker caps stored audio at approximately 9.5 GiB and each upload at 15 MiB. It does not configure billing, add a payment method, or upgrade the Cloudflare plan. The monthly operation allowance is account-wide and cannot be hard-capped by this Worker; review Cloudflare usage/billing controls to avoid charges if account usage exceeds the free allowance.

Use the Standard storage class only. Do not enable Infrequent Access for this bucket.

## Cloudflare bindings

Wrangler binds:
- `MUSIC_BUCKET` to the R2 bucket `vibeplay-music`
- `FAMILY_COVERS` to the existing Workers KV namespace `yuna-family-covers` (added by the deployment workflow)

The deployment workflow creates the R2 bucket if it does not already exist. Required GitHub Actions secrets:
- `CLOUDFLARE_API_TOKEN` — permission to deploy Workers, manage R2 buckets/objects, and manage Workers KV namespaces
- `CLOUDFLARE_ACCOUNT_ID`

Optional legacy compatibility secret:
- `DBBYTE_API_KEY` — only for reading/deleting older tracks that remain in DBByte; new uploads always go to R2

The bucket is created in the APAC location hint. Cloudflare account eligibility and R2 activation requirements still apply.

## API

All library endpoints except health require a valid Firebase ID token:
- GET `/v1/music` — list the signed-in user's private tracks
- POST `/v1/music` — upload private music to R2
- GET `/v1/music/{name}` — stream the active room track with byte-range support
- DELETE `/v1/music/{name}` — uploader-only deletion
- GET `/v1/community-music` — search public community tracks
- POST `/v1/community-music` — publish a community track directly to R2

New uploads use R2 object metadata for title, artist, contributor, uploader, and visibility. Existing room playback state remains in Firestore under each room's own music state document. Each member's device streams the selected shared audio track locally; this is not Agora music broadcasting. Confirm playback on multiple devices in the same room and confirm another room remains unaffected before calling the feature complete.

Upload only audio you own or have permission to distribute.

## Family covers

Family covers continue to use the existing Workers KV binding and API; this migration does not move or modify those objects.

# Content packs (idea, never built)

### Content packs (future)

`ContentSource` is the seam. A signed pack would add `PackContentSource`:

1. Download only on explicit user action (this needs the `INTERNET` permission, which the app
   does not request today).
2. Pack = zip of `duas.json`, `rawatib.json`, `taxonomy.json`, `audio/*` plus `manifest.json`
   (content version, file SHA-256s) and an Ed25519 signature over the manifest.
3. Verify the signature with a public key compiled into the app, then every file hash, before
   returning bytes. Reject packs whose version is not newer.
4. The importer is unchanged; malformed entries are still rejected.

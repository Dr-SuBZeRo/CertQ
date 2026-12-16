# CertQ Android versionCode Reservation Ledger

- **Status:** Governance record only; no release code has been reserved.
- **Authority:** [OD-013](../decisions/OD-013-versioncode-strategy.md)
- **Machine-readable source (planned):** Repository-root `version.properties`, containing the current `VERSION_NAME` and `VERSION_CODE`.
- **Policy:** One global sequential positive-integer counter across every distribution channel and release track.

## Rules

- Reserve the next integer for each release candidate; never reuse a reservation.
- Cancelled or withdrawn candidates remain recorded and their codes remain burned.
- A build promoted between tracks without changing release identity keeps its code.
- CI verification builds that are not release candidates do not consume codes.
- The same release identity uses the same code on GitHub Releases, Google Play, F-Droid, IzzyOnDroid, Obtainium and the official website.
- If the ledger and authoritative source disagree, stop and reconcile before building or publishing.

## Reservations

No release candidates or production releases have reserved a code yet.

| Reservation date (UTC) | versionName | versionCode | Candidate / tag / commit | Intended channels | Outcome | Notes |
|---|---|---:|---|---|---|---|
| — | — | — | — | — | — | No reservations. |

## Initial Counter

The first release candidate reservation will use `versionCode = 1`, unless a reservation is made before it. Documentation approval alone does not consume code 1.

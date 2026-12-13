# Clash of Clans Import Contract (Draft)

The exact export schema has not yet been committed. Do not invent property names or write a permissive parser based on assumptions.

## Confirmed so far (Phase 0 research, December 2026)
- The in-game export is JSON text copied from `Settings → More Settings → Data Export` (no login, no API token).
- It is a point-in-time snapshot containing levels and counts for buildings, walls, traps, troops, spells, heroes, pets, equipment, builder huts, and helpers, plus remaining upgrade timers for both Home Village and Builder Base.
- Community parsers observe entries shaped like `data` (game data ID), `lvl`, `cnt`, and `timer` (remaining seconds at export), with Builder Base in separate sections.
- The official Supercell API does not expose running builder timers, so the export is the only timer source.
- The schema is undocumented by Supercell and changes with game updates; no version field is guaranteed.

## Observed in a real export fixture (December 2026)
`app/src/test/resources/coc/export_2026_12_v1.json` is a real export from the user with the player tag blanked. It is 10,785 characters and parses as valid JSON.

- Top-level sections observed: `tag`, `timestamp`, `helpers`, `buildings`, `traps`, `decos`, `obstacles`, `units`, `siege_machines`, `heroes`, `spells`, `pets`, `equipment`, `house_parts`, `skins`, `building_variants`, `sceneries`, `boosts`, plus `*2` variants (`buildings2`, `traps2`, `units2`, `heroes2`, ...). The `*2` sections carry Builder Base data, confirming the earlier section-type assumption.
- 327 entry-like objects, 9 with an active `timer`: Home Village buildings, units, one hero and one pet; Builder Base buildings and one hero.
- Fields seen beyond `data`/`lvl`/`cnt`/`timer`: `weapon`, `gear_up`, `types` (nested objects with `modules`), `helper_cooldown`, and `helper_recurrent`. Helper entries have a cooldown, not an upgrade `timer`.
- 184 entries carry `cnt`, and 30 path + `data` pairs repeat with different levels or counts.
- 72 of the 283 distinct `data` IDs in this export still have no row in `CocDataCatalog`: 38 decorations, 31 obstacles, 2 equipment entries, and one Builder Base building (`1000047`).
- Cross-check against independent community mappings: ClashKingAssets static data and the `stokonn/COCwidgt` catalogue both resolve `1000106` (Squad Barracks) and `4000195`–`4000197` (Barch Squad, Giant Wizard Squad, Wall Breaker Squad). They disagree on `1000047` (B.O.B Control Hut vs B.O.T.O's Shack), so it stays unnamed.
- `cnt` semantics are community-documented: a row with `cnt` stands for that many idle copies at the level, while a row with a `timer` is one upgrading instance (ClashClock guide; `coc-tracker` parser). The fixture agrees: none of its 9 timed entries carries `cnt`.

## Still required for verified schema support
- An official or two-source cross-check for the remaining unnamed IDs (cosmetic and equipment entries plus `1000047`).
- A decision on versioning if Supercell changes the shape; parser v1 is the current structural contract.

The fixture removes the "no real export" gap, but the schema is still undocumented by Supercell: keep the export labeled `Experimental` and keep manual timer entry working.

## Import flow
1. User explicitly chooses/pastes an export. The Clash screen accepts pasted JSON or a file chosen through the system document picker (read once, never uploaded).
2. Parser identifies format/version and validates required structure.
3. Parse into a temporary normalized model.
4. Validate village identity and supported fields.
5. Show preview / import summary to the user.
6. Apply transactionally only after confirmation.
7. Keep the previous snapshot if parsing or validation fails.
8. Record importedAt and source label.

## Required normalized concepts
- Village type: HOME_VILLAGE or BUILDER_BASE.
- Active builders / Master Builder, only if export actually provides this.
- Active construction and finish time, only if available.
- Laboratory / Star Laboratory research, only if available.
- Pet House research, associated with Home Village.
- Unknown/unavailable fields remain null or unsupported.

## Snapshot semantics
Export is a point-in-time snapshot. Local countdowns are calculated from stored absolute finish timestamps. Re-import or manually correct after potion use, speedups, or starting new activity.

## Implemented parser contract (Experimental, parser v1)
`data/importer/CocExportParser` is a strict structural parser. It does not assume any top-level section names because none are confirmed:

- Walks the JSON tree and treats an object containing `data`, `lvl`, `cnt`, or `timer` as an entry.
- Requires `data` to be a non-negative integer. `lvl`, `cnt`, and `timer` must be non-negative integers when present; `timer` entries above ten years are rejected.
- Rejects an object that has `timer`/`lvl`/`cnt` but no `data`, malformed JSON, an empty document, excessive depth, documents over 2,000,000 characters, and more than 5000 entries. File import reads at most that character budget before the parser rejects an oversized document.
- Groups entries by their JSON path and keeps only entries with `timer > 0` as active upgrades. Unknown entry fields are reported in the preview, not silently discarded.
- Reads the root `timestamp` (seconds) when present and rejects a non-integer value. Finish times are `timestamp + timer`; without a timestamp the import time is used and confidence drops to low.
- Maps `data` IDs to names and Home Village / Builder Base through `CocDataCatalog`, derived from the MIT-licensed `clash-of-clans-data` 0.19.1 package. Cross-check: the pghant gist had 117 common IDs, 113 identical and 4 name divergences (2 pet IDs swapped, 2 labels); the updated rahulkhatri137 fork had 189 common IDs, all identical. GoblinsFarm data has no `dataId` field, so it cannot confirm IDs. ClashKingAssets static data and the stokonn/COCwidgt catalogue independently confirmed `1000106` and `4000195`–`4000197`. See `docs/THIRD_PARTY_NOTICES.md`.
- Suggests a village per section from the catalog, then from the confirmed section type (`*2` is Builder Base). The user can override; an unknown section still requires an explicit choice. An assignment that would violate a domain invariant (for example a `pets` section assigned to Builder Base) is rejected in the preview with a clear message before any timer is built.
- Derives the category from the section type: `buildings`/`traps`/`heroes` = builder, `units`/`spells`/`siege_machines` = laboratory, `pets` = Pet House, Builder Base structures = Master Builder, Builder Base units = Star Laboratory. Unknown sections stay `OTHER`.
- Confidence is medium when both the catalog row and the export timestamp are known, otherwise low. Source is `coc-export`.
- Retains `cnt` on the parsed entry but does not expand it into multiple timers: the community-documented meaning is idle copies at that level, and a timed row is one upgrading instance.
- Re-import replaces existing `coc-export` rows in one Room transaction. Manual timers are kept, but a correction made to an imported row is replaced by the next import. A parse or insert failure leaves the previous rows intact.

Still unverified: the official schema and the unnamed cosmetic/equipment IDs. The catalog is community-derived, not an official Supercell schema. A real export fixture now backs the parser tests (`export_2026_12_v1.json`).

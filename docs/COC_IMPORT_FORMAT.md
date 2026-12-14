# Clash of Clans Import Contract (Draft)

Parser v1 is **Experimental**. It supports the structure observed in a sanitized snapshot. Supercell has published no versioned schema for this export.

## Confirmed so far (Phase 0 research, December 2026)
- The in-game export is JSON text copied from `Settings → More Settings → Data Export` (no login, no API token).
- It is a point-in-time snapshot containing levels and counts for buildings, walls, traps, troops, spells, heroes, pets, equipment, builder huts, and helpers, plus remaining upgrade timers for both Home Village and Builder Base.
- Community parsers observe entries shaped like `data` (game data ID), `lvl`, `cnt`, and `timer` (remaining seconds at export), with Builder Base in separate sections.
- The official Supercell API does not expose running builder timers, so the export is the only timer source.
- The schema is undocumented by Supercell and changes with game updates; no version field is guaranteed.

## Observed in a real export fixture (December 2026)
`app/src/test/resources/coc/export_2026_12_v1.json` is a real export with the player tag blanked and `timestamp` set to `1797174493` (Unix seconds).

- The snapshot contains `tag`, `timestamp`, `helpers`, `buildings`, `traps`, `decos`, `obstacles`, `units`, `siege_machines`, `heroes`, `spells`, `pets`, `equipment`, `house_parts`, `skins`, `building_variants`, `sceneries`, `emotes` and `boosts`. Builder Base sections use the `2` suffix, including `buildings2`, `traps2`, `units2` and `heroes2`.
- Parser v1 sees 327 entries. All 9 positive `timer` rows have catalog names. Home Village has 4 buildings, 1 unit, 1 hero and 1 pet. Builder Base has 1 building and 1 hero. The other 318 rows produce no timers.
- Fields seen beyond `data`/`lvl`/`cnt`/`timer`: `weapon`, `gear_up`, `types` (nested objects with `modules`), `helper_cooldown`, and `helper_recurrent`. Helper entries have a cooldown, not an upgrade `timer`.
- 184 rows carry `cnt`, including 71 with a count above one. None has a `timer`. Among the 30 repeated path and `data` pairs, `buildings` ID `1000015` has both a level 5 row with `cnt: 3` and a separate level 5 row with `timer: 370808`. Only the latter creates a timer.
- Community sources (ClashClock guide and `coc-tracker` parser) describe `cnt` as idle copies at that level. The fixture is consistent with this interpretation. A positive `timer` and `cnt` together are covered by a synthetic regression test only. Parser v1 retains the count and creates one timer for that row.

## Catalog coverage
- Of the 283 distinct `data` IDs in parser v1 entries, **72 remain unnamed**. These comprise 38 decorations, 31 obstacles (10 in `obstacles` and 21 in `obstacles2`), 2 equipment IDs (`90000062`, `90000063`) and 1 building in `buildings2` (`1000047`). All are untimed in this snapshot.
- A recursive count of every `data` field gives 295 distinct IDs, 81 unnamed. The additional 12 are inside `buildings[].types` and its `modules` arrays. The catalog covers the 3 type IDs. The 9 module IDs (`102000033` through `102000041`) are unnamed. Parser v1 stops at the enclosing building entry and reports `types` as an extra field.
- Cross-check against independent community mappings: ClashKingAssets static data and the `stokonn/COCwidgt` catalogue both resolve `1000106` (Squad Barracks) and `4000195`–`4000197` (Barch Squad, Giant Wizard Squad, Wall Breaker Squad). They disagree on `1000047` (B.O.B Control Hut vs B.O.T.O's Shack), so it stays unnamed.

## Still required for verified schema support
- Official evidence or agreement between independent sources for the unnamed IDs, including the disputed building name. The fixture establishes its section only.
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
`data/importer/CocExportParser` discovers entries structurally. Section names inform village and category suggestions after parsing.

- Walks the JSON tree and treats an object containing `data`, `lvl`, `cnt`, or `timer` as an entry.
- Requires `data` to be a non-negative integer. `lvl`, `cnt`, and `timer` must be non-negative integers when present; `timer` entries above ten years are rejected.
- Rejects an object that has `timer`/`lvl`/`cnt` but no `data`, malformed JSON, an empty document, excessive depth, documents over 2,000,000 characters, and more than 5000 entries. File import reads at most that character budget before the parser rejects an oversized document.
- Groups entries by their JSON path and keeps only entries with `timer > 0` as active upgrades. Unknown entry fields are reported in the preview, not silently discarded.
- Reads the root `timestamp` (seconds) when present and rejects a non-integer value. Finish times are `timestamp + timer`; without a timestamp the import time is used and confidence drops to low.
- Maps `data` IDs to names and Home Village / Builder Base through `CocDataCatalog`, derived from the MIT-licensed `clash-of-clans-data` 0.19.1 package. Cross-check: the pghant gist had 117 common IDs, 113 identical and 4 name divergences (2 pet IDs swapped, 2 labels); the updated rahulkhatri137 fork had 189 common IDs, all identical. GoblinsFarm data has no `dataId` field, so it cannot confirm IDs. ClashKingAssets static data and the stokonn/COCwidgt catalogue independently confirmed `1000106` and `4000195`–`4000197`. See `docs/THIRD_PARTY_NOTICES.md`.
- A section gets a village suggestion when its known IDs agree. With no known IDs, a `2` suffix suggests Builder Base and a recognized Home Village section suggests Home Village. Conflicting catalog villages or an unresolved section require a choice. The preview rejects a Builder Base assignment for `pets`.
- In Home Village, `buildings`, `traps` and `heroes` map to builders, `units`, `spells` and `siege_machines` to the Laboratory, and `pets` to the Pet House. Other Home Village sections use `OTHER`. For Builder Base, names starting with `units` map to the Star Laboratory. Other accepted named sections default to Master Builder. These defaults do not verify an unknown ID's identity.
- An unknown timed ID keeps the label `Data #<id>` and low confidence even with an export timestamp. Known IDs with a timestamp get medium confidence. Repeated timed IDs in one section receive occurrence suffixes such as `(1)` and `(2)`.
- A parse failure produces no preview to apply. A confirmed import replaces all `coc-export` rows in one Room transaction, including any manual corrections to those rows. A confirmed snapshot with no active timers clears the imported rows. Separate manual timers survive. If an insert conflicts with a manual timer's village, category and item name, Room rolls back the deletion and any earlier inserts in that transaction.

# Clash of Clans Import Contract (Draft)

The exact export schema has not yet been committed. Do not invent property names or write a permissive parser based on assumptions.

## Confirmed so far (Phase 0 research, December 2026)
- The in-game export is JSON text copied from `Settings → More Settings → Data Export` (no login, no API token).
- It is a point-in-time snapshot containing levels and counts for buildings, walls, traps, troops, spells, heroes, pets, equipment, builder huts, and helpers, plus remaining upgrade timers for both Home Village and Builder Base.
- Community parsers observe entries shaped like `data` (game data ID), `lvl`, `cnt`, and `timer` (remaining seconds at export), with Builder Base in separate sections.
- The official Supercell API does not expose running builder timers, so the export is the only timer source.
- The schema is undocumented by Supercell and changes with game updates; no version field is guaranteed.

## Still required before writing a parser
- A real, sanitized export fixture from the user (both villages, with at least one active upgrade, laboratory research, and a pet upgrade).
- Field mapping of `data` IDs to building/troop/pet names from a verified source.
- Decision on how to version and validate the format, and how to reject unknown-but-plausible shapes.

Until those exist, treat the export as `Experimental` and keep manual timer entry working.

## Import flow
1. User explicitly chooses/pastes an export.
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

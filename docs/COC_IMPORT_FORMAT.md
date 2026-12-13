# Clash of Clans Import Contract (Draft)

The exact export schema has not yet been committed. Do not invent property names or write a permissive parser based on assumptions.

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

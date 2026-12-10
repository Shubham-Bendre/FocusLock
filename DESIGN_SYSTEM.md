# FocusLock visual refresh

The existing Phase 5 functionality and navigation are retained. This refresh changes presentation only.

## Visual language
- Warm ivory canvas: `#F3F0E8`
- Soft stone surfaces: `#E9E5DA`
- Charcoal primary text: `#252820`
- Muted grey secondary text: `#74766D`
- Sage accent: `#75836D`
- Restriction/error accent: muted terracotta
- Square corners and thin stone dividers; no pill or rounded-card treatment.
- Analytics rows sit directly on the page canvas; usage is represented by horizontal progress tracks rather than white cards.

## Scope
Auth, Personal, Parent, Child, Study Mode, and restriction screens share the warm neutral palette. Existing business logic, Firebase collections, and workflows are unchanged.

## Verification
This is a source-level visual refresh. Run Gradle sync/build and test on both Parent and Child devices before treating the package as release-ready.

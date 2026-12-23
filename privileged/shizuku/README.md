# privileged:shizuku (future boundary — not used in Phase 1)

This module is an empty integration boundary reserved for a possible future,
optional Shizuku-based privileged provider.

Phase 1 guarantees:

- The app **does not depend on this module** (`:app` has no edge to it).
- No Shizuku library, AAR or API is present anywhere in the build.
- Every Phase 1 feature works with Shizuku absent, using only normal
  Android APIs that require no permissions.

If a future phase implements privileged collection here, it must stay
behind the domain repository interfaces (`domain` module) so the
non-privileged collectors remain the default and the app stays fully
functional without Shizuku.

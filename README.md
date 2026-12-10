# EVERCORE Spectator — Development Preview

Version 0.5.0-lab. Independent optional module for Project Zomboid Build 42. **Not a playable spectator mod yet.**

## Implemented
Server-side one-life state model (168 hours), target selection excluding administrators, separate authorized admin-observation sessions that do not mutate a life, world snapshot model, optional Viewpoint mode API adapter, isolated instrumentation diagnostics, and Lua main-menu installation notice.

The Workshop preview includes a small Java bootstrap for ZombieBuddy. It never executes a downloaded JAR. Runtime staging requires an exact SHA-256 digest embedded in a reviewed build; this version has no pinned live runtime and refuses downloads. The normal ZombieBuddy approval process remains unchanged. The UI can open the project's Releases page.

## Remaining
Actual native bodyless multiplayer connection, independent chunk streaming, native isometric and Viewpoint rendering, authoritative permission integration, administrator UI switching in-game, and full multiplayer testing. Do not deploy to a production game or server. No ghost fallback, no free camera, no additional admin rights.

## Tests and updates
Run standalone Java core tests with JDK 17+. Game and Viewpoint integration checks require locally installed archives, not redistributed here. All fixture identities are synthetic. Test builds are disabled for automatic installation. No runtime release is ready. Steam Workshop package is private/unpublished until acceptance testing.

No player data, credentials, server saves, original game binaries or third-party Viewpoint binaries included.

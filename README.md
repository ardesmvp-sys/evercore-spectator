# EVERCORE Spectator — Development Preview

Independent spectator module for Project Zomboid Build 42, developed for the EVERCORE ecosystem. This is a laboratory release (0.4.0-lab), **not a playable spectator mod**.

## Implemented
Server-side one-life state model, seven-day cooldown, allowed target selection, administrator exclusion, isolated Java-agent instrumentation tests, world snapshot model, optional Viewpoint mode adapter and an inert Lua interface component.

## Not implemented yet
Native bodyless multiplayer connection, independent chunk streaming, live camera rendering (isometric and Viewpoint), actual server permission integration. Do not deploy to a production game/server. No hidden physical character, no free camera, no administrative privileges.

## Tests
Run the standalone Java core tests with JDK 17 or newer. The game and Viewpoint integration checks require locally installed, compatible archives; they are not redistributed. The source does not include player data, server saves, credentials or proprietary game assets. Test identifiers are synthetic.

## Updates
Steam Workshop will distribute the Lua mod after publication. GitHub Releases will hold versioned Java components and SHA-256 manifests. Lab releases require explicit manual installation in a separate test environment. No automatic executable updates until authenticity/signature and compatibility verification are implemented.

# EVERCORE Spectator — 0.6.0-lab

Separate Java Engine and Steam Workshop UI. **Diagnostic build only, not a playable spectator.**

[Download the Java Engine diagnostic JAR](https://github.com/ardesmvp-sys/evercore-spectator/raw/refs/heads/main/downloads/EVERCORE-SpectatorEngine-0.6.0-lab.jar)

The standalone Engine has a manifest main class and a premain agent; separate server/client entrypoints. The server entrypoint actually boots B42 only on the closed lab instance with dedicated cache and loopback. The client entrypoint verifies linkage of five native game classes without starting gameplay. The agent observes class loads; it does not modify native bytecode. The original game/PZO/Viewpoint binaries are not included. No ZombieBuddy dependency for the Workshop UI.

The module still requires native bodyless connection, server authorization/streaming, camera rendering for both viewpoints, admin UI integration and a verified installer. Do not deploy on production servers. Auto-install disabled. No GitHub Release published; the diagnostic JAR is a direct repository asset.

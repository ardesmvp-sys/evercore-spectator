# v0.6.1-lab

- Added singleplayer debug-only local self-camera test. Ctrl+Shift+F8 or context menu. Existing player remains alive and physically present. Uses Viewpoint's public mode APIs if available; restores movement and requests original camera on exit.
- 168-hour timer is a preview, not persisted; no networking or true bodyless spectator. No full multiplayer parity. Native rendering not tested.
- 19 fixture checks and four Lua compiler checks passed. Engine artifact unchanged at 0.6.0-lab. No auto-install or production deployment.

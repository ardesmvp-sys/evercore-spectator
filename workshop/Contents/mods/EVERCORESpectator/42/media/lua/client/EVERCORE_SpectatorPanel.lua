-- Development-only presentation component, not attached to any gameplay event.
require "ISUI/ISPanel"
require "EVERCORE_SpectatorState"

EVERCORE_SpectatorPanel = ISPanel:derive("EVERCORE_SpectatorPanel")

function EVERCORE_SpectatorPanel:new(x, y, width, height)
    local o = ISPanel.new(self, x, y, width, height)
    o.backgroundColor = {r=0.06, g=0.07, b=0.08, a=0.96}
    o.borderColor = {r=0.25, g=0.27, b=0.30, a=1}
    o.snapshot = nil
    return o
end

function EVERCORE_SpectatorPanel:setSnapshot(input)
    self.snapshot = EVERCORE_SpectatorState.validate(input)
end

function EVERCORE_SpectatorPanel:render()
    ISPanel.render(self)
    local cx = self.width / 2
    self:drawTextCentre("LIMBO / DEVELOPMENT PREVIEW", cx, 12, 0.95, 0.40, 0.46, 1, UIFont.Medium)
    if not self.snapshot then
        self:drawTextCentre("Spectator unavailable", cx, 43, 0.85, 0.85, 0.86, 1, UIFont.Small)
        return
    end
    local s = self.snapshot
    self:drawTextCentre("YOU DIED", cx, 44, 0.95, 0.40, 0.46, 1, UIFont.Large)
    self:drawTextCentre(EVERCORE_SpectatorState.formatTime(s.remainingMillis), cx, 78, 1, 1, 1, 1, UIFont.Large)
    self:drawTextCentre(s.targetName or "No eligible target", cx, 118, 0.82, 0.84, 0.86, 1, UIFont.Medium)
    self:drawTextCentre(s.perspective, cx, 146, 0.65, 0.67, 0.72, 1, UIFont.Small)
end
-- No auto-open, no respawn override, no key bindings until native integration is tested.

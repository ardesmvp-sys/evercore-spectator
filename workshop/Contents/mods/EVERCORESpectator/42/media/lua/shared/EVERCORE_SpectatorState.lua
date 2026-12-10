-- Pure, read-only UI model. No network actions and no player mutations.
EVERCORE_SpectatorState = {}
local M = EVERCORE_SpectatorState

function M.formatTime(milliseconds)
    local n = tonumber(milliseconds)
    if not n or n ~= n or n < 0 or n > 604800000 then return "--:--:--:--" end
    local sec = math.ceil(n / 1000)
    local days = math.floor(sec / 86400)
    local hours = math.floor(sec / 3600) % 24
    local mins = math.floor(sec / 60) % 60
    return string.format("%02d:%02d:%02d:%02d", days, hours, mins, sec % 60)
end

function M.validate(input)
    if type(input) ~= "table" then return nil end
    if input.mode ~= "LIMBO" or input.confirmed ~= true then return nil end
    local n = tonumber(input.remainingMillis)
    if not n or n ~= n or n <= 0 or n > 604800000 then return nil end
    if input.perspective ~= "ISOMETRIC" and input.perspective ~= "FIRST_PERSON" then return nil end
    local name = input.targetName
    if name ~= nil and (type(name) ~= "string" or #name > 100 or name:find("[%c]")) then return nil end
    return {remainingMillis=n, perspective=input.perspective, targetName=name}
end

return M

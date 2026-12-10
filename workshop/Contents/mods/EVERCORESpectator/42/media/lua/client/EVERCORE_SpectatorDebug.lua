-- Local debug camera test. No network, death, spawn, save or permission changes.
require "ISUI/ISPanel"
require "ISUI/ISButton"
require "EVERCORE_SpectatorState"

local LOG="[EVERCORE Spectator Debug] "
local session=nil
local restoring=nil
local panel=nil
local worldReady=false
local status="Normal mode"
local nextCheck=0
local toggle
local ensurePanel
local DebugPanel=ISPanel:derive("EVERCORE_SpectatorDebugPanel")
local function allowed()
    local core=getCore()
    return worldReady and core and core:getDebug() and not isClient() and not isServer()
end
local function player()
    if not allowed() then return nil end
    local p=getSpecificPlayer(0)
    if not p or p:isDead() then return nil end
    return p
end
local function now() return getTimestampMs() end
local function vp()
    return Viewpoint and Viewpoint.View and Viewpoint.Addons
        and Viewpoint.View.cycle and Viewpoint.View.next and Viewpoint.Addons.viewState
end
local function actualMode()
    if not vp() then return "ISOMETRIC" end
    local ok,s=pcall(Viewpoint.Addons.viewState)
    if not ok or not s or not s.mode then return "UNKNOWN" end
    local v=string.upper(tostring(s.mode))
    if v=="FIRST" or v=="FIRST_PERSON" then return "FIRST_PERSON" end
    if v=="THIRD" or v=="THIRD_PERSON" then return "THIRD_PERSON" end
    if v=="ISOMETRIC" then return v end
    return "UNKNOWN"
end
local function targetMode(mode)
    if mode=="ISOMETRIC" or mode=="FIRST_PERSON" or mode=="THIRD_PERSON" then
        return {wanted=mode,attempts=0,deadline=now()+12000,nextAt=0,waiting=nil}
    end
end
local function advance(req)
    if not req then return nil,"No request" end
    if not allowed() then return nil,"Debug unavailable" end
    local current=actualMode()
    if current==req.wanted then return nil,"Camera confirmed: "..current end
    local t=now()
    if t>=req.deadline then return nil,"Camera transition not confirmed" end
    if not vp() then return nil,"Viewpoint not loaded" end
    if current=="UNKNOWN" then return req,"Waiting for Viewpoint state" end
    -- Wait until Viewpoint reports the transition. Do not send repeated cycles per tick.
    if req.waiting and current==req.waiting then return req,"Waiting for camera transition" end
    if t<req.nextAt then return req,"Waiting for camera transition" end
    if req.attempts>=3 then return nil,"Camera transition not confirmed" end
    local ok,err=pcall(Viewpoint.View.cycle)
    if not ok then return nil,"Viewpoint error: "..tostring(err) end
    req.attempts=req.attempts+1
    req.waiting=current
    req.nextAt=t+500
    return req,"Requested camera: "..req.wanted
end
local function close(restore)
    local s=session
    session=nil
    status="Normal mode"
    if s and s.player then
        -- Undo only the movement flag we actually changed.
        if s.changedMovement then
            local ok,err=pcall(function()
                if s.player:isBlockMovement() then s.player:setBlockMovement(false) end
            end)
            if not ok then print(LOG.."movement restore error: "..tostring(err)) end
        end
        if restore and player()==s.player and s.changedCamera then restoring=targetMode(s.initialMode) end
    end
    print(LOG.."session closed")
end
local function request(mode)
    if not session or player()~=session.player then close(false);return end
    if mode=="FIRST_PERSON" and not vp() then session.status="Viewpoint not installed";return end
    if actualMode()==mode then session.status="Camera confirmed: "..mode;return end
    session.changedCamera=true
    session.request=targetMode(mode)
    session.status="Requesting "..mode
end
local function start()
    local p=player()
    if not p or session or restoring then return end
    -- Existing local character remains in the world. This is a camera/UI preview.
    local initial=actualMode()
    if initial=="UNKNOWN" then status="Viewpoint state not ready; retry";print(LOG..status);return end
    local wasBlocked=p:isBlockMovement()
    session={player=p,started=now(),initialMode=initial,changedMovement=false,changedCamera=false,status="Local camera: "..initial}
    if not wasBlocked then p:setBlockMovement(true);session.changedMovement=true end
    print(LOG.."session opened; existing player; local only; camera="..initial)
end
function DebugPanel:createChildren()
    ISPanel.createChildren(self)
    local function add(label,x,y,w,fn)
        local b=ISButton:new(x,y,w,30,label,self,fn)
        b:initialise();b:setWantMouseEvents(true);self:addChild(b);return b
    end
    self.switch=add("ENTER SPECTATOR",12,64,436,function() toggle() end)
    self.iso=add("Isometric",12,142,140,function() if session then request("ISOMETRIC") end end)
    self.first=add("Viewpoint",160,142,140,function() if session then request("FIRST_PERSON") end end)
    self.reset=add("Reset timer",308,142,140,function() if session then session.started=now() end end)
    add("Copy diagnostic",12,180,436,function()
        if session and Clipboard and Clipboard.setClipboard then
            Clipboard.setClipboard(LOG.."mode="..actualMode().."; local self; native MP not tested")
            session.status="Diagnostic copied"
        end
    end)
end
function DebugPanel:render()
    ISPanel.render(self)
    local s=session
    local x=self.width/2
    self.switch:setTitle(s and "RETURN TO NORMAL" or "ENTER SPECTATOR")
    self.switch:setEnable(restoring==nil)
    self.iso:setEnable(s~=nil)
    self.first:setEnable(s~=nil and not not vp())
    self.reset:setEnable(s~=nil)
    self:drawTextCentre("SPECTATOR / SINGLEPLAYER DEBUG",x,10,0.96,0.44,0.50,1,UIFont.Medium)
    self:drawTextCentre(s and ("SPECTATOR | "..actualMode()) or "NORMAL MODE",x,36,1,1,1,1,UIFont.Small)
    local message=s and ("LIMBO PREVIEW "..EVERCORE_SpectatorState.formatTime(math.max(0,604800000-(now()-s.started)))) or "Local camera test - no actual death"
    self:drawTextCentre(message,x,101,0.74,0.76,0.80,1,UIFont.Small)
    self:drawTextCentre(s and s.status or status,x,119,0.85,0.85,0.88,1,UIFont.Small)
end
local function removePanel()
    if panel then panel:setVisible(false);panel:removeFromUIManager();panel=nil end
end
ensurePanel=function()
    if not player() then return end
    if panel then return end
    if now()<nextCheck then return end
    nextCheck=now()+1000
    local candidate
    local ok,err=pcall(function()
        local core=getCore();local w,h=460,224
        candidate=DebugPanel:new(math.max(8,core:getScreenWidth()-w-18),math.max(8,math.floor(core:getScreenHeight()*0.22)),w,h)
        candidate.backgroundColor={r=0.06,g=0.07,b=0.09,a=0.96}
        candidate.borderColor={r=0.38,g=0.39,b=0.43,a=1}
        candidate:initialise();candidate:setWantMouseEvents(true)
        candidate:addToUIManager();candidate:setAlwaysOnTop(true);candidate:setVisible(true);candidate:bringToTop()
        panel=candidate;print(LOG.."persistent toggle panel created (0.6.2-lab)")
    end)
    if not ok then
        if candidate then pcall(function()candidate:removeFromUIManager()end)end
        print(LOG.."panel error: "..tostring(err))
    end
end
local function tick()
    if not player() then
        if session then close(false) end
        restoring=nil;removePanel();return
    end
    ensurePanel()
    if restoring then
        local status;restoring,status=advance(restoring)
        if not restoring then print(LOG..status) end
    end
    if not session then return end
    if player()~=session.player then close(false);return end
    if session.request then
        session.request,session.status=advance(session.request)
        if not session.request then print(LOG..session.status) end
    end
end
toggle=function()
    if session then close(true);return end
    if not allowed() then return end
    local ok,err=pcall(start)
    if not ok then close(false);status="Start error: "..tostring(err);print(LOG..status) end
end
local function key(key)
    if key~=Keyboard.KEY_F8 then return end
    if not (Keyboard.isKeyDown(Keyboard.KEY_LCONTROL) or Keyboard.isKeyDown(Keyboard.KEY_RCONTROL)) then return end
    if not (Keyboard.isKeyDown(Keyboard.KEY_LSHIFT) or Keyboard.isKeyDown(Keyboard.KEY_RSHIFT)) then return end
    toggle()
end
local function context(playerNum,context,worldobjects,test)
    if test or playerNum~=0 or not player() then return end
    context:addOption(session and "EVERCORE Spectator Debug: exit" or "EVERCORE Spectator Debug: start",nil,toggle)
end
local function ready(source)
    worldReady=true;nextCheck=0
    print(LOG.."world ready: "..source)
    ensurePanel()
end
local function reset()
    if session then close(false) end
    restoring=nil;removePanel();worldReady=false;nextCheck=0
end
Events.OnCreatePlayer.Add(function(index) if index==0 then ready("OnCreatePlayer") end end)
Events.OnGameStart.Add(function() ready("OnGameStart") end)
Events.OnTick.Add(tick)
-- Also service the panel when time is paused; lifecycle still requires a local player.
if Events.OnTickEvenPaused then Events.OnTickEvenPaused.Add(tick) end
Events.OnKeyPressed.Add(key)
Events.OnFillWorldObjectContextMenu.Add(context)
Events.OnPlayerDeath.Add(reset)
Events.OnMainMenuEnter.Add(reset)
Events.OnResetLua.Add(reset)
Events.OnDisconnect.Add(reset)
print(LOG.."persistent debug module loaded (0.6.2-lab)")

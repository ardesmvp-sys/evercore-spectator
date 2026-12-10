-- Local debug camera test. No network, death, spawn, save or permission changes.
require "ISUI/ISPanel"
require "ISUI/ISButton"
require "EVERCORE_SpectatorState"

local LOG="[EVERCORE Spectator Debug] "
local session=nil
local restoring=nil
local panel=nil
local DebugPanel=ISPanel:derive("EVERCORE_SpectatorDebugPanel")
local function allowed()
    return isDebugEnabled() and not isClient() and not isServer() and isIngameState()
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
    if panel then panel:setVisible(false);panel:removeFromUIManager();panel=nil end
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
    if initial=="UNKNOWN" then print(LOG.."Viewpoint state not ready");return end
    local wasBlocked=p:isBlockMovement()
    session={player=p,started=now(),initialMode=initial,changedMovement=false,changedCamera=false,status="Local camera: "..initial}
    if not wasBlocked then p:setBlockMovement(true);session.changedMovement=true end
    local core=getCore()
    local width,height=460,224
    panel=DebugPanel:new(math.max(8,core:getScreenWidth()-width-18),math.max(8,math.floor(core:getScreenHeight()*0.22)),width,height)
    panel.backgroundColor={r=0.06,g=0.07,b=0.09,a=0.96}
    panel.borderColor={r=0.38,g=0.39,b=0.43,a=1}
    panel:initialise()
    panel:setWantMouseEvents(true)
    panel:addToUIManager()
    if panel.setAlwaysOnTop then panel:setAlwaysOnTop(true) end
    panel:setVisible(true);panel:bringToTop()
    print(LOG.."session opened; existing player; local only; camera="..initial)
end
function DebugPanel:createChildren()
    ISPanel.createChildren(self)
    local function add(label,x,y,w,fn)
        local b=ISButton:new(x,y,w,30,label,self,fn)
        b:initialise();b:setWantMouseEvents(true);self:addChild(b);return b
    end
    add("Isometric",12,142,140,function() request("ISOMETRIC") end)
    self.first=add("Viewpoint",160,142,140,function() request("FIRST_PERSON") end)
    add("Exit",308,142,140,function() close(true) end)
    add("Reset timer preview",12,180,216,function()
        if session then session.started=now();session.status="Preview timer reset" end
    end)
    add("Copy diagnostic",236,180,212,function()
        if session and Clipboard and Clipboard.setClipboard then
            Clipboard.setClipboard(LOG.."mode="..actualMode().."; local self; native MP not tested")
            session.status="Diagnostic copied"
        end
    end)
end
function DebugPanel:render()
    ISPanel.render(self)
    local s=session
    if not s then return end
    local x=self.width/2
    self:drawTextCentre("SPECTATOR / SINGLEPLAYER DEBUG",x,10,0.96,0.44,0.50,1,UIFont.Medium)
    self:drawTextCentre("Target: your own character | "..actualMode(),x,38,1,1,1,1,UIFont.Small)
    local rem=math.max(0,604800000-(now()-s.started))
    self:drawTextCentre(EVERCORE_SpectatorState.formatTime(rem),x,62,1,1,1,1,UIFont.Large)
    self:drawTextCentre("Timer preview - no real death or cooldown",x,96,0.74,0.76,0.80,1,UIFont.Small)
    self:drawTextCentre(s.status,x,117,0.85,0.85,0.88,1,UIFont.Small)
    if self.first then self.first:setEnable(vp()~=nil and vp()~=false) end
end
local function tick()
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
local function toggle()
    if session then close(true);return end
    if not allowed() then return end
    local ok,err=pcall(start)
    if not ok then close(false);print(LOG.."start error: "..tostring(err)) end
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
Events.OnTick.Add(tick)
Events.OnKeyPressed.Add(key)
Events.OnFillWorldObjectContextMenu.Add(context)
Events.OnPlayerDeath.Add(function() if session then close(false) end end)
Events.OnMainMenuEnter.Add(function() if session then close(false) end;restoring=nil end)
Events.OnResetLua.Add(function() if session then close(false) end;restoring=nil end)
Events.OnDisconnect.Add(function() if session then close(false) end;restoring=nil end)
print(LOG.."debug module loaded; requires debug singleplayer")

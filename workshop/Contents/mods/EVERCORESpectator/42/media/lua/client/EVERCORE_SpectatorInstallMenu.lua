-- 0.6.0-lab: independent root UI, direct engine download and clipboard fallback.
require "ISUI/ISPanel"
require "ISUI/ISButton"
local ROOT = "https://github.com/ardesmvp-sys/evercore-spectator"
local DOWNLOAD = ROOT.."/raw/refs/heads/main/downloads/EVERCORE-SpectatorEngine-0.6.0-lab.jar"
local LOG = "[EVERCORE Spectator] "
local owner, notice, dismissed
local attempts, cooldown = 0, 0
local InstallPanel = ISPanel:derive("EVERCORE_SpectatorInstallPanel")
local function launch(url)
    print(LOG.."open "..url)
    if type(isSteamOverlayEnabled)=="function" and isSteamOverlayEnabled() and type(activateSteamOverlayToWebPage)=="function" then
        local ok=pcall(activateSteamOverlayToWebPage,url)
        if ok then return end
    end
    openUrl(url)
end
function InstallPanel:createChildren()
    ISPanel.createChildren(self)
    local inner=self.width-32
    local widths={math.floor(inner*0.40),math.floor(inner*0.23),math.floor(inner*0.19)}
    widths[4]=inner-widths[1]-widths[2]-widths[3]-18
    local x=16
    local function add(label,w,fn)
        local b=ISButton:new(x,self.height-48,w,34,label,self,fn)
        b:initialise()
        b:setWantMouseEvents(true)
        self:addChild(b)
        x=x+w+6
    end
    add("Download Engine (lab)",widths[1],function() launch(DOWNLOAD) end)
    add("Copy link",widths[2],function(p)
        if Clipboard and Clipboard.setClipboard then
            Clipboard.setClipboard(DOWNLOAD);p.status="Download link copied."
            print(LOG.."download URL copied")
        else p.status="Clipboard unavailable";end
    end)
    add("GitHub",widths[3],function() launch(ROOT) end)
    add("Close",widths[4],function(p) dismissed=true;p:setVisible(false) end)
end
function InstallPanel:render()
    ISPanel.render(self)
    local x=self.width/2
    self:drawTextCentre("EVERCORE SPECTATOR",x,16,0.96,0.43,0.50,1,UIFont.Large)
    self:drawTextCentre("Separate Java Engine - 0.6.0-lab",x,54,1,1,1,1,UIFont.Medium)
    self:drawTextCentre("Diagnostic build only. Native spectator is not ready.",x,88,0.85,0.85,0.85,1,UIFont.Small)
    self:drawTextCentre("Download the engine or copy the direct link.",x,114,0.70,0.80,1,1,UIFont.Small)
    self:drawTextCentre(self.status or "No automatic installation in this build.",x,145,0.85,0.85,0.85,1,UIFont.Small)
end
local function detach()
    if notice then pcall(function() notice:setVisible(false);notice:removeFromUIManager() end) end
    notice=nil
end
local function reset(reason)
    detach();owner,dismissed=nil,false;attempts,cooldown=0,0
    print(LOG.."menu check armed: "..tostring(reason))
end
local function ensureNotice()
    if type(isIngameState)=="function" and isIngameState() then detach();return end
    local screen=MainScreen and MainScreen.instance
    if not screen or screen.inGame then detach();return end
    if not screen.javaObject or not screen.bottomPanel then return end
    if owner~=screen then detach();owner=screen;dismissed=false;attempts,cooldown=0,0 end
    local visible=screen:isVisible() and screen.bottomPanel:isVisible()
    if notice then notice:setVisible(visible and not dismissed);return end
    if dismissed or not visible or attempts>=3 then return end
    if cooldown>0 then cooldown=cooldown-1;return end
    local candidate
    local ok,err=pcall(function()
        local w=math.min(720,screen:getWidth()-24);local h=218
        if w<620 or screen:getHeight()<h+24 then return end
        candidate=InstallPanel:new(math.floor((screen:getWidth()-w)/2),math.floor((screen:getHeight()-h)/2),w,h)
        candidate.backgroundColor={r=0.07,g=0.08,b=0.10,a=0.97}
        candidate.borderColor={r=0.35,g=0.35,b=0.40,a=1}
        candidate:initialise();candidate:setWantMouseEvents(true)
        candidate:addToUIManager()
        if candidate.setAlwaysOnTop then candidate:setAlwaysOnTop(true) end
        candidate:setVisible(true);candidate:bringToTop();notice=candidate
        print(LOG.."installation notice attached (0.6.0-lab)")
    end)
    if not ok then
        if candidate then pcall(function() candidate:removeFromUIManager() end) end
        attempts=attempts+1;cooldown=60
        print(LOG.."notice error: "..tostring(err))
    end
end
Events.OnMainMenuEnter.Add(function() reset("OnMainMenuEnter") end)
Events.OnResetLua.Add(function(reason) reset("OnResetLua:"..tostring(reason)) end)
Events.OnPostUIDraw.Add(ensureNotice)
print(LOG.."installation menu script loaded (0.6.0-lab)")

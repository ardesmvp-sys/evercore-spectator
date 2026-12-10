-- 0.5.1-lab: defer until the actual main-menu UI exists, including mod reload.
require "ISUI/ISPanel"
require "ISUI/ISButton"
local RELEASES = "https://github.com/ardesmvp-sys/evercore-spectator/releases"
local LOG = "[EVERCORE Spectator] "
local owner, notice, dismissed
local attempts, cooldown = 0, 0
local InstallPanel = ISPanel:derive("EVERCORE_SpectatorInstallPanel")
function InstallPanel:createChildren()
    ISPanel.createChildren(self)
    local button = ISButton:new(16,self.height-46, self.width-122,32,"GitHub Releases / Updates",self,function()
        print(LOG.."opening "..RELEASES)
        openUrl(RELEASES)
    end)
    button:initialise(); self:addChild(button)
    local close = ISButton:new(self.width-98,self.height-46,82,32,"Close",self,function(p)
        dismissed=true
        p:setVisible(false)
    end)
    close:initialise();self:addChild(close)
end
function InstallPanel:render()
    ISPanel.render(self)
    local x=self.width/2
    self:drawTextCentre("EVERCORE SPECTATOR",x,16,0.96,0.43,0.50,1,UIFont.Large)
    self:drawTextCentre("Java runtime required",x,54,1,1,1,1,UIFont.Medium)
    self:drawTextCentre("Development preview - gameplay not available",x,84,0.85,0.85,0.85,1,UIFont.Small)
    self:drawTextCentre(RELEASES,x,112,0.70,0.80,1,1,UIFont.Small)
    self:drawTextCentre("Check releases for the verified Java component.",x,137,0.85,0.85,0.85,1,UIFont.Small)
end
local function reset(reason)
    if owner and notice then
        pcall(function() owner:removeChild(notice) end)
    end
    owner,notice,dismissed=nil,nil,false
    attempts,cooldown=0,0
    print(LOG.."menu check armed: "..tostring(reason))
end
local function ensureNotice()
    if type(isIngameState)=="function" and isIngameState() then return end
    local screen=MainScreen and MainScreen.instance
    if not screen or screen.inGame then return end
    if not screen.javaObject or not screen.bottomPanel then return end
    if owner~=screen then
        owner,notice,dismissed=screen,nil,false
        attempts,cooldown=0,0
    end
    local visible=screen:isVisible() and screen.bottomPanel:isVisible()
    if notice then
        notice:setVisible(visible and not dismissed)
        return
    end
    if dismissed or not visible or attempts>=3 then return end
    if cooldown>0 then cooldown=cooldown-1;return end
    local candidate
    local ok,err=pcall(function()
        local w=math.min(660,screen:getWidth()-24)
        local h=205
        if w<420 or screen:getHeight()<h+24 then return end
        candidate=InstallPanel:new(math.floor((screen:getWidth()-w)/2),math.floor((screen:getHeight()-h)/2),w,h)
        candidate.backgroundColor={r=0.07,g=0.08,b=0.10,a=0.97}
        candidate.borderColor={r=0.35,g=0.35,b=0.40,a=1}
        candidate:initialise()
        screen:addChild(candidate)
        candidate:setVisible(true)
        candidate:bringToTop()
        notice=candidate
        print(LOG.."installation notice attached to MainScreen (0.5.1-lab)")
    end)
    if not ok then
        if candidate then pcall(function() screen:removeChild(candidate) end) end
        attempts=attempts+1;cooldown=60
        print(LOG.."notice error: "..tostring(err))
    end
end
Events.OnMainMenuEnter.Add(function() reset("OnMainMenuEnter") end)
Events.OnResetLua.Add(function(reason) reset("OnResetLua:"..tostring(reason)) end)
Events.OnPostUIDraw.Add(ensureNotice)
print(LOG.."installation menu script loaded (0.5.1-lab)")

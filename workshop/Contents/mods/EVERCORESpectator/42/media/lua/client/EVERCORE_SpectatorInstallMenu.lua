-- One notification per main-menu session; no downloads without a button click.
require "ISUI/ISPanel"
require "ISUI/ISButton"
local shown = false
local panel
local RELEASES = "https://github.com/ardesmvp-sys/evercore-spectator/releases"
local InstallPanel = ISPanel:derive("EVERCORE_SpectatorInstallPanel")
function InstallPanel:createChildren()
    ISPanel.createChildren(self)
    local function add(label,x,fn)
        local b=ISButton:new(x,self.height-45,160,32,label,self,fn)
        b:initialise(); b:instantiate(); self:addChild(b)
        return b
    end
    self.install=add("Install / Установить",16,function(p)
        if type(evercoreSpectatorInstall)=="function" then
            local ok,result=pcall(evercoreSpectatorInstall)
            p.status=ok and tostring(result) or "FAILED"
        end
        if p.status=="UNAVAILABLE" or p.status=="NO_BOOTSTRAP" then openUrl(RELEASES) end
    end)
    add("GitHub",184,function() openUrl(RELEASES) end)
    add("Close / Закрыть",352,function(p) p:setVisible(false);p:removeFromUIManager();panel=nil end)
end
function InstallPanel:render()
    ISPanel.render(self)
    if type(evercoreSpectatorBootstrapStatus)=="function" then
        local ok,result=pcall(evercoreSpectatorBootstrapStatus)
        if ok then self.status=tostring(result) end
    end
    local x=self.width/2
    self:drawTextCentre("EVERCORE SPECTATOR",x,16,0.96,0.43,0.5,1,UIFont.Large)
    self:drawTextCentre("Java runtime required / Требуется Java-компонент",x,58,1,1,1,1,UIFont.Medium)
    self:drawTextCentre("Development preview: gameplay is disabled",x,94,0.85,0.85,0.85,1,UIFont.Small)
    self:drawTextCentre("Status: "..tostring(self.status),x,119,0.8,0.8,0.85,1,UIFont.Small)
    self:drawTextCentre("No unsigned or unverified component will be installed.",x,145,0.8,0.8,0.85,1,UIFont.Small)
end
local function onMenu()
    if shown or panel then return end
    shown=true
    local core=getCore()
    if not core then return end
    local w,h=528,225
    panel=InstallPanel:new((core:getScreenWidth()-w)/2,(core:getScreenHeight()-h)/2,w,h)
    panel.status="NO_BOOTSTRAP"
    panel.backgroundColor={r=0.07,g=0.08,b=0.10,a=0.97}
    panel.borderColor={r=0.3,g=0.3,b=0.34,a=1}
    panel:initialise();panel:instantiate();panel:addToUIManager();panel:setVisible(true)
end
Events.OnMainMenuEnter.Add(onMenu)

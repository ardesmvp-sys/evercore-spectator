package evercore.spectator;
import java.io.*;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import se.krka.kahlua.j2se.J2SEPlatform;
import se.krka.kahlua.vm.*;
import se.krka.kahlua.luaj.compiler.LuaCompiler;
public final class MenuLifecycleTest {
 static Object run(KahluaThread t,KahluaTable env,String s)throws Exception{
  try(var in=new ByteArrayInputStream(s.getBytes(StandardCharsets.UTF_8))){return t.call(LuaCompiler.loadis(in,"fixture",env),null,null,null);}
 }
 public static void main(String[] args)throws Exception{
  Platform p=J2SEPlatform.getInstance();KahluaTable env=p.newEnvironment();KahluaThread t=new KahluaThread(p,env);t.debugOwnerThread=Thread.currentThread();
  run(t,env,"""
   function require(s) end
   local function event() return {Add=function(f) callbacks[#callbacks+1]=f end} end
   Events={}; callbacks={}
   for _,n in ipairs({"OnMainMenuEnter","OnResetLua","OnPostUIDraw"}) do
     local e={}; e.Add=function(f) e.callback=f end; Events[n]=e
   end
   function openUrl(url) opened=url end
   Clipboard={setClipboard=function(url) copied=url end}
   ui={}
   function isSteamOverlayEnabled() return overlay==true end
   function activateSteamOverlayToWebPage(url) overlayOpened=url end
   ingame=false
   function isIngameState() return ingame end
   ISPanel={}
   function ISPanel:derive(n) local c={}; c.__index=c; setmetatable(c,{__index=self});return c end
   function ISPanel:new(x,y,w,h) local o={width=w,height=h,children={},visible=true};setmetatable(o,{__index=self});return o end
   function ISPanel:initialise() end
   function ISPanel:createChildren() end
   function ISPanel:render() end
   function ISPanel:setVisible(v) self.visible=v end
   function ISPanel:isVisible() return self.visible end
   function ISPanel:getWidth() return self.width end
   function ISPanel:getHeight() return self.height end
   function ISPanel:bringToTop() end
   function ISPanel:setWantMouseEvents(v) self.mouse=v end
   function ISPanel:setAlwaysOnTop(v) self.top=v end
   function ISPanel:addToUIManager() ui[#ui+1]=self;self:createChildren() end
   function ISPanel:removeFromUIManager() for i,v in ipairs(ui) do if v==self then table.remove(ui,i);break end end end
   function ISPanel:addChild(c) self.children[#self.children+1]=c;if c.createChildren then c:createChildren() end end
   function ISPanel:removeChild(c) for i,v in ipairs(self.children) do if v==c then table.remove(self.children,i);break end end end
   ISButton=ISPanel:derive("button")
   function ISButton:new(x,y,w,h,label,owner,fn) local b=ISPanel.new(self,x,y,w,h);b.label=label;b.click=fn;b.owner=owner;return b end
   function makeScreen()
     local s=ISPanel:new(0,0,1200,800);s.javaObject=true;s.bottomPanel=ISPanel:new(0,0,100,100);return s
   end
   MainScreen={}
   """);
  try(var in=Files.newInputStream(Path.of(args[0]))){t.call(LuaCompiler.loadis(in,"menu",env),null,null,null);}
  Object result=run(t,env,"""
   local n=0
   local function check(b) assert(b);n=n+1 end
   local post=Events.OnPostUIDraw.callback
   local direct="https://github.com/ardesmvp-sys/evercore-spectator/raw/refs/heads/main/downloads/EVERCORE-SpectatorEngine-0.6.0-lab.jar"
   Events.OnMainMenuEnter.callback(); post(); check(#ui==0)
   local s=makeScreen();MainScreen.instance=s;s.bottomPanel.visible=false;post();check(#ui==0)
   s.bottomPanel.visible=true;post();check(#ui==1)
   post();check(#ui==1)
   local v=ui[1];check(#v.children==4 and v.mouse and v.top)
   v.children[1].click();check(opened==direct)
   overlay=true;v.children[1].click();check(overlayOpened==direct);overlay=false
   v.children[2].click(v);check(copied==direct)
   v.children[3].click();check(opened=="https://github.com/ardesmvp-sys/evercore-spectator")
   v.children[4].click(v);post();check(v.visible==false and #ui==1)
   Events.OnResetLua.callback("modsChanged");post();check(#ui==1 and ui[1]~=v)
   s.bottomPanel.visible=false;post();check(ui[1].visible==false)
   s.bottomPanel.visible=true;post();check(ui[1].visible==true)
   ingame=true;post();check(#ui==0)
   ingame=false;local s2=makeScreen();MainScreen.instance=s2;post();check(#ui==1)
   return n
   """);
  if(!(result instanceof Number)||((Number)result).intValue()!=15)throw new AssertionError("Unexpected "+result);
  System.out.println("MENU_LIFECYCLE_TESTS=15/15; SYNTHETIC_UI; NO_GAME_RENDER");
 }
}

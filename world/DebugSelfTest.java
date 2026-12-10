package evercore.spectator;
import java.io.*;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import se.krka.kahlua.j2se.J2SEPlatform;
import se.krka.kahlua.vm.*;
import se.krka.kahlua.luaj.compiler.LuaCompiler;
public final class DebugSelfTest {
 static Object run(KahluaThread t,KahluaTable env,String s)throws Exception{
  try(var in=new ByteArrayInputStream(s.getBytes(StandardCharsets.UTF_8))){return t.call(LuaCompiler.loadis(in,"fixture",env),null,null,null);}
 }
 public static void main(String[] args)throws Exception{
  Platform p=J2SEPlatform.getInstance();KahluaTable env=p.newEnvironment();KahluaThread t=new KahluaThread(p,env);t.debugOwnerThread=Thread.currentThread();
  run(t,env,"""
   function require(s) end
   Events={}
   for _,n in ipairs({"OnCreatePlayer","OnGameStart","OnTick","OnKeyPressed","OnFillWorldObjectContextMenu","OnPlayerDeath","OnMainMenuEnter","OnResetLua","OnDisconnect"}) do
     local e={};e.Add=function(f)e.callback=f end;Events[n]=e
   end
   time=1000;debug=true;client=false;server=false;ingame=true
   function getTimestampMs() return time end
   function isDebugEnabled() return debug end
   function isClient() return client end
   function isServer() return server end
   function isIngameState() return ingame end
   local p={dead=false,blocked=false}
   function p:isDead() return self.dead end
   function p:isBlockMovement() return self.blocked end
   function p:setBlockMovement(b) self.blocked=b end
   selfPlayer=p
   function getSpecificPlayer(n) return selfPlayer end
   function getCore() return {getDebug=function()return debug end,getScreenWidth=function()return 1200 end,getScreenHeight=function()return 800 end} end
   Keyboard={KEY_F8=1,KEY_LCONTROL=2,KEY_RCONTROL=3,KEY_LSHIFT=4,KEY_RSHIFT=5,isKeyDown=function(k)return k==2 or k==4 end}
   ui={};ISPanel={}
   function ISPanel:derive(n)local c={};c.__index=c;setmetatable(c,{__index=self});return c end
   function ISPanel:new(x,y,w,h)local o={width=w,height=h,children={},visible=true};setmetatable(o,{__index=self});return o end
   function ISPanel:initialise() end
   function ISPanel:createChildren() end
   function ISPanel:render() end
   function ISPanel:setVisible(v)self.visible=v end
   function ISPanel:bringToTop()end
   function ISPanel:setWantMouseEvents(v)end
   function ISPanel:setAlwaysOnTop(v)end
   function ISPanel:addChild(c)self.children[#self.children+1]=c end
   function ISPanel:addToUIManager()ui[#ui+1]=self;self:createChildren()end
   function ISPanel:removeFromUIManager()for i,v in ipairs(ui)do if v==self then table.remove(ui,i);break end end end
   ISButton=ISPanel:derive("button")
   function ISButton:new(x,y,w,h,label,owner,fn)local b=ISPanel.new(self,x,y,w,h);b.label=label;b.click=fn;b.owner=owner;return b end
   mode="ISOMETRIC";cycles=0
   function nextMode()if mode=="ISOMETRIC" then return "FIRST_PERSON" elseif mode=="FIRST_PERSON" then return "THIRD_PERSON" else return "ISOMETRIC" end end
   Viewpoint={View={next=nextMode,cycle=function()cycles=cycles+1;pending=nextMode()end},Addons={viewState=function()return {mode=mode}end}}
   local function tick()Events.OnTick.callback()end
   function step()time=time+600;tick();if pending then mode=pending;pending=nil end end
   function key()Events.OnKeyPressed.callback(1)end
   """);
  try(var in=Files.newInputStream(Path.of(args[0]))){t.call(LuaCompiler.loadis(in,"debug",env),null,null,null);}
  Object result=run(t,env,"""
   local n=0
   local function check(b) assert(b);n=n+1 end
   local function click(i)ui[1].children[i].click(ui[1])end
   debug=false;Events.OnCreatePlayer.callback(0);step();check(#ui==0 and not selfPlayer.blocked)
   debug=true;client=true;step();check(#ui==0 and not selfPlayer.blocked)
   client=false;server=true;step();check(#ui==0 and not selfPlayer.blocked)
   server=false;step();check(#ui==1 and not selfPlayer.blocked)
   local panel=ui[1];check(#panel.children==5)
   step();check(#ui==1 and ui[1]==panel)
   click(1);check(selfPlayer.blocked and #ui==1)
   click(3);step();step();check(mode=="FIRST_PERSON" and cycles==1)
   click(2);step();step();step();check(mode=="ISOMETRIC" and cycles==3)
   click(3);step();step();check(mode=="FIRST_PERSON")
   click(1);check(#ui==1 and not selfPlayer.blocked)
   step();step();step();check(mode=="ISOMETRIC")
   selfPlayer.blocked=true;click(1);click(1);check(selfPlayer.blocked and #ui==1)
   selfPlayer.blocked=false;click(1);check(selfPlayer.blocked)
   Events.OnPlayerDeath.callback();check(#ui==0 and not selfPlayer.blocked)
   Events.OnGameStart.callback();check(#ui==1 and not selfPlayer.blocked)
   click(1);client=true;step();check(#ui==0 and not selfPlayer.blocked)
   client=false;Events.OnResetLua.callback();step();check(#ui==0)
   Events.OnGameStart.callback();Viewpoint=nil;click(1);check(#ui==1 and selfPlayer.blocked)
   click(3);step();check(#ui==1 and cycles==6)
   click(1);check(#ui==1 and not selfPlayer.blocked)
   Events.OnMainMenuEnter.callback();check(#ui==0)
   return n
   """);
  if(!(result instanceof Number)||((Number)result).intValue()!=22)throw new AssertionError("Unexpected "+result);
  System.out.println("DEBUG_SELF_TESTS=22/22; SYNTHETIC_GAME_UI_AND_VIEWPOINT; NATIVE_RENDER_NOT_TESTED");
 }
}

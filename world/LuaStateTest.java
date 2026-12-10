package evercore.spectator;
import java.nio.file.*;
import java.io.*;
import se.krka.kahlua.j2se.J2SEPlatform;
import se.krka.kahlua.vm.*;
import se.krka.kahlua.luaj.compiler.LuaCompiler;
public final class LuaStateTest {
 public static void main(String[] args)throws Exception{
  Platform platform=J2SEPlatform.getInstance();
  KahluaTable env=platform.newEnvironment();
  KahluaThread thread=new KahluaThread(platform,env);
  try(InputStream in=Files.newInputStream(Path.of(args[0]))){
   thread.call(LuaCompiler.loadis(in,"state",env),null,null,null);
  }
  String script="""
   local M=EVERCORE_SpectatorState
   local n=0
   local function check(ok) assert(ok); n=n+1 end
   check(M.formatTime(604800000)=="07:00:00:00")
   check(M.formatTime(1)=="00:00:00:01")
   check(M.formatTime(0)=="00:00:00:00")
   check(M.formatTime(-1)=="--:--:--:--")
   check(M.formatTime(604800001)=="--:--:--:--")
   check(M.validate(nil)==nil)
   check(M.validate({mode="LIMBO",confirmed=false})==nil)
   check(M.validate({mode="LIVING",confirmed=true})==nil)
   check(M.validate({mode="LIMBO",confirmed=true,remainingMillis=0,perspective="ISOMETRIC"})==nil)
   check(M.validate({mode="LIMBO",confirmed=true,remainingMillis=1000,perspective="FREE_CAMERA"})==nil)
   local s=M.validate({mode="LIMBO",confirmed=true,remainingMillis=1000,perspective="ISOMETRIC",targetName="Player"})
   check(s and s.targetName=="Player" and s.remainingMillis==1000)
   check(M.validate({mode="LIMBO",confirmed=true,remainingMillis=1000,perspective="FIRST_PERSON"})~=nil)
   return n
   """;
  Object result;
  try(InputStream in=new ByteArrayInputStream(script.getBytes(java.nio.charset.StandardCharsets.UTF_8))){
    result=thread.call(LuaCompiler.loadis(in,"state-tests",env),null,null,null);
  }
  if(!(result instanceof Number)||((Number)result).intValue()!=12)throw new AssertionError("Unexpected result "+result);
  System.out.println("LUA_STATE_TESTS=12/12; NO_GAME_RENDER");
 }
}

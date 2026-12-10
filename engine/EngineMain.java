package evercore.spectator.engine;
import java.nio.file.*;
import java.security.*;
import java.util.*;
import java.util.jar.*;
public final class EngineMain {
 public static final String VERSION="0.6.0-lab";
 public static final String B42_SHA="3c4a7c5f149d784758c6fb5f8fa85f3a21d572e38bc081400e89035f8120d287";
 public static void main(String[] args)throws Exception{
  System.out.println("EVERCORE Spectator Engine "+VERSION+" (diagnostic build; no playable spectator)");
  if(args.length!=2||!"--check".equals(args[0])){
   System.out.println("Usage: java -jar EVERCORE-SpectatorEngine-0.6.0-lab.jar --check <projectzomboid.jar>");return;
  }
  verify(Path.of(args[1]));
  System.out.println("ENGINE_COMPATIBLE_B42_DIAGNOSTICS_ONLY");
 }
 static void verify(Path p)throws Exception{
  MessageDigest h=MessageDigest.getInstance("SHA-256");
  try(var in=Files.newInputStream(p)){byte[] b=new byte[65536];int n;while((n=in.read(b))!=-1)h.update(b,0,n);}
  if(!B42_SHA.equals(HexFormat.of().formatHex(h.digest())))throw new IllegalStateException("UNVERIFIED_GAME_BUILD");
  try(JarFile z=new JarFile(p.toFile())){
   for(String n:List.of("zombie/network/GameServer","zombie/gameStates/MainScreenState","zombie/iso/IsoWorld","zombie/iso/PlayerCamera","zombie/network/ServerMap","zombie/network/ServerLOS"))if(z.getJarEntry(n+".class")==null)throw new IllegalStateException("MISSING_CLASS "+n);
  }
 }
 static void requireMode(String mode)throws Exception{
  if(!mode.equals(EngineAgent.mode())||!Boolean.getBoolean("evercore.engine.lab"))throw new IllegalStateException("LAB_AGENT_REQUIRED");
  verify(Path.of("projectzomboid.jar"));
 }
}

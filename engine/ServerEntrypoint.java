package evercore.spectator.engine;
import java.nio.file.*;
import java.util.*;
public final class ServerEntrypoint {
 public static void main(String[] args)throws Exception{
  EngineMain.requireMode("server");
  List<String> a=List.of(args);
  Path cache=cachePath(a);
  for(String flag:List.of("-nosteam"))if(!a.contains(flag))throw new IllegalStateException("REQUIRE "+flag);
  require(a,"-servername","EVERCORE-SPECTATOR-LAB");
  require(a,"-ip","127.0.0.1");require(a,"-port","27661");require(a,"-udpport","27662");
  Path config=cache.resolve("Server/EVERCORE-SPECTATOR-LAB.ini");
  Properties p=new Properties();try(var in=Files.newBufferedReader(config)){p.load(in);}
  for(String k:List.of("Public","Open","UPnP"))if(!"false".equals(p.getProperty(k)))throw new IllegalStateException("UNSAFE "+k);
  for(String k:List.of("Mods","WorkshopItems","RCONPassword"))if(!"".equals(p.getProperty(k)))throw new IllegalStateException("UNSAFE "+k);
  System.out.println("[EVERCORE Engine] SERVER_ENTRYPOINT verified isolated config; starting B42");
  Class.forName("zombie.network.GameServer").getMethod("main",String[].class).invoke(null,(Object)args);
 }
 static Path cachePath(List<String> a)throws Exception{
  Path root=Path.of(System.getProperty("evercore.engine.labRoot","")).toRealPath();
  if(!root.getFileName().toString().equals("server-lab"))throw new IllegalStateException("UNSAFE_LAB_ROOT");
  String value=a.stream().filter(x->x.startsWith("-cachedir=")).reduce((x,y)->{throw new IllegalStateException("DUPLICATE_CACHE");}).orElseThrow().substring(10);
  Path p=Path.of(value).toRealPath();
  if(!p.equals(root.resolve("cache").toRealPath()))throw new IllegalStateException("UNSAFE_CACHE");
  return p;
 }
 static void require(List<String> a,String key,String value){
  int i=a.indexOf(key);if(i<0||i+1>=a.size()||!a.get(i+1).equals(value)||a.lastIndexOf(key)!=i)throw new IllegalStateException("UNSAFE "+key);
 }
}

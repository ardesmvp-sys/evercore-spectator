package evercore.spectator.engine;
import java.lang.instrument.*;
import java.security.*;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/** Separate JVM engine bootstrap. Read-only diagnostics until native spectator hooks are implemented. */
public final class EngineAgent {
 private static volatile String mode="DISABLED";
 private static final Set<String> loaded=ConcurrentHashMap.newKeySet();
 private static final Set<String> SERVER=Set.of("zombie/network/GameServer","zombie/iso/IsoWorld","zombie/network/ServerMap","zombie/network/ServerLOS","zombie/core/raknet/UdpConnection","zombie/network/packets/character/CreatePlayerPacket");
 private static final Set<String> CLIENT=Set.of("zombie/gameStates/MainScreenState","zombie/GameWindow","zombie/iso/IsoCamera","zombie/iso/PlayerCamera","zombie/iso/IsoWorld");
 public static void premain(String arg,Instrumentation inst){
  String command=System.getProperty("sun.java.command","").split(" ",2)[0];
  if(!Boolean.getBoolean("evercore.engine.lab") || !("server".equals(arg)&&command.equals(ServerEntrypoint.class.getName()) || "client".equals(arg)&&command.equals(ClientEntrypoint.class.getName()))){
   System.out.println("[EVERCORE Engine] DISABLED: isolated entrypoint required");return;
  }
  mode=arg;
  Set<String> allowed="server".equals(arg)?SERVER:CLIENT;
  inst.addTransformer(new ClassFileTransformer(){
   @Override public byte[] transform(Module m,ClassLoader l,String n,Class<?> c,ProtectionDomain pd,byte[] b){
    if(n!=null&&allowed.contains(n)&&loaded.add(n))System.out.println("[EVERCORE Engine] B42_CLASS "+n);
    return null; // Never mutate native game bytecode in this diagnostic build.
   }
  });
  Runtime.getRuntime().addShutdownHook(new Thread(()->System.out.println("[EVERCORE Engine] STOP "+mode+" classes="+loaded.size()),"evercore-engine-stop"));
  System.out.println("[EVERCORE Engine] READY "+mode+" diagnostics-only; native spectator unavailable");
 }
 public static String mode(){return mode;}
 public static boolean observed(String name){return loaded.contains(name);}
}

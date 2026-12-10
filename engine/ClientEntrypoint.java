package evercore.spectator.engine;
import java.util.*;
public final class ClientEntrypoint {
 public static void main(String[] args)throws Exception{
  EngineMain.requireMode("client");
  if(!Arrays.equals(args,new String[]{"--linkage-check"}))throw new IllegalStateException("CLIENT_RENDER_NOT_READY");
  for(String n:List.of("zombie.gameStates.MainScreenState","zombie.GameWindow","zombie.iso.IsoCamera","zombie.iso.PlayerCamera","zombie.iso.IsoWorld")){
   Class<?> c=Class.forName(n,false,ClientEntrypoint.class.getClassLoader());
   c.getDeclaredMethods();
   if(!EngineAgent.observed(n.replace('.','/')))throw new IllegalStateException("AGENT_MISSING "+n);
   System.out.println("[EVERCORE Engine] CLIENT_LINK "+n);
  }
  System.out.println("CLIENT_LINKAGE_OK; no game window or gameplay started");
 }
}

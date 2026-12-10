package evercore.spectator;
import java.util.*;
import static evercore.spectator.Spectator.*;
import static evercore.spectator.ObserverCamera.*;

public final class FixtureHooks {
 static Spectator rules;static Admission admission;static long now;
 static ObserverCamera camera;static List<Scene> scenes=List.of();
 static Optional<Frame> latest=Optional.empty();
 public static boolean blockSpawn(){
  if(rules==null)return true;
  Mode m=rules.status(admission,now).mode();
  return m==Mode.LIMBO||m==Mode.DENIED;
 }
 public static boolean renderObserver(){
  if(rules==null){latest=Optional.empty();return true;}
  Mode m=rules.status(admission,now).mode();
  if(camera==null&&m!=Mode.LIMBO)return false;
  latest=camera==null?Optional.empty():camera.frame(admission,now,scenes);
  return true; // never fall through to local player camera while observer attached
 }
}

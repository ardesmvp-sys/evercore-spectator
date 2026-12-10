package evercore.spectator;
import java.util.*;
import static evercore.spectator.Spectator.*;
import static evercore.spectator.ObserverCamera.*;

/** Experimental observer-only scene cache. Never owns an IsoPlayer. */
public final class ObserverWorld {
 public enum Perspective { ISOMETRIC, FIRST_PERSON }
 public record Tile(int x,int y,int z,String floor){}
 public record Pose(double x,double y,double z,double yaw,double pitch){
  public Pose{if(!Double.isFinite(x)||!Double.isFinite(y)||!Double.isFinite(z)||!Double.isFinite(yaw)||!Double.isFinite(pitch))throw new IllegalArgumentException("POSE");}
 }
 public record Snapshot(UUID target,long generation,Perspective perspective,Pose pose,List<Tile> tiles){
  public Snapshot { Objects.requireNonNull(target);Objects.requireNonNull(perspective);Objects.requireNonNull(pose);tiles=List.copyOf(tiles); }
 }
 // This interface is trusted server-side, not available to the observer client.
 public interface Source {
  Optional<Pose> pose(UUID life);
  List<Tile> visibleLoadedTiles(UUID life,int radius);
 }
 private final ObserverCamera camera;
 private Perspective perspective=Perspective.ISOMETRIC;
 private long sequence;
 private Snapshot current;
 public ObserverWorld(Spectator rules,Admission a,long now){this(rules,a,now,false);}
 public ObserverWorld(Spectator rules,Admission a,long now,boolean adminMode){camera=new ObserverCamera(rules,a,now,adminMode);}
 public void setPerspective(Perspective p){perspective=Objects.requireNonNull(p);current=null;}
 public void select(Admission a,long now,UUID life,List<Scene> scenes){current=null;camera.select(a,now,life,scenes);}
 public void next(Admission a,long now,int direction,List<Scene> scenes){current=null;camera.next(a,now,direction,scenes);}
 public Optional<Snapshot> update(Admission a,long now,List<Scene> scenes,Source source){
  current=null;
  Optional<Frame> frame=camera.frame(a,now,scenes);
  if(frame.isEmpty())return Optional.empty();
  UUID life=frame.get().life();
  Optional<Pose> pose=source.pose(life);if(pose.isEmpty())return Optional.empty();
  Pose p=pose.get();Position anchor=frame.get().center();
  // Deny mismatch between target pose and authoritative scene; no arbitrary camera origin.
  if(Math.abs(p.x()-anchor.x())>0.1||Math.abs(p.y()-anchor.y())>0.1||Math.abs(p.z()-anchor.z())>0.1)return Optional.empty();
  List<Tile> tiles=source.visibleLoadedTiles(life,5);
  if(tiles==null||tiles.size()>121)return Optional.empty();
  Set<String> seen=new HashSet<>();
  for(Tile t:tiles){
   if(t==null||t.floor()==null||t.floor().length()>128||t.z()!=(int)Math.floor(p.z())||
      Math.abs((long)t.x()-(long)Math.floor(p.x()))>5||Math.abs((long)t.y()-(long)Math.floor(p.y()))>5||
      !seen.add(t.x()+":"+t.y()+":"+t.z()))return Optional.empty();
  }
  // No delta cache, no previous target data; permission is checked again before publication.
  Optional<Frame> verified=camera.frame(a,now,scenes);
  if(verified.isEmpty()||!verified.get().life().equals(life))return Optional.empty();
  current=new Snapshot(life,++sequence,perspective,p,tiles);return Optional.of(current);
 }
 public Optional<Snapshot> current(){return Optional.ofNullable(current);}
 public void close(){current=null;camera.close();}
}
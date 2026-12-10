package evercore.spectator;
import java.util.*;
import static evercore.spectator.Spectator.*;

// A server-owned observer transport boundary; no IsoPlayer and no mutation API.
public final class ObserverCamera {
 public record Position(double x,double y,int z) {
  public Position{if(!Double.isFinite(x)||!Double.isFinite(y)||z<0||z>32)throw new IllegalArgumentException("POSITION");}
 }
 public record Scene(Target target,Position position){}
 public record Frame(UUID life,String name,Position center,long generation){}
 private final Spectator rules;
 private final UUID session;
 private long generation;
 public ObserverCamera(Spectator rules,Admission a,long now){
  this(rules,a,now,false);
 }
 public ObserverCamera(Spectator rules,Admission a,long now,boolean adminMode){
  this.rules=Objects.requireNonNull(rules);this.session=adminMode?rules.openAdmin(a,now):rules.open(a,now);
 }
 private static List<Target> targets(List<Scene> scenes){return scenes.stream().map(Scene::target).toList();}
 // All scenes and admissions supplied by trusted server adapter; serialized on server tick.
 public Optional<View> next(Admission a,long now,int direction,List<Scene> scenes){
  generation++;return rules.cycle(session,a,now,direction,targets(scenes));
 }
 public Optional<View> select(Admission a,long now,UUID life,List<Scene> scenes){
  generation++;return rules.select(session,a,now,life,targets(scenes));
 }
 // Recheck target eligibility immediately before every frame, never send a cached frame.
 public Optional<Frame> frame(Admission a,long now,List<Scene> scenes){
  try{
   Optional<View> selected=rules.current(session,a,now,targets(scenes));
   if(selected.isEmpty())return Optional.empty();
   View v=selected.get();
   return scenes.stream().filter(s->v.life().equals(s.target().life())).findFirst()
      .map(s->new Frame(v.life(),v.name(),s.position(),++generation));
  }catch(IllegalStateException e){return Optional.empty();}
 }
 public void close(){rules.close(session);generation++;}
}
package evercore.spectator;
import java.nio.file.*;
import java.util.*;
import java.lang.reflect.Proxy;
import viewpoint.api.AddonCamera;
import viewpoint.api.camera.ViewControl;
import viewpoint.api.view.ViewMode;
import static evercore.spectator.Spectator.*;
import static evercore.spectator.ObserverCamera.*;
import static evercore.spectator.ObserverWorld.*;

public final class WorldTest {
 static int n;
 static void check(boolean b,String label){if(!b)throw new AssertionError(label);System.out.println("PASS "+label);n++;}
 public static void main(String[] args)throws Exception{
  Path d=Path.of(args[0]);Files.createDirectory(d);
  UUID project=UUID.randomUUID(),season=UUID.randomUUID(),account=UUID.randomUUID();
  Identity i=new Identity(project,season,account,"76561198000000001");Admission a=new Admission(i,true,true);
  Spectator r=Spectator.initialize(project,season,d.resolve("fixture.bin"));long now=1000;
  UUID l=r.reserveLife(a,0);r.confirmLife(a,l,0);r.death(i,l,now);
  UUID target=UUID.randomUUID(),other=UUID.randomUUID();
  Target t=new Target(project,season,UUID.randomUUID(),target,"Alive",true,true,false,TargetRole.PLAYER);
  Target t2=new Target(project,season,UUID.randomUUID(),other,"Other",true,true,false,TargetRole.PLAYER);
  Scene s=new Scene(t,new Position(100,200,0)),s2=new Scene(t2,new Position(300,400,0));
  List<Scene> scenes=List.of(s,s2);
  class Fake implements Source {
   int reads; boolean mismatch,badTile,missing;
   public Optional<Pose> pose(UUID id){if(missing)return Optional.empty();return Optional.of(new Pose(id.equals(target)?100+(mismatch?20:0):300,id.equals(target)?200:400,0,45,5));}
   public List<Tile> visibleLoadedTiles(UUID id,int radius){reads++;return List.of(new Tile(id.equals(target)?100+(badTile?100:0):300,id.equals(target)?200:400,0,"fixture_floor"));}
  }
  Fake f=new Fake();ObserverWorld w=new ObserverWorld(r,a,now);
  check(w.update(a,now,scenes,f).isEmpty()&&f.reads==0,"no target no world read");
  w.select(a,now,target,scenes);
  Snapshot iso=w.update(a,now,scenes,f).orElseThrow();
  check(iso.target().equals(target)&&iso.perspective()==Perspective.ISOMETRIC&&iso.tiles().size()==1,"isometric scene snapshot");
  w.setPerspective(Perspective.FIRST_PERSON);
  check(w.current().isEmpty(),"old perspective frame cleared");
  Snapshot fp=w.update(a,now,scenes,f).orElseThrow();
  check(fp.target().equals(iso.target())&&fp.pose().equals(iso.pose())&&fp.perspective()==Perspective.FIRST_PERSON,"first person retains same authorized target");
  w.next(a,now,1,scenes);
  Snapshot switched=w.update(a,now,scenes,f).orElseThrow();
  check(switched.target().equals(other)&&switched.tiles().get(0).x()==300,"target switch replaces scene not merge");
  w.select(a,now,target,scenes);f.mismatch=true;
  check(w.update(a,now,scenes,f).isEmpty(),"arbitrary camera origin rejected");f.mismatch=false;
  f.badTile=true;check(w.update(a,now,scenes,f).isEmpty(),"out of radius tile rejected");f.badTile=false;
  f.missing=true;check(w.update(a,now,scenes,f).isEmpty(),"missing world clears view");f.missing=false;
  Target admin=new Target(project,season,t.account(),t.life(),t.name(),true,true,false,TargetRole.ADMIN);
  int reads=f.reads;
  check(w.update(a,now,List.of(new Scene(admin,s.position()),s2),f).isEmpty()&&f.reads==reads,"administrator promotion blocks world reads");
  w.select(a,now,target,scenes);
  check(w.update(new Admission(i,true,false),now,scenes,f).isEmpty(),"revocation clears scene");
  w.close();check(w.current().isEmpty(),"close clears scene");

  // Test actual Viewpoint public interfaces against a synthetic provider, never initialize Viewpoint renderer.
  final ViewMode[] requested={null};final boolean[] held={true},closed={false};
  ViewControl control=(ViewControl)Proxy.newProxyInstance(ViewControl.class.getClassLoader(),new Class[]{ViewControl.class},(o,m,p)->switch(m.getName()){
   case "held"->held[0];case "request"->{requested[0]=(ViewMode)p[0];yield o;}case "close"->{closed[0]=true;yield null;}default->throw new AssertionError(m.getName());});
  AddonCamera camera=(AddonCamera)Proxy.newProxyInstance(AddonCamera.class.getClassLoader(),new Class[]{AddonCamera.class},(o,m,p)->{if(m.getName().equals("view"))return control;throw new AssertionError("Unexpected camera claim "+m.getName());});
  try(ViewpointModeAdapter adapter=new ViewpointModeAdapter(camera)){
   check(adapter.request(Perspective.FIRST_PERSON)&&requested[0]==ViewMode.FIRST_PERSON,"actual Viewpoint API first person request");
   check(adapter.request(Perspective.ISOMETRIC)&&requested[0]==ViewMode.ISOMETRIC,"actual Viewpoint API isometric request");
   held[0]=false;check(!adapter.request(Perspective.FIRST_PERSON)&&requested[0]==ViewMode.ISOMETRIC,"unheld control refused");
  }
  check(closed[0],"Viewpoint control released");
  System.out.println("WORLD_TESTS="+n+"; SYNTHETIC_WORLD_AND_VIEWPOINT_PROVIDER; NATIVE_RENDER=NOT_TESTED");
 }
}

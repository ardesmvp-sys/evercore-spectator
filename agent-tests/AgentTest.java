package evercore.spectator;
import java.nio.file.*;
import java.util.*;
import static evercore.spectator.Spectator.*;
import static evercore.spectator.ObserverCamera.*;
public final class AgentTest {
 static int n;
 static void check(boolean b,String label){if(!b)throw new AssertionError(label);n++;System.out.println("PASS "+label);}
 static UUID id(){return UUID.randomUUID();}
 public static void main(String[] args)throws Exception{
  Path dir=Path.of(args[0]);Files.createDirectory(dir);
  UUID project=id(),season=id(),account=id();long now=1000000;
  Identity identity=new Identity(project,season,account,"76561198000000001");
  Admission a=new Admission(identity,true,true);
  Spectator r=Spectator.initialize(project,season,dir.resolve("fixture.bin"));
  FixtureHooks.rules=r;FixtureHooks.admission=a;FixtureHooks.now=now;
  FixtureEngine engine=new FixtureEngine();
  check(Agent.transformed.get()==1,"real premain transformed fixture class");
  UUID life=r.reserveLife(a,now-100);r.confirmLife(a,life,now-100);
  engine.createPlayer();engine.connectPlayer();engine.updateCamera();
  check(engine.actors==2&&engine.connections==1&&engine.normalCameraTicks==1,"ordinary engine path unchanged");
  // Existing living targets are independent of observer. No body created on entry.
  r.death(identity,life,now);FixtureHooks.camera=new ObserverCamera(r,a,now);
  engine.createPlayer();engine.connectPlayer();
  check(engine.actors==2&&engine.connections==1,"instrumented creation and connect blocked in limbo");
  UUID l1=id(),l2=id(),admin=id();
  Target t1=new Target(project,season,id(),l1,"Alive1",true,true,false,TargetRole.PLAYER);
  Target t2=new Target(project,season,id(),l2,"Alive2",true,true,false,TargetRole.PLAYER);
  Target ta=new Target(project,season,id(),admin,"VisibleAdmin",true,true,false,TargetRole.ADMIN);
  Scene s1=new Scene(t1,new Position(10,20,0)),s2=new Scene(t2,new Position(40,50,1)),sa=new Scene(ta,new Position(1,2,0));
  FixtureHooks.scenes=List.of(s1,s2,sa);
  engine.updateCamera();check(FixtureHooks.latest.isEmpty(),"no target no frame");
  FixtureHooks.camera.select(a,now,l1,FixtureHooks.scenes);engine.updateCamera();
  check(FixtureHooks.latest.orElseThrow().center().equals(s1.position()),"camera follows authorized target");
  FixtureHooks.scenes=List.of(new Scene(t1,new Position(11,21,0)),s2,sa);engine.updateCamera();
  check(FixtureHooks.latest.orElseThrow().center().x()==11,"camera follows movement");
  FixtureHooks.camera.next(a,now,1,FixtureHooks.scenes);engine.updateCamera();
  check(FixtureHooks.latest.orElseThrow().life().equals(l2),"switch camera to another living player");
  check(engine.normalCameraTicks==1,"observer never invokes local player camera");
  FixtureHooks.camera.select(a,now,admin,FixtureHooks.scenes);engine.updateCamera();
  check(FixtureHooks.latest.isEmpty(),"visible administrator cannot be followed");
  FixtureHooks.camera.select(a,now,l1,FixtureHooks.scenes);
  Target promoted=new Target(project,season,t1.account(),l1,t1.name(),true,true,false,TargetRole.ADMIN);
  FixtureHooks.scenes=List.of(new Scene(promoted,s1.position()),s2,sa);engine.updateCamera();
  check(FixtureHooks.latest.isEmpty(),"promotion revokes frame before transmission");
  FixtureHooks.camera.select(a,now,l2,FixtureHooks.scenes);
  FixtureHooks.scenes=List.of(sa);engine.updateCamera();
  check(FixtureHooks.latest.isEmpty(),"target departure clears camera");
  FixtureHooks.scenes=List.of(s2);FixtureHooks.camera.select(a,now,l2,FixtureHooks.scenes);
  FixtureHooks.admission=new Admission(identity,true,false);engine.updateCamera();engine.createPlayer();
  check(FixtureHooks.latest.isEmpty()&&engine.actors==2,"ban blocks frame and spawn");
  FixtureHooks.camera.close();FixtureHooks.admission=a;FixtureHooks.now=now+COOLDOWN;
  engine.updateCamera();check(FixtureHooks.latest.isEmpty(),"expired observer clears frame");
  FixtureHooks.camera=null;engine.createPlayer();engine.updateCamera();
  check(engine.actors==3&&engine.normalCameraTicks==2,"normal fixture route restored at expiry");
  check(engine.connections==1,"observer never obtained game connection slot");
  System.out.println("AGENT_FIXTURE_CHECKS="+n+"; REAL_PZ_RENDER=NOT_TESTED");
 }
}

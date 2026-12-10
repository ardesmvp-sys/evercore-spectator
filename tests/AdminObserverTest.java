package evercore.spectator;
import java.nio.file.*;import java.util.*;
import static evercore.spectator.Spectator.*;
public final class AdminObserverTest {
 static int n;static void check(boolean b,String s){if(!b)throw new AssertionError(s);n++;System.out.println("PASS "+s);}
 static UUID id(){return UUID.randomUUID();}
 public static void main(String[] args)throws Exception{
  Path d=Path.of(args[0]);Files.createDirectory(d);UUID p=id(),s=id();long now=1000;
  Identity i=new Identity(p,s,id(),"76561198000000001");
  Admission admin=new Admission(i,true,true,true),normal=new Admission(i,true,true,false);
  Spectator r=Spectator.initialize(p,s,d.resolve("fixture.bin"));
  UUID life=r.reserveLife(normal,now);r.confirmLife(normal,life,now);
  try{r.openAdmin(normal,now);throw new AssertionError();}catch(IllegalStateException e){check(true,"normal player cannot enter admin spectator");}
  UUID session=r.openAdmin(admin,now);
  check(r.status(admin,now).mode()==Mode.LIVING,"admin spectator leaves life untouched");
  Target player=new Target(p,s,id(),id(),"Player",true,true,false,TargetRole.PLAYER);
  Target staff=new Target(p,s,id(),id(),"Admin",true,true,false,TargetRole.ADMIN);
  check(r.roster(session,admin,now,List.of(player,staff)).size()==1,"admin spectator target filter");
  check(r.select(session,admin,now,player.life(),List.of(player,staff)).isPresent(),"admin can observe living player");
  check(!r.allows(session,admin,now,"admin"),"observer session never grants admin commands");
  r.close(session);check(r.status(admin,now).life().equals(life),"exit returns unchanged life");
  UUID again=r.openAdmin(admin,now);
  check(!r.allows(again,normal,now,"status"),"role revocation closes observer");
  UUID third=r.openAdmin(admin,now);
  check(!r.allows(third,new Admission(i,true,false,true),now,"status"),"ban closes admin observer");
  System.out.println("ADMIN_TESTS="+n);
 }
}

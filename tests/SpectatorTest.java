package evercore.spectator;
import java.nio.file.*;
import java.util.*;
import static evercore.spectator.Spectator.*;

public final class SpectatorTest {
 static int pass;
 static void check(boolean b,String name){if(!b)throw new AssertionError(name);pass++;System.out.println("PASS "+name);}
 interface Throwing {void run()throws Exception;}
 static void rejects(Throwing f,String name)throws Exception{try{f.run();}catch(IllegalStateException|IllegalArgumentException|java.io.IOException e){check(true,name);return;}throw new AssertionError(name);}
 static UUID id(){return UUID.randomUUID();}
 public static void main(String[] args)throws Exception{
  if(args.length!=1)throw new IllegalArgumentException("Dedicated empty test directory required");
  Path root=Path.of(args[0]);Files.createDirectory(root);
  Path f=root.resolve("fixture.bin");UUID p=id(),s=id(),a=id(),b=id(),c=id();long now=1000000L;
  Identity ia=new Identity(p,s,a,"76561198000000001"),ib=new Identity(p,s,b,"76561198000000002");
  Admission ok=new Admission(ia,true,true),ban=new Admission(ia,true,false),unverified=new Admission(ia,false,true),other=new Admission(ib,true,true);
  rejects(()->new Spectator(p,s,f),"missing state fails closed");
  Spectator m=Spectator.initialize(p,s,f);
  rejects(()->Spectator.initialize(p,s,f),"bootstrap cannot overwrite state");
  check(m.status(ok,now).mode()==Mode.NEW_LIFE,"first life eligible");
  check(m.status(unverified,now).mode()==Mode.DENIED,"unverified identity denied");
  check(m.status(ban,now).mode()==Mode.DENIED,"banned identity denied");
  check(m.status(new Admission(new Identity(id(),s,a,ia.steamId()),true,true),now).mode()==Mode.DENIED,"foreign project denied");
  check(m.status(new Admission(new Identity(p,id(),a,ia.steamId()),true,true),now).mode()==Mode.DENIED,"foreign season denied");
  UUID l=m.reserveLife(ok,now);
  check(m.status(ok,now).mode()==Mode.RESERVED,"life reserved but not spawned");
  check(new Spectator(p,s,f).status(ok,now).mode()==Mode.RESERVED,"interrupted spawn retains reservation");
  check(!m.death(ia,l,now),"unconfirmed spawn cannot die");
  check(!m.confirmLife(ok,id(),now),"wrong reservation rejected");
  check(m.confirmLife(ok,l,now),"confirmed spawn becomes living");
  check(!m.confirmLife(ok,l,now),"duplicate spawn confirmation rejected");
  rejects(()->m.reserveLife(ok,now),"duplicate creation denied");
  rejects(()->m.open(ok,now),"living player cannot enter spectator");
  check(!m.death(ia,id(),now),"wrong life death ignored");
  check(!m.death(ib,l,now),"foreign account death ignored");
  check(m.death(ia,l,now),"confirmed death recorded");
  check(!m.death(ia,l,now+1000),"duplicate death ignored");
  check(m.status(ok,now).remainingMillis()==COOLDOWN,"168 hour exact cooldown");
  check(m.status(ban,now).mode()==Mode.DENIED,"ban overrides limbo");
  check(m.status(new Admission(new Identity(p,s,c,ia.steamId()),true,true),now).mode()==Mode.DENIED,"duplicate SteamID denied");
  check(m.status(new Admission(new Identity(p,s,a,ib.steamId()),true,true),now).mode()==Mode.DENIED,"changed identity denied");
  rejects(()->m.reserveLife(ok,now+COOLDOWN-1),"last millisecond still denied");
  Spectator r=new Spectator(p,s,f);
  check(r.status(ok,now+1000).remainingMillis()==COOLDOWN-1000,"restart retains deadline");
  UUID session=r.open(ok,now+1000);
  UUID t1=id(),t2=id(),hidden=id(),dead=id(),offline=id(),foreign=id(),admin=id(),unknown=id();
  List<Target> roster=List.of(new Target(p,s,b,t1,"Alive1",true,true,false,TargetRole.PLAYER),
    new Target(p,s,c,t2,"Alive2",true,true,false,TargetRole.PLAYER),new Target(p,s,id(),hidden,"Hidden",true,true,true,TargetRole.PLAYER),
    new Target(p,s,id(),dead,"Dead",false,true,false,TargetRole.PLAYER),new Target(p,s,id(),offline,"Offline",true,false,false,TargetRole.PLAYER),
    new Target(id(),s,id(),foreign,"Foreign",true,true,false,TargetRole.PLAYER),new Target(p,s,a,l,"Self",true,true,false,TargetRole.PLAYER),
    new Target(p,s,id(),admin,"VisibleAdmin",true,true,false,TargetRole.ADMIN),
    new Target(p,s,id(),unknown,"UnknownRole",true,true,false,TargetRole.UNKNOWN));
  check(r.roster(session,ok,now+1000,roster).size()==2,"eligible living targets only");
  check(r.select(session,ok,now+1000,t1,roster).orElseThrow().life().equals(t1),"select target");
  check(r.cycle(session,ok,now+1000,1,roster).orElseThrow().life().equals(t2),"next target");
  check(r.cycle(session,ok,now+1000,-1,roster).orElseThrow().life().equals(t1),"previous target");
  check(r.select(session,ok,now+1000,hidden,roster).isEmpty(),"hidden target denied");
  check(r.select(session,ok,now+1000,admin,roster).isEmpty(),"visible administrator denied by direct ID");
  check(r.select(session,ok,now+1000,unknown,roster).isEmpty(),"unknown role denied");
  r.select(session,ok,now+1000,t1,roster);
  List<Target> promoted=roster.stream().map(t->t.life().equals(t1)?new Target(p,s,b,t1,"Alive1",true,true,false,TargetRole.ADMIN):t).toList();
  check(r.current(session,ok,now+1000,promoted).isEmpty(),"promotion clears selected administrator");
  check(r.cycle(session,ok,now+1000,1,promoted).orElseThrow().life().equals(t2),"cycling skips promoted administrator");
  check(r.select(session,ok,now+1000,foreign,roster).isEmpty(),"cross project target denied");
  check(r.select(session,ok,now+1000,dead,roster).isEmpty(),"dead target denied");
  check(r.select(session,ok,now+1000,offline,roster).isEmpty(),"offline target denied");
  check(r.cycle(session,ok,now+1000,1,List.of()).isEmpty(),"no players safe empty");
  r.select(session,ok,now+1000,t1,roster);
  check(r.current(session,ok,now+1000,List.of()).isEmpty(),"target disappearance clears view");
  List<Target> conflicted=new ArrayList<>(roster);conflicted.add(new Target(p,s,b,t1,"Hidden",true,true,true,TargetRole.PLAYER));
  check(r.roster(session,ok,now+1000,conflicted).size()==1,"conflicting duplicate target fails closed");
  rejects(()->r.roster(session,other,now+1000,roster),"foreign session rejected");
  check(r.allows(session,ok,now+1000,"next"),"observer action allowed");
  for(String action:List.of("spawn","attack","loot","build","vehicle","teleport","free_camera","admin","chat","xp"))check(!r.allows(session,ok,now+1000,action),"reject "+action);
  UUID second=r.open(ok,now+1000);
  check(!r.allows(session,ok,now+1000,"status"),"old session invalidated");
  check(!r.allows(second,ban,now+1000,"status"),"ban closes observer session");
  UUID third=r.open(ok,now+1000);
  check(!r.allows(third,ok,now+COOLDOWN,"status"),"observer session expires");
  check(r.status(ok,now+COOLDOWN).mode()==Mode.NEW_LIFE,"eligible exactly at 168h");
  UUID fresh=r.reserveLife(ok,now+COOLDOWN);
  check(!fresh.equals(l),"new life has different ID");
  check(r.confirmLife(ok,fresh,now+COOLDOWN),"new life confirmed");
  check(!r.death(ia,l,now+COOLDOWN+1),"old death cannot affect new life");
  rejects(()->r.reserveLife(ok,now+COOLDOWN),"second new life denied");
  check(new Spectator(p,s,f).status(ok,now+COOLDOWN).life().equals(fresh),"new life survives restart");
  rejects(()->new Spectator(id(),s,f),"wrong persisted project rejected");
  Path corrupt=root.resolve("corrupt.bin");Files.write(corrupt,new byte[]{1,2,3});
  rejects(()->new Spectator(p,s,corrupt),"corrupt state fails closed");
  Path blocked=root.resolve("blocked");Files.createDirectory(blocked);
  Path blockedFile=blocked.resolve("state.bin");Spectator broken=Spectator.initialize(p,s,blockedFile);
  Files.delete(blockedFile);Files.delete(blocked);Files.writeString(blocked,"fixture");
  rejects(()->broken.reserveLife(ok,now),"storage write failure detected");
  check(broken.status(ok,now).mode()==Mode.DENIED,"storage failure denies new admission");
  System.out.println("LOGIC_CHECKS="+pass+"; ENGINE_ACTORS=NOT_TESTED; NETWORK_STREAMING=NOT_TESTED");
 }
}
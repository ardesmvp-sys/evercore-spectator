package evercore.spectator;
// Class loading with initialization disabled; no game entrypoint or simulation.
public final class B42LinkageTest {
 public static void main(String[] args)throws Exception{
  String[] names={"zombie.network.packets.character.CreatePlayerPacket","zombie.network.GameServer","zombie.iso.PlayerCamera","zombie.iso.IsoCamera","zombie.core.raknet.UdpConnection"};
  int pass=0;
  for(String name:names){
   try{
    Class<?> c=Class.forName(name,false,B42LinkageTest.class.getClassLoader());
    if(!Agent.nativeProbed.contains(name.replace('.','/')))throw new AssertionError("Probe absent");
    c.getDeclaredMethods(); // force signature linkage, not invocation
    pass++;System.out.println("PASS "+name+" loaded with no-op probe");
   }catch(LinkageError|ClassNotFoundException e){System.out.println("BLOCKED "+name+" "+e.getClass().getSimpleName()+" "+e.getMessage());}
  }
  System.out.println("B42_LINKAGE="+pass+"/"+names.length+"; NATIVE_METHODS_NOT_INVOKED; GAME_NOT_STARTED");
  if(pass!=names.length)System.exit(1);
 }
}

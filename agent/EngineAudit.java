package evercore.spectator;
import java.util.*;
import java.util.zip.*;
import org.objectweb.asm.*;

// Inspects exact game class bytecode, never writes game classes or runs the game.
public final class EngineAudit {
 public static void main(String[] args)throws Exception{
  if(args.length!=1)throw new IllegalArgumentException("game jar");
  String[][] entries={
   {"zombie/network/packets/character/CreatePlayerPacket","processServer","(Lzombie/network/PacketTypes$PacketType;Lzombie/core/raknet/UdpConnection;)V","zombie/characters/IsoPlayer.<init>"},
   {"zombie/network/GameServer","receivePlayerConnect","(Lzombie/core/network/ByteBufferReader;Lzombie/network/IConnection;Ljava/lang/String;)V","zombie/savefile/ServerPlayerDB.serverLoadNetworkCharacter"},
   {"zombie/iso/PlayerCamera","update","()V","zombie/characters/IsoPlayer.players"},
   {"zombie/iso/IsoCamera","SetCharacterToFollow","(Lzombie/characters/IsoGameCharacter;)V","zombie/network/GameClient.client"},
   {"zombie/core/raknet/UdpConnection","isRelevantTo","(FF)Z","zombie/core/raknet/UdpConnection.releventPos"}
  };
  int n=0;
  try(ZipFile jar=new ZipFile(args[0])){
   for(String[] e:entries){
    Set<String> refs=new HashSet<>();
    try(var in=jar.getInputStream(jar.getEntry(e[0]+".class"))){
     new ClassReader(in).accept(new ClassVisitor(Opcodes.ASM9){
      @Override public MethodVisitor visitMethod(int a,String name,String d,String s,String[] x){
       if(!name.equals(e[1])||!d.equals(e[2]))return null;
       return new MethodVisitor(Opcodes.ASM9){
        @Override public void visitMethodInsn(int o,String owner,String name,String desc,boolean itf){refs.add(owner+"."+name);}
        @Override public void visitFieldInsn(int o,String owner,String name,String desc){refs.add(owner+"."+name);}
       };
      }
     },ClassReader.SKIP_DEBUG|ClassReader.SKIP_FRAMES);
    }
    boolean ok=refs.contains(e[3]);if(ok)n++;
    System.out.println((ok?"PASS ":"FAIL ")+e[0]+"."+e[1]+" -> "+e[3]);
   }
  }
  System.out.println("B42_BYTECODE_CHECKS="+n+"/"+entries.length);
  System.out.println("REAL_GAME_HOOKS=NOT_INSTALLED; BODYLESS_CHUNK_STREAM=NOT_IMPLEMENTED");
  if(n!=entries.length)System.exit(1);
 }
}

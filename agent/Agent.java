package evercore.spectator;
import java.lang.instrument.*;
import java.util.*;
import java.security.ProtectionDomain;
import java.util.concurrent.atomic.AtomicInteger;
import org.objectweb.asm.*;

public final class Agent {
 public static final AtomicInteger transformed=new AtomicInteger();
 public static final Set<String> nativeProbed=java.util.concurrent.ConcurrentHashMap.newKeySet();
 private static final Map<String,String> nativeMethods=Map.of(
  "zombie/network/packets/character/CreatePlayerPacket","processServer(Lzombie/network/PacketTypes$PacketType;Lzombie/core/raknet/UdpConnection;)V",
  "zombie/network/GameServer","receivePlayerConnect(Lzombie/core/network/ByteBufferReader;Lzombie/network/IConnection;Ljava/lang/String;)V",
  "zombie/iso/PlayerCamera","update()V",
  "zombie/iso/IsoCamera","SetCharacterToFollow(Lzombie/characters/IsoGameCharacter;)V",
  "zombie/core/raknet/UdpConnection","isRelevantTo(FF)Z");
 public static void probe(){} // no-op probe; native behavior not changed
 public static void premain(String args,Instrumentation inst){
  if("b42-linkage".equals(args)&&"true".equals(System.getProperty("evercore.spectator.fixture"))&&"evercore.spectator.B42LinkageTest".equals(System.getProperty("sun.java.command","").split(" ",2)[0])){
   inst.addTransformer(new ClassFileTransformer(){
    @Override public byte[] transform(Module m,ClassLoader loader,String name,Class<?> redef,ProtectionDomain domain,byte[] data){
     if(name==null||!nativeMethods.containsKey(name)||redef!=null)return null;
     return nativeProbe(name,data);
    }
   });System.out.println("EVERCORE_AGENT_READY: B42 linkage diagnostics only");return;
  }
  // Deliberately refuse to install any hooks in production or game JVM.
  if(!"isolated-fixture".equals(args)||!"true".equals(System.getProperty("evercore.spectator.fixture"))||
      !"evercore.spectator.AgentTest".equals(System.getProperty("sun.java.command","").split(" ",2)[0])){
   System.out.println("EVERCORE_AGENT_DISABLED: isolated test only");return;
  }
  inst.addTransformer(new ClassFileTransformer(){
   @Override public byte[] transform(Module m,ClassLoader loader,String name,Class<?> redef,ProtectionDomain domain,byte[] data){
    if(!"evercore/spectator/FixtureEngine".equals(name)||redef!=null)return null;
    byte[] result=fixtureTransform(data);transformed.incrementAndGet();return result;
   }
  });
  System.out.println("EVERCORE_AGENT_READY: isolated fixture only");
 }
 static byte[] nativeProbe(String owner,byte[] data){
  ClassReader r=new ClassReader(data);ClassWriter w=new ClassWriter(r,ClassWriter.COMPUTE_MAXS);
  boolean[] found={false};r.accept(new ClassVisitor(Opcodes.ASM9,w){
   @Override public MethodVisitor visitMethod(int access,String name,String desc,String sig,String[] ex){
    MethodVisitor v=super.visitMethod(access,name,desc,sig,ex);
    if(!(name+desc).equals(nativeMethods.get(owner)))return v;
    return new MethodVisitor(Opcodes.ASM9,v){
     @Override public void visitCode(){super.visitCode();found[0]=true;visitMethodInsn(Opcodes.INVOKESTATIC,"evercore/spectator/Agent","probe","()V",false);}
    };
   }
  },0);if(!found[0])throw new IllegalStateException("B42_SIGNATURE_CHANGED");nativeProbed.add(owner);return w.toByteArray();
 }
 static byte[] fixtureTransform(byte[] data){
  ClassReader r=new ClassReader(data);ClassWriter w=new ClassWriter(r,ClassWriter.COMPUTE_FRAMES|ClassWriter.COMPUTE_MAXS);
  r.accept(new ClassVisitor(Opcodes.ASM9,w){
   @Override public MethodVisitor visitMethod(int access,String name,String desc,String sig,String[] ex){
    MethodVisitor v=super.visitMethod(access,name,desc,sig,ex);
    if(!"()V".equals(desc)||!(name.equals("createPlayer")||name.equals("connectPlayer")||name.equals("updateCamera")))return v;
    return new MethodVisitor(Opcodes.ASM9,v){
     @Override public void visitCode(){super.visitCode();Label normal=new Label();
      visitMethodInsn(Opcodes.INVOKESTATIC,"evercore/spectator/FixtureHooks",name.equals("updateCamera")?"renderObserver":"blockSpawn","()Z",false);
      visitJumpInsn(Opcodes.IFEQ,normal);visitInsn(Opcodes.RETURN);visitLabel(normal);
     }
    };
   }
  },ClassReader.EXPAND_FRAMES);return w.toByteArray();
 }
}
package evercore.spectator;
import org.objectweb.asm.*;
import java.util.zip.*;
public final class ServerBindAudit {
 public static void main(String[] args)throws Exception{
  try(ZipFile z=new ZipFile(args[0])){
   for(String n:new String[]{"zombie/core/raknet/UdpEngine","zombie/network/GameServer","zombie/network/ServerOptions"}){
    System.out.println("CLASS "+n);
    try(var in=z.getInputStream(z.getEntry(n+".class"))){
     new ClassReader(in).accept(new ClassVisitor(Opcodes.ASM9){
      public MethodVisitor visitMethod(int a,String name,String desc,String s,String[] x){
       if(n.endsWith("UdpEngine")&&!name.equals("<init>")||n.endsWith("GameServer")&&!name.matches("main|open|start")||n.endsWith("ServerOptions")&&!name.matches("init|<init>|initOptions"))return null;
       return new MethodVisitor(Opcodes.ASM9){
        public void visitMethodInsn(int o,String own,String nm,String d,boolean itf){
         if(nm.matches("(?i).*bind.*|.*serverip.*|.*ipaddress.*|init|startup|.*port.*|setcachedir|.*upnp.*")&&own.startsWith("zombie/"))System.out.println(name+" CALL "+own+"."+nm+d);
        }
        public void visitFieldInsn(int o,String own,String nm,String desc){if(nm.matches("(?i)ip|ipCommandline|.*port.*|.*upnp.*|.*public.*|open|.*rcon.*"))System.out.println(name+" FIELD "+own+"."+nm+":"+desc);}
        public void visitLdcInsn(Object value){if(value instanceof String s&&s.matches("(?i)-ip|-nosteam|-cachedir=|-port|-udpport|-servername|UPnP|RCONPassword|RCONPort|Public|Open"))System.out.println(name+" CONST "+s);}
       };
      }
     },ClassReader.SKIP_DEBUG|ClassReader.SKIP_FRAMES);
    }
   }
  }
 }
}

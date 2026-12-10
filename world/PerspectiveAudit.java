package evercore.spectator;
import org.objectweb.asm.*;
import java.util.*;
import java.util.zip.*;

public final class PerspectiveAudit {
 public static void main(String[] args)throws Exception{
  try(ZipFile vp=new ZipFile(args[0])){
   for(String n:List.of("viewpoint/addons/CameraClaims","viewpoint/addons/CameraClaims$Camera","viewpoint/addons/CameraClaims$Viewing","viewpoint/addons/CameraHub","viewpoint/camera/AddonLayers","viewpoint/ViewFeed","viewpoint/Patch_CameraTarget","viewpoint/core/CameraShot")){
    ZipEntry e=vp.getEntry(n+".class");if(e==null)continue;
    System.out.println("CLASS "+n);
    try(var in=vp.getInputStream(e)){
     new ClassReader(in).accept(new ClassVisitor(Opcodes.ASM9){
      public MethodVisitor visitMethod(int a,String name,String desc,String s,String[] x){
       if(!name.matches("(?i).*pose.*|.*claim.*|.*target.*|.*capture.*|.*eye.*|.*view.*|.*follow.*|.*take.*|.*camera.*|.*apply.*|.*request.*|.*close.*"))return null;
       System.out.println("  "+name+desc);
       return new MethodVisitor(Opcodes.ASM9){
        public void visitParameter(String name,int access){System.out.println("    param "+name);}
        public void visitLocalVariable(String name,String desc,String sig,Label start,Label end,int idx){if(idx<14)System.out.println("    local "+idx+" "+name);}
        public void visitMethodInsn(int o,String own,String nm,String d,boolean itf){if(own.startsWith("zombie/")||own.startsWith("viewpoint/"))System.out.println("    game "+own+"."+nm+d);}
       };
      }
     },ClassReader.SKIP_FRAMES);
    }
   }
  }
 }
}
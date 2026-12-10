package evercore.spectator.bootstrap;
import java.io.*;
import java.nio.file.*;
import java.security.*;
import java.util.*;
import java.util.jar.*;
public final class InstallTest {
 static int n;
 static void check(boolean b,String s){if(!b)throw new AssertionError(s);n++;System.out.println("PASS "+s);}
 static void reject(byte[] data,Path p,String h,String msg)throws Exception{
  try{VerifiedInstall.stage(new ByteArrayInputStream(data),p,h);throw new AssertionError(msg);}catch(IOException ok){check(true,msg);}
 }
 public static void main(String[] args)throws Exception{
  Path root=Path.of(args[0]);Files.createDirectory(root);
  ByteArrayOutputStream buf=new ByteArrayOutputStream();
  try(JarOutputStream z=new JarOutputStream(buf)){z.putNextEntry(new JarEntry("evercore/spectator/runtime/Main.class"));z.write(new byte[]{1,2,3});z.closeEntry();}
  byte[] data=buf.toByteArray();String hash=HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(data));
  reject(data,root,"","unpinned release refused");
  reject(data,root,"0".repeat(64),"wrong hash refused");
  check(!Files.exists(root.resolve("EVERCORE-SpectatorRuntime.jar")),"invalid download leaves no jar");
  VerifiedInstall.stage(new ByteArrayInputStream(data),root,hash);
  Path jar=root.resolve("EVERCORE-SpectatorRuntime.jar");
  check(Arrays.equals(data,Files.readAllBytes(jar)),"verified artifact atomically staged");
  reject(new byte[]{0},root,hash,"invalid update refused");
  check(Arrays.equals(data,Files.readAllBytes(jar)),"existing artifact unchanged");
  byte[] bad={1,2,3};String h=HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bad));
  reject(bad,root,h,"non-jar refused");
  try(var stream=Files.list(root)){check(stream.count()==1,"temporary downloads cleaned");}
  check(Main.status().equals("UNAVAILABLE")&&Main.install().equals("UNAVAILABLE"),"no published runtime blocks install");
  System.out.println("INSTALL_TESTS="+n+"; no live downloads or execution");
 }
}

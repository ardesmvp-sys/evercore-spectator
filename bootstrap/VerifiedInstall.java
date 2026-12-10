package evercore.spectator.bootstrap;
import java.io.*;
import java.nio.file.*;
import java.security.*;
import java.util.HexFormat;

public final class VerifiedInstall {
 static final long MAX_BYTES=16*1024*1024;
 // Only a release-specific, build-pinned digest may authorize a download.
 public static void stage(InputStream input,Path root,String expected) throws IOException {
  if(expected==null||!expected.matches("[a-f0-9]{64}"))throw new IOException("UNPINNED_RELEASE");
  Path base=root.toAbsolutePath().normalize();
  Files.createDirectories(base);
  if(!base.toRealPath().equals(base))throw new IOException("UNSAFE_PATH");
  Path dest=base.resolve("EVERCORE-SpectatorRuntime.jar"),tmp=Files.createTempFile(base,".download-",".tmp");
  try{
   MessageDigest hash;
   try{hash=MessageDigest.getInstance("SHA-256");}catch(NoSuchAlgorithmException e){throw new IOException(e);}
   long count=0;
   try(OutputStream out=Files.newOutputStream(tmp)){
    byte[] buf=new byte[8192];int n;
    while((n=input.read(buf))!=-1){count+=n;if(count>MAX_BYTES)throw new IOException("TOO_LARGE");hash.update(buf,0,n);out.write(buf,0,n);}
   }
   if(!MessageDigest.isEqual(HexFormat.of().parseHex(expected),hash.digest()))throw new IOException("HASH_MISMATCH");
   if(Files.exists(dest,LinkOption.NOFOLLOW_LINKS)&&!Files.isRegularFile(dest,LinkOption.NOFOLLOW_LINKS))throw new IOException("UNSAFE_DESTINATION");
   try(java.util.jar.JarFile jar=new java.util.jar.JarFile(tmp.toFile())){
    if(jar.getEntry("evercore/spectator/runtime/Main.class")==null)throw new IOException("WRONG_ARTIFACT");
   }
   Files.move(tmp,dest,StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);
  }finally{Files.deleteIfExists(tmp);}
 }
}

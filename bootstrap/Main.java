package evercore.spectator.bootstrap;
import java.nio.file.*;
import java.net.*;
import java.net.http.*;
import java.time.Duration;
import java.util.concurrent.atomic.AtomicReference;
import se.krka.kahlua.integration.annotations.LuaMethod;
import zombie.ZomboidFileSystem;

public final class Main {
 // No production-ready runtime exists yet. Set the exact digest at build time only
 // after native MP tests and a verified published release. Never accept a URL/hash from Lua.
 private static final String VERSION="0.5.0-lab";
 private static final String RUNTIME_SHA256="";
 private static final String RELEASE="https://github.com/ardesmvp-sys/evercore-spectator/releases/download/v"+VERSION+"/EVERCORE-SpectatorRuntime.jar";
 private static final AtomicReference<String> state=new AtomicReference<>("UNAVAILABLE");
 public static void main(String[] args){System.out.println("[EVERCORE Spectator] bootstrap "+VERSION+"; native runtime unavailable; gameplay unchanged");}
 @LuaMethod(name="evercoreSpectatorBootstrapStatus",global=true)
 public static String status(){return state.get();}
 @LuaMethod(name="evercoreSpectatorInstall",global=true)
 public static String install(){
  if(!RUNTIME_SHA256.matches("[a-f0-9]{64}"))return "UNAVAILABLE";
  if(!state.compareAndSet("UNAVAILABLE","DOWNLOADING")&&!state.compareAndSet("FAILED","DOWNLOADING"))return state.get();
  final Path destination=Path.of(ZomboidFileSystem.instance.getCacheDir(),"EVERCORE","Spectator","verified-runtime");
  Thread t=new Thread(()->{
   try{
    HttpClient client=HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).followRedirects(HttpClient.Redirect.NEVER).build();
    URI uri=URI.create(RELEASE);
    for(int redirects=0;redirects<4;redirects++){
     if(!"https".equals(uri.getScheme())||uri.getUserInfo()!=null||uri.getPort()!=-1||!java.util.Set.of("github.com","release-assets.githubusercontent.com","objects.githubusercontent.com").contains(uri.getHost()))throw new java.io.IOException("UNSAFE_URL");
     var response=client.send(HttpRequest.newBuilder(uri).timeout(Duration.ofSeconds(30)).GET().build(),HttpResponse.BodyHandlers.ofInputStream());
     try(var body=response.body()){
      if(response.statusCode()==200){VerifiedInstall.stage(body,destination,RUNTIME_SHA256);state.set("STAGED_REVIEW_REQUIRED");return;}
      if(response.statusCode()!=301&&response.statusCode()!=302&&response.statusCode()!=303&&response.statusCode()!=307&&response.statusCode()!=308)throw new java.io.IOException("HTTP");
      uri=uri.resolve(response.headers().firstValue("location").orElseThrow());
     }
    }
    throw new java.io.IOException("REDIRECT_LIMIT");
   }catch(Exception e){state.set("FAILED");System.out.println("[EVERCORE Spectator] runtime download failed: "+e.getClass().getSimpleName());}
  },"evercore-spectator-install");t.setDaemon(true);t.start();return state.get();
 }
}

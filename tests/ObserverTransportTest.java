package evercore.spectator;

import java.io.*;
import java.net.*;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;
import static evercore.spectator.Spectator.*;

// Loopback-only synthetic transport test. NOT a Project Zomboid protocol implementation.
public final class ObserverTransportTest {
    private static int passed;
    private static UUID id(){return UUID.randomUUID();}
    private static void check(boolean b,String name){if(!b)throw new AssertionError(name);passed++;System.out.println("PASS "+name);}
    private static String view(Optional<View> v){return v.map(x->"VIEW "+x.name()).orElse("NO_TARGET");}
    private static String request(DataOutputStream out,DataInputStream in,String op)throws IOException{out.writeUTF(op);out.flush();return in.readUTF();}
    public static void main(String[] args)throws Exception{
        if(args.length!=1)throw new IllegalArgumentException("Dedicated empty test directory required");
        Path root=Path.of(args[0]);Files.createDirectory(root);
        UUID project=id(),season=id(),account=id();long death=1000000;
        Identity identity=new Identity(project,season,account,"76561198000000001");
        Admission a=new Admission(identity,true,true);
        Spectator gate=Spectator.initialize(project,season,root.resolve("fixture.bin"));
        UUID life=gate.reserveLife(a,death-100);gate.confirmLife(a,life,death-100);gate.death(identity,life,death);
        AtomicLong time=new AtomicLong(death);
        AtomicReference<Admission> admission=new AtomicReference<>(a);
        UUID t1=id(),t2=id(),hidden=id(),admin=id();
        Target first=new Target(project,season,id(),t1,"Alive1",true,true,false,TargetRole.PLAYER);
        Target second=new Target(project,season,id(),t2,"Alive2",true,true,false,TargetRole.PLAYER);
        Target staff=new Target(project,season,id(),hidden,"HiddenStaff",true,true,true,TargetRole.PLAYER);
        Target visibleAdmin=new Target(project,season,id(),admin,"VisibleAdmin",true,true,false,TargetRole.ADMIN);
        AtomicReference<List<Target>> actors=new AtomicReference<>(List.of(first,second,staff,visibleAdmin));
        String fixtureAuth=id().toString();
        ExecutorService worker=Executors.newSingleThreadExecutor();
        try(ServerSocket server=new ServerSocket(0,4,InetAddress.getLoopbackAddress())){
            server.setSoTimeout(5000);
            Future<?> handling=worker.submit(()->{
                try(Socket socket=server.accept();DataInputStream in=new DataInputStream(socket.getInputStream());DataOutputStream out=new DataOutputStream(socket.getOutputStream())){
                    socket.setSoTimeout(5000);
                    if(!fixtureAuth.equals(in.readUTF())){out.writeUTF("DENIED");out.flush();return;}
                    UUID session=gate.open(admission.get(),time.get());out.writeUTF("SPECTATOR");out.flush();
                    try{
                        for(int n=0;n<40;n++){
                            String line=in.readUTF();String op=line.startsWith("select " )?"select":line;
                            String response;
                            if(!gate.allows(session,admission.get(),time.get(),op))response="DENIED";
                            else response=switch(op){
                                case "status"->"LIMBO "+gate.status(admission.get(),time.get()).remainingMillis();
                                case "roster"->String.join(",",gate.roster(session,admission.get(),time.get(),actors.get()).stream().map(View::name).sorted().toList());
                                case "select"->{try{yield view(gate.select(session,admission.get(),time.get(),UUID.fromString(line.substring(7)),actors.get()));}catch(IllegalArgumentException ex){yield "DENIED";}}
                                case "next"->view(gate.cycle(session,admission.get(),time.get(),1,actors.get()));
                                case "previous"->view(gate.cycle(session,admission.get(),time.get(),-1,actors.get()));
                                case "close"->"CLOSED";
                                default->"DENIED";
                            };
                            out.writeUTF(response);out.flush();
                            if("CLOSED".equals(response))break;
                        }
                    }finally{gate.close(session);}
                }catch(EOFException end){/* ordinary fixture disconnect */}
                catch(IOException e){throw new UncheckedIOException(e);}
            });
            try(Socket client=new Socket(InetAddress.getLoopbackAddress(),server.getLocalPort());
                DataInputStream in=new DataInputStream(client.getInputStream());DataOutputStream out=new DataOutputStream(client.getOutputStream())){
                client.setSoTimeout(5000);
                check(server.getInetAddress().isLoopbackAddress(),"loopback-only listener");
                check(request(out,in,fixtureAuth).equals("SPECTATOR"),"observer handshake");
                check(actors.get().size()==4,"mock world actor count unchanged on join");
                check(request(out,in,"status").equals("LIMBO "+COOLDOWN),"server authoritative timer");
                check(request(out,in,"roster").equals("Alive1,Alive2"),"no administrator or hidden staff transmitted");
                check(request(out,in,"select "+t1).equals("VIEW Alive1"),"select approved target");
                check(request(out,in,"next").equals("VIEW Alive2"),"switch target over TCP");
                check(request(out,in,"previous").equals("VIEW Alive1"),"previous target over TCP");
                check(request(out,in,"select "+hidden).equals("NO_TARGET"),"hidden target selection denied");
                check(request(out,in,"select "+admin).equals("NO_TARGET"),"visible administrator selection denied");
                for(String op:List.of("spawn","attack","teleport","free_camera","admin"))check(request(out,in,op).equals("DENIED"),"reject network "+op);
                actors.set(List.of(second,staff,visibleAdmin));
                check(request(out,in,"select "+t1).equals("NO_TARGET"),"disconnected target unavailable");
                check(request(out,in,"next").equals("VIEW Alive2"),"remaining target selected");
                actors.set(List.of(staff,visibleAdmin));
                check(request(out,in,"next").equals("NO_TARGET"),"no eligible target");
                admission.set(new Admission(identity,true,false));
                check(request(out,in,"next").equals("DENIED"),"revocation blocks network commands");
            }
            handling.get(6,TimeUnit.SECONDS);
        }finally{worker.shutdownNow();}
        System.out.println("LOOPBACK_CHECKS="+passed+"; PZ_NETWORK=NOT_TESTED; SIMULATED_ACTORS_ONLY");
    }
}
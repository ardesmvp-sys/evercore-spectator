package evercore.spectator;

import java.io.*;
import java.nio.file.*;
import java.util.*;

public final class Spectator {
    public static final long COOLDOWN = 168L * 3600 * 1000;
    public enum Mode { DENIED, NEW_LIFE, RESERVED, LIVING, LIMBO }
    public record Identity(UUID project, UUID season, UUID account, String steamId) {
        public Identity {
            Objects.requireNonNull(project); Objects.requireNonNull(season); Objects.requireNonNull(account);
            if (steamId == null || !steamId.matches("[0-9]{17}")) throw new IllegalArgumentException("SteamID64");
        }
    }
    // Inputs from trusted server adapters only. This class is not a network authentication service.
    public record Admission(Identity identity, boolean verified, boolean allowed, boolean administrator) {
        public Admission(Identity identity,boolean verified,boolean allowed){this(identity,verified,allowed,false);}
    }
    // Role must be resolved from authoritative server/project permissions, never from client flags.
    public enum TargetRole { PLAYER, ADMIN, UNKNOWN }
    public record Target(UUID project, UUID season, UUID account, UUID life, String name,
                         boolean alive, boolean connected, boolean hiddenStaff, TargetRole role) {}
    public record Status(Mode mode, long remainingMillis, UUID life) {}
    public record View(UUID life, String name) {}
    private enum Phase { RESERVED, LIVING, DEAD }
    private record Life(Identity identity, UUID id, Phase phase, long deadline) {}
    private record Session(Identity identity, UUID selectedLife, boolean administrator) {}
    private final UUID project, season;
    private final Path file;
    private Map<UUID,Life> lives;
    private final Map<UUID,Session> sessions = new HashMap<>();
    private boolean failed;

    public Spectator(UUID project, UUID season, Path file) throws IOException {
        this.project=Objects.requireNonNull(project); this.season=Objects.requireNonNull(season);
        this.file=file.toAbsolutePath(); this.lives=load();
    }
    // Explicit one-time bootstrap, never automatically recreate missing state on restart.
    public static Spectator initialize(UUID project, UUID season, Path file)throws IOException {
        Path p=file.toAbsolutePath(); Files.createDirectories(p.getParent());
        try(DataOutputStream d=new DataOutputStream(Files.newOutputStream(p,StandardOpenOption.CREATE_NEW,StandardOpenOption.WRITE))){
            d.writeInt(0x45434C32);writeId(d,project);writeId(d,season);d.writeInt(0);
        }
        return new Spectator(project,season,p);
    }
    private boolean scoped(Identity i) { return i != null && project.equals(i.project()) && season.equals(i.season()); }
    private boolean admitted(Admission a) {
        if(failed || a==null || !a.verified() || !a.allowed() || !scoped(a.identity())) return false;
        Life l=lives.get(a.identity().account());
        if(l!=null && !l.identity().equals(a.identity())) return false;
        return lives.values().stream().noneMatch(x->!x.identity().account().equals(a.identity().account()) && x.identity().steamId().equals(a.identity().steamId()));
    }
    public synchronized Status status(Admission a, long now) {
        if(now<0 || !admitted(a)) return new Status(Mode.DENIED,0,null);
        Life l=lives.get(a.identity().account());
        if(l==null) return new Status(Mode.NEW_LIFE,0,null);
        if(l.phase()==Phase.RESERVED)return new Status(Mode.RESERVED,0,l.id());
        if(l.phase()==Phase.LIVING)return new Status(Mode.LIVING,0,l.id());
        long remaining=Math.max(0,l.deadline()-now);
        return new Status(remaining>0?Mode.LIMBO:Mode.NEW_LIFE,remaining,l.id());
    }
    // Invoke only at the server's serialized, authorized creation boundary.
    // Once reserved, the same life ID must be used for retry/reconciliation, not a second spawn.
    public synchronized UUID reserveLife(Admission a, long now) throws IOException {
        if(status(a,now).mode()!=Mode.NEW_LIFE) throw new IllegalStateException("NEW_LIFE_DENIED");
        UUID life=UUID.randomUUID();
        Map<UUID,Life> next=new HashMap<>(lives);
        next.put(a.identity().account(),new Life(a.identity(),life,Phase.RESERVED,0));
        persist(next); closeFor(a.identity()); return life;
    }
    // A trusted engine callback must confirm the same reservation, only after actual creation.
    public synchronized boolean confirmLife(Admission a,UUID life,long now)throws IOException{
        Status st=status(a,now);
        if(st.mode()!=Mode.RESERVED || !Objects.equals(st.life(),life))return false;
        Map<UUID,Life> next=new HashMap<>(lives);
        next.put(a.identity().account(),new Life(a.identity(),life,Phase.LIVING,0));persist(next);return true;
    }
    // Caller must confirm death from the trusted game server, not from a snapshot or client packet.
    public synchronized boolean death(Identity i, UUID life, long occurredAt) throws IOException {
        if(failed || !scoped(i) || life==null || occurredAt<0 || occurredAt>Long.MAX_VALUE-COOLDOWN) return false;
        Life l=lives.get(i.account());
        if(l==null || !l.identity().equals(i) || !l.id().equals(life) || l.phase()!=Phase.LIVING) return false;
        Map<UUID,Life> next=new HashMap<>(lives);
        next.put(i.account(),new Life(i,life,Phase.DEAD,occurredAt+COOLDOWN));
        persist(next); return true;
    }
    public synchronized UUID open(Admission a,long now) {
        if(status(a,now).mode()!=Mode.LIMBO) throw new IllegalStateException("SPECTATOR_DENIED");
        closeFor(a.identity());
        UUID session=UUID.randomUUID(); sessions.put(session,new Session(a.identity(),null,false)); return session;
    }
    // Administrative observation never changes life state or grants additional admin capabilities.
    public synchronized UUID openAdmin(Admission a,long now){
        if(now<0 || !admitted(a) || !a.administrator())throw new IllegalStateException("ADMIN_SPECTATOR_DENIED");
        closeFor(a.identity());UUID session=UUID.randomUUID();sessions.put(session,new Session(a.identity(),null,true));return session;
    }
    private void closeFor(Identity i){sessions.entrySet().removeIf(x->x.getValue().identity().equals(i));}
    public synchronized void close(UUID session){sessions.remove(session);}
    private Session valid(UUID id,Admission a,long now){
        Session s=sessions.get(id);
        if(s==null || a==null || !s.identity().equals(a.identity())) throw new IllegalStateException("SESSION_DENIED");
        if(s.administrator() ? now<0 || !admitted(a) || !a.administrator() : status(a,now).mode()!=Mode.LIMBO){sessions.remove(id);throw new IllegalStateException("SESSION_EXPIRED");}
        return s;
    }
    private List<Target> eligible(Collection<Target> roster,Identity viewer){
        Map<UUID,Target> unique=new HashMap<>();Set<UUID> duplicate=new HashSet<>();
        for(Target t:roster){
            if(t==null || t.life()==null || t.account()==null || t.name()==null || t.name().isBlank() || t.name().length()>100) continue;
            if(!project.equals(t.project()) || !season.equals(t.season()) || t.account().equals(viewer.account())) continue;
            // Conflicting duplicate life records fail closed, including hidden/dead records.
            if(unique.putIfAbsent(t.life(),t)!=null) duplicate.add(t.life());
        }
        return unique.values().stream().filter(t->!duplicate.contains(t.life()) && t.alive() && t.connected() && !t.hiddenStaff() && t.role()==TargetRole.PLAYER)
                .sorted(Comparator.comparing(Target::life)).toList();
    }
    public synchronized List<View> roster(UUID id,Admission a,long now,Collection<Target> roster){
        Session s=valid(id,a,now);
        return eligible(roster,s.identity()).stream().map(t->new View(t.life(),t.name())).toList();
    }
    public synchronized Optional<View> select(UUID id,Admission a,long now,UUID requestedLife,Collection<Target> roster){
        Session s=valid(id,a,now);
        Optional<Target> t=eligible(roster,s.identity()).stream().filter(x->x.life().equals(requestedLife)).findFirst();
        sessions.put(id,new Session(s.identity(),t.map(Target::life).orElse(null),s.administrator()));
        return t.map(x->new View(x.life(),x.name()));
    }
    public synchronized Optional<View> current(UUID id,Admission a,long now,Collection<Target> roster){
        Session s=valid(id,a,now);
        return select(id,a,now,s.selectedLife(),roster);
    }
    public synchronized Optional<View> cycle(UUID id,Admission a,long now,int direction,Collection<Target> roster){
        if(direction!=1 && direction!=-1) throw new IllegalArgumentException("DIRECTION");
        Session s=valid(id,a,now); List<Target> list=eligible(roster,s.identity());
        if(list.isEmpty()){sessions.put(id,new Session(s.identity(),null,s.administrator()));return Optional.empty();}
        int index=-1;for(int n=0;n<list.size();n++)if(list.get(n).life().equals(s.selectedLife()))index=n;
        int next=index<0?(direction>0?0:list.size()-1):Math.floorMod(index+direction,list.size());
        return select(id,a,now,list.get(next).life(),roster);
    }
    // Only observer protocol messages, no generic gameplay packet relay.
    public synchronized boolean allows(UUID id,Admission a,long now,String operation){
        try{valid(id,a,now);return Set.of("status","roster","select","next","previous","close").contains(operation);}
        catch(IllegalStateException|NullPointerException e){return false;}
    }
    private Map<UUID,Life> load() throws IOException {
        Map<UUID,Life> out=new HashMap<>();
        if(!Files.exists(file,LinkOption.NOFOLLOW_LINKS)) throw new IOException("STATE_MISSING");
        if(!Files.isRegularFile(file,LinkOption.NOFOLLOW_LINKS) || Files.size(file)>32_000_000) throw new IOException("STATE_INVALID");
        try(DataInputStream d=new DataInputStream(new BufferedInputStream(Files.newInputStream(file)))){
            if(d.readInt()!=0x45434C32 || !readId(d).equals(project) || !readId(d).equals(season))throw new IOException("STATE_SCOPE");
            int n=d.readInt();if(n<0||n>100000)throw new IOException("STATE_SIZE");
            Set<String> steam=new HashSet<>();
            for(int j=0;j<n;j++){
                UUID account=readId(d);Identity i=new Identity(project,season,account,d.readUTF());UUID life=readId(d);int ordinal=d.readUnsignedByte();if(ordinal>=Phase.values().length)throw new IOException("STATE_PHASE");Phase phase=Phase.values()[ordinal];long until=d.readLong();
                if((phase==Phase.DEAD && until<COOLDOWN)||(phase!=Phase.DEAD && until!=0)||!steam.add(i.steamId())||out.putIfAbsent(account,new Life(i,life,phase,until))!=null)throw new IOException("STATE_RECORD");
            }
            if(d.read()!=-1)throw new IOException("STATE_TRAILING");
        }catch(IllegalArgumentException e){throw new IOException("STATE_INVALID",e);}
        return out;
    }
    private void persist(Map<UUID,Life> next) throws IOException {
        Path tmp=null;
        try{
            if(next.size()>100000)throw new IOException("STATE_LIMIT");
            Files.createDirectories(file.getParent());tmp=Files.createTempFile(file.getParent(),".limbo-",".tmp");
            try(FileOutputStream f=new FileOutputStream(tmp.toFile());DataOutputStream d=new DataOutputStream(new BufferedOutputStream(f))){
                d.writeInt(0x45434C32);writeId(d,project);writeId(d,season);d.writeInt(next.size());
                for(Life l:next.values()){writeId(d,l.identity().account());d.writeUTF(l.identity().steamId());writeId(d,l.id());d.writeByte(l.phase().ordinal());d.writeLong(l.deadline());}
                d.flush();f.getChannel().force(true);
            }
            Files.move(tmp,file,StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);lives=next;
        }catch(IOException e){failed=true;sessions.clear();throw e;}
        finally{if(tmp!=null)Files.deleteIfExists(tmp);}
    }
    private static UUID readId(DataInputStream d)throws IOException{return new UUID(d.readLong(),d.readLong());}
    private static void writeId(DataOutputStream d,UUID id)throws IOException{d.writeLong(id.getMostSignificantBits());d.writeLong(id.getLeastSignificantBits());}
}
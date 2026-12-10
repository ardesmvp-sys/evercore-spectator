package evercore.spectator;
import java.util.*;
import java.util.function.Function;
import zombie.characters.IsoPlayer;
import zombie.network.GameServer;
import zombie.network.ServerMap;
import zombie.network.ServerLOS;
import zombie.iso.IsoGridSquare;
import zombie.iso.IsoObject;
import static evercore.spectator.ObserverWorld.*;

/** Native read-only diagnostic adapter. Caller must run on the isolated B42 server tick.
 * Resolves only a previously authorized life; never creates or loads a player or chunk.
 * ServerLOS.isCouldSee is conservative diagnostic input, not a proof of exact client visibility.
 * No external network or production deployment until visibility/role/runtime audit is complete.
 */
public final class B42WorldSource implements Source {
 private final Function<UUID,IsoPlayer> resolve;
 public B42WorldSource(Function<UUID,IsoPlayer> resolve){this.resolve=Objects.requireNonNull(resolve);}
 private IsoPlayer eligible(UUID life){
  IsoPlayer p=resolve.apply(life);
  if(p==null||!p.isAlive()||!GameServer.isPlayerConnected(p)||p.getRole()==null||!"player".equalsIgnoreCase(p.getRole().getName()))return null;
  return p;
 }
 public Optional<Pose> pose(UUID life){
  IsoPlayer p=eligible(life);
  // Only position is validated in this diagnostic stage. Actual eye/head orientation is pending.
  return p==null?Optional.empty():Optional.of(new Pose(p.getX(),p.getY(),p.getZ(),0,0));
 }
 public List<Tile> visibleLoadedTiles(UUID life,int radius){
  IsoPlayer p=eligible(life);
  if(p==null||radius<0||radius>5||ServerMap.instance==null||ServerLOS.instance==null)return List.of();
  int cx=(int)Math.floor(p.getX()),cy=(int)Math.floor(p.getY()),z=(int)Math.floor(p.getZ());
  List<Tile> out=new ArrayList<>();
  for(int dx=-radius;dx<=radius;dx++)for(int dy=-radius;dy<=radius;dy++){
   IsoGridSquare square=ServerMap.instance.getGridSquare(cx+dx,cy+dy,z);
   if(square==null||!ServerLOS.instance.isCouldSee(p,square))continue;
   IsoObject floor=square.getFloor();if(floor==null||floor.getSprite()==null)continue;
   String name=floor.getSprite().getName();
   if(name!=null&&name.length()<=128)out.add(new Tile(square.getX(),square.getY(),square.getZ(),name));
  }
  return eligible(life)==p?List.copyOf(out):List.of();
 }
}

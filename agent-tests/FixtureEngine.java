package evercore.spectator;
public final class FixtureEngine {
 public int actors,normalCameraTicks,connections;
 public void createPlayer(){actors++;}
 public void connectPlayer(){actors++;connections++;}
 public void updateCamera(){normalCameraTicks++;}
}

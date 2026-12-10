package evercore.spectator;
import java.util.*;
import viewpoint.api.AddonCamera;
import viewpoint.api.camera.ViewControl;
import viewpoint.api.view.ViewMode;
import static evercore.spectator.ObserverWorld.Perspective;

/** Uses Viewpoint's public mode-control API; no free camera claim, no game input. */
public final class ViewpointModeAdapter implements AutoCloseable {
 private final ViewControl control;
 public ViewpointModeAdapter(AddonCamera camera){control=Objects.requireNonNull(camera.view());}
 public boolean request(Perspective mode){
  Objects.requireNonNull(mode);
  if(!control.held())return false;
  control.request(mode==Perspective.FIRST_PERSON?ViewMode.FIRST_PERSON:ViewMode.ISOMETRIC);
  return true; // requested, not proof of actual renderer switch
 }
 public void close(){control.close();}
}

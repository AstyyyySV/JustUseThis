package baritone.silentaim;

import com.mathelord.eclipse.aim.AimAngles;
import com.mathelord.eclipse.aim.AimSmoothingProfile;
import com.mathelord.eclipse.aim.SilentAimRequest;
import com.mathelord.eclipse.aim.SilentAimSystem;
import com.mathelord.eclipse.aim.SmoothingMode;
import meteordevelopment.meteorclient.MeteorClient;
import meteordevelopment.meteorclient.events.render.Render3DEvent;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.util.math.MathHelper;

public final class SilentAimBridge {
   private static final String OWNER = "baritone";
   private static final int PRIORITY = 70;
   private static final long REQUEST_TIMEOUT_NANOS = 150000000L;
   private static final SilentAimBridge INSTANCE = new SilentAimBridge();
   private static boolean installed;
   private static AimAngles targetAngles;
   private static boolean blockInteract;
   private static long lastRequestNanos;

   private SilentAimBridge() {
   }

   public static void install() {
      if (!installed) {
         MeteorClient.EVENT_BUS.subscribe(INSTANCE);
         installed = true;
      }
   }

   public static boolean requestLook(float yaw, float pitch, boolean blockInteract) {
      if (MeteorClient.mc.player == null) {
         return false;
      } else {
         targetAngles = new AimAngles(yaw, MathHelper.clamp(pitch, -90.0F, 90.0F));
         SilentAimBridge.blockInteract = blockInteract;
         lastRequestNanos = System.nanoTime();
         apply(null);
         return true;
      }
   }

   public static void clear() {
      targetAngles = null;
      lastRequestNanos = 0L;
      SilentAimSystem.get().clearOwner("baritone");
   }

   @EventHandler
   private void onRender(Render3DEvent event) {
      apply(event);
   }

   private static void apply(Render3DEvent event) {
      if (MeteorClient.mc.player != null && targetAngles != null) {
         if (System.nanoTime() - lastRequestNanos > 150000000L) {
            clear();
         } else {
            SilentAimSystem.get()
               .apply(
                  event,
                  SilentAimRequest.builder("baritone", targetAngles)
                     .priority(70)
                     .smoothingProfile(profile())
                     .targetResponse(blockInteract ? 30.0 : 20.0)
                     .rotationMultiplier(blockInteract ? 2.4 : 1.55)
                     .shortestYawPath(true)
                     .build()
               );
         }
      }
   }

   private static AimSmoothingProfile profile() {
      return !blockInteract ? AimSmoothingProfile.fastHuman() : new AimSmoothingProfile(SmoothingMode.Humanized, 1.0, 180.0, 90.0, 0.35, 0.04);
   }
}

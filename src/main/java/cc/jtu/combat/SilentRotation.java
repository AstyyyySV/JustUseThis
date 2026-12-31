package cc.jtu.combat;

import net.minecraft.client.MinecraftClient;
import net.minecraft.util.math.MathHelper;

/**
 * A rotation the player entity uses while the world ticks (movement, gliding, rocket boost and the movement packet)
 * without moving the camera. The camera values are put back right after the entity tick.
 */
public final class SilentRotation {
   private static final MinecraftClient mc = MinecraftClient.getInstance();

   private static float yaw;
   private static float pitch;
   private static int ttl;
   private static boolean applied;
   private static boolean moveFix;
   private static float cameraYaw;
   private static float cameraPitch;

   private SilentRotation() {}

   /** Holds the rotation for the next couple of ticks; call again every tick to keep it. */
   public static void set(float newYaw, float newPitch) {
      yaw = newYaw;
      pitch = MathHelper.clamp(newPitch, -90.0F, 90.0F);
      ttl = 2;
   }

   /** Moves towards a rotation by at most maxStep degrees, starting from what is currently held. */
   public static void turn(float goalYaw, float goalPitch, float maxStep) {
      float fromYaw = yaw(), fromPitch = pitch();
      set(fromYaw + MathHelper.clamp(MathHelper.wrapDegrees(goalYaw - fromYaw), -maxStep, maxStep),
            fromPitch + MathHelper.clamp(goalPitch - fromPitch, -maxStep, maxStep));
   }

   public static boolean active() {
      return ttl > 0;
   }

   /** The yaw movement really uses: the held one, or the camera's. */
   public static float yaw() {
      return ttl > 0 ? yaw : mc.player.getYaw();
   }

   public static float pitch() {
      return ttl > 0 ? pitch : mc.player.getPitch();
   }

   public static void clear() {
      ttl = 0;
      moveFix = false;
   }

   /** Keys keep following the camera while the held rotation differs from it. */
   public static void moveFix(boolean on) {
      moveFix = on;
   }

   /** Degrees to add to the key direction, or 0 when there is nothing to correct. */
   static float moveOffset() {
      return moveFix && applied ? MathHelper.wrapDegrees(cameraYaw - yaw) : 0.0F;
   }

   /** Before the entities tick. */
   public static void apply() {
      if (ttl <= 0 || applied || mc.player == null || !Access.allowed()) return;
      cameraYaw = mc.player.getYaw();
      cameraPitch = mc.player.getPitch();
      mc.player.setYaw(yaw);
      mc.player.setPitch(pitch);
      applied = true;
   }

   /** After the entities tick. */
   public static void restore() {
      if (applied && mc.player != null) {
         mc.player.setYaw(cameraYaw);
         mc.player.setPitch(cameraPitch);
         // The tick stored the held rotation as "last"; without this the camera would swing between the two.
         mc.player.lastYaw = cameraYaw;
         mc.player.lastPitch = cameraPitch;
      }
      applied = false;
      if (ttl > 0) ttl--;
   }
}

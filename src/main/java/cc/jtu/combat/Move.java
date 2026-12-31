package cc.jtu.combat;

import cc.jtu.mixin.InputAccessor;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.input.Input;
import net.minecraft.util.PlayerInput;
import net.minecraft.util.math.Vec2f;

/**
 * Movement requests of the combat modules. They are merged into the keyboard input once per tick, so the camera is
 * never touched and your own keys keep priority over the strafe.
 */
public final class Move {
   private static int forward;
   private static int side;
   private static boolean sprint;
   private static int strafeTicks;
   private static int jumpTicks;
   private static int releaseForward;
   private static int holdBack;
   private static int sneakDelay;
   private static int sneakTicks;
   private static int noSprint;

   private Move() {}

   /** forward: -1, 0 or 1. side: 1 is left, -1 is right. Lasts two ticks unless renewed. */
   public static void strafe(int forwardKey, int sideKey, boolean sprinting) {
      forward = forwardKey;
      side = sideKey;
      sprint = sprinting;
      strafeTicks = 2;
   }

   public static void jump() {
      jumpTicks = 1;
   }

   public static void releaseForward(int ticks) {
      releaseForward = Math.max(releaseForward, ticks);
   }

   public static void holdBack(int ticks) {
      holdBack = Math.max(holdBack, ticks);
   }

   public static void sneak(int delay, int ticks) {
      sneakDelay = delay;
      sneakTicks = Math.max(sneakTicks, ticks);
   }

   public static void noSprint(int ticks) {
      noSprint = Math.max(noSprint, ticks);
   }

   public static void clear() {
      strafeTicks = jumpTicks = releaseForward = holdBack = sneakTicks = sneakDelay = noSprint = 0;
   }

   public static void apply(Input input) {
      MinecraftClient mc = MinecraftClient.getInstance();
      float offset = SilentRotation.moveOffset();
      if (strafeTicks + jumpTicks + releaseForward + holdBack + sneakTicks + noSprint == 0 && offset == 0.0F) return;
      if (mc.player == null || mc.currentScreen != null || !Access.allowed()) {
         clear();
         return;
      }
      PlayerInput keys = input.playerInput;
      boolean up = keys.forward(), down = keys.backward(), left = keys.left(), right = keys.right();
      boolean jump = keys.jump(), sneak = keys.sneak(), run = keys.sprint();
      if (strafeTicks > 0) {
         strafeTicks--;
         if (!left && !right) {
            left = side > 0;
            right = side < 0;
         }
         if (forward > 0 && !down) up = true;
         else if (forward < 0) {
            up = false;
            down = true;
         }
         if (sprint && up && !down) run = true;
      }
      if (releaseForward > 0) {
         releaseForward--;
         up = false;
         run = false;
      }
      if (holdBack > 0) {
         holdBack--;
         up = false;
         down = true;
         run = false;
      }
      if (sneakDelay > 0) sneakDelay--;
      else if (sneakTicks > 0) {
         sneakTicks--;
         sneak = true;
         run = false;
      }
      if (jumpTicks > 0) {
         jumpTicks--;
         jump = true;
      }
      if (noSprint > 0) {
         noSprint--;
         run = false;
         mc.player.setSprinting(false);
      }
      if (offset != 0.0F && (up != down || left != right)) {
         // Direction of the keys relative to the camera (clockwise), moved to be relative to the held rotation.
         double wanted = Math.atan2((right ? 1 : 0) - (left ? 1 : 0), (up ? 1 : 0) - (down ? 1 : 0)) + Math.toRadians(offset);
         up = Math.cos(wanted) > 0.38;
         down = Math.cos(wanted) < -0.38;
         right = Math.sin(wanted) > 0.38;
         left = Math.sin(wanted) < -0.38;
         if (!up) run = false;
      }
      input.playerInput = new PlayerInput(up, down, left, right, jump, sneak, run);
      float x = (left ? 1.0F : 0.0F) - (right ? 1.0F : 0.0F);
      float z = (up ? 1.0F : 0.0F) - (down ? 1.0F : 0.0F);
      ((InputAccessor) input).setMovementVector(new Vec2f(x, z).normalize());
   }
}

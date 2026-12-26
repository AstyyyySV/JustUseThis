package cc.mochi.combat;

import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.client.MinecraftClient;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

/**
 * Camera aim shared by the combat modules, called once per frame.
 * Clean: straight, eased, no overshoot. Smooth: soft follow. Cinematic: moves like a hand on a mouse, with a reaction
 * time, a slight arc, a small overshoot and tiny corrections. Flick: jumps straight onto the point.
 */
public final class AimController {
   public static final String[] STYLES = {"Clean", "Smooth", "Cinematic", "Flick"};

   private static final MinecraftClient mc = MinecraftClient.getInstance();

   private float yawSpeed;
   private float pitchSpeed;
   private long last;
   private long reactUntil;
   private float arc;
   private float tempo = 1.0F;
   private Vec3d previous;

   public void reset() {
      yawSpeed = pitchSpeed = 0.0F;
      last = 0L;
      previous = null;
   }

   /** Degrees between the camera and the point. */
   public static float angleTo(Vec3d point) {
      float[] to = Combat.rotationTo(point);
      return (float) Math.hypot(MathHelper.wrapDegrees(to[0] - mc.player.getYaw()), to[1] - mc.player.getPitch());
   }

   /** smoothness: 1 (snappy) to 10 (slow). maxSpeed in degrees per second. */
   public void aim(Vec3d point, String style, float maxSpeed, float smoothness, boolean vertical) {
      long now = System.nanoTime();
      float seconds = last == 0L ? 0.016F : Math.min(0.1F, (now - last) / 1.0E9F);
      last = now;
      if (previous == null || previous.squaredDistanceTo(point) > 6.25) {
         // A new thing to look at.
         ThreadLocalRandom random = ThreadLocalRandom.current();
         reactUntil = now + random.nextLong(70_000_000L, 150_000_000L);
         arc = (float) random.nextDouble(0.08, 0.22) * (random.nextBoolean() ? 1 : -1);
         tempo = (float) random.nextDouble(0.85, 1.15);
      }
      previous = point;
      float[] to = Combat.rotationTo(point);
      double dx = point.x - mc.player.getX(), dz = point.z - mc.player.getZ();
      // Right above or below the point the horizontal angle is meaningless and would spin the camera.
      float yaw = dx * dx + dz * dz < 0.16 ? 0.0F : MathHelper.wrapDegrees(to[0] - mc.player.getYaw());
      float pitch = vertical ? to[1] - mc.player.getPitch() : 0.0F;
      float error = (float) Math.hypot(yaw, pitch);
      float limit = maxSpeed * seconds;
      smoothness = Math.max(1.0F, smoothness);

      switch (style) {
         case "Flick" -> turn(yaw, pitch);
         case "Smooth" -> {
            if (error < 0.05F) return;
            float eased = error * (1.0F - (float) Math.exp(-seconds * 45.0F / smoothness));
            float part = Math.min(eased, limit) / error;
            turn(yaw * part, pitch * part);
         }
         case "Cinematic" -> {
            if (now < reactUntil) return;
            float omega = Math.max(6.0F, 22.0F - smoothness * 1.8F) * tempo;
            // Curve the path while far away, the way a wrist does.
            float bend = arc * MathHelper.clamp((error - 4.0F) / 40.0F, 0.0F, 1.0F);
            float goalYaw = yaw - pitch * bend, goalPitch = pitch + yaw * bend;
            int steps = Math.max(1, (int) Math.ceil(seconds / 0.008F));
            float step = seconds / steps;
            float movedYaw = 0.0F, movedPitch = 0.0F;
            for (int i = 0; i < steps; i++) {
               // Slightly under-damped, so it passes the mark a little and comes back.
               yawSpeed += (omega * omega * (goalYaw - movedYaw) - 1.5F * omega * yawSpeed) * step;
               pitchSpeed += (omega * omega * (goalPitch - movedPitch) - 1.5F * omega * pitchSpeed) * step;
               movedYaw += yawSpeed * step;
               movedPitch += pitchSpeed * step;
            }
            float tremor = error < 8.0F ? 0.05F : 0.0F;
            double t = now / 1.0E9;
            movedYaw += tremor * (float) (Math.sin(t * 23.0) + 0.5 * Math.sin(t * 61.0));
            movedPitch += tremor * (float) (Math.cos(t * 19.0) + 0.5 * Math.sin(t * 47.0)) * 0.6F;
            turn(MathHelper.clamp(movedYaw, -limit, limit), MathHelper.clamp(movedPitch, -limit, limit));
         }
         default -> {
            float omega = 2.0F / (0.022F * smoothness);
            float x = omega * seconds;
            float decay = 1.0F / (1.0F + x + 0.48F * x * x + 0.235F * x * x * x);
            float yawTemp = (yawSpeed - omega * yaw) * seconds;
            float pitchTemp = (pitchSpeed - omega * pitch) * seconds;
            yawSpeed = (yawSpeed - omega * yawTemp) * decay;
            pitchSpeed = (pitchSpeed - omega * pitchTemp) * decay;
            turn(MathHelper.clamp(yaw + (yawTemp - yaw) * decay, -limit, limit),
                  MathHelper.clamp(pitch + (pitchTemp - pitch) * decay, -limit, limit));
         }
      }
   }

   private static void turn(float yaw, float pitch) {
      // Same path as the mouse (which counts 0.15 degrees per unit), so the camera interpolates normally.
      mc.player.changeLookDirection(yaw / 0.15, pitch / 0.15);
   }
}

package cc.mochi.combat;

import net.minecraft.client.MinecraftClient;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

/** "Cinematic" camera movement: eases in and out, stable at any frame rate, never overshoots far. */
public final class CameraSpring {
   private float yawSpeed;
   private float pitchSpeed;
   private long last;

   public void reset() {
      yawSpeed = 0.0F;
      pitchSpeed = 0.0F;
      last = 0L;
   }

   /** Call once per frame while aiming. */
   public void aim(Vec3d point, float smoothness, float maxSpeed, boolean vertical) {
      var player = MinecraftClient.getInstance().player;
      long now = System.nanoTime();
      float seconds = last == 0L ? 0.016F : Math.min(0.1F, (now - last) / 1.0E9F);
      last = now;
      float[] to = Combat.rotationTo(point);
      double dx = point.x - player.getX(), dz = point.z - player.getZ();
      // Right above or below the point the horizontal angle is meaningless and would spin the camera.
      float yaw = dx * dx + dz * dz < 0.16 ? 0.0F : MathHelper.wrapDegrees(to[0] - player.getYaw());
      float pitch = vertical ? to[1] - player.getPitch() : 0.0F;

      float omega = 2.0F / (0.03F * Math.max(1.0F, smoothness));
      float x = omega * seconds;
      float decay = 1.0F / (1.0F + x + 0.48F * x * x + 0.235F * x * x * x);
      float yawTemp = (yawSpeed - omega * yaw) * seconds;
      float pitchTemp = (pitchSpeed - omega * pitch) * seconds;
      yawSpeed = (yawSpeed - omega * yawTemp) * decay;
      pitchSpeed = (pitchSpeed - omega * pitchTemp) * decay;
      float limit = maxSpeed * seconds;
      float stepYaw = MathHelper.clamp(yaw + (yawTemp - yaw) * decay, -limit, limit);
      float stepPitch = MathHelper.clamp(pitch + (pitchTemp - pitch) * decay, -limit, limit);
      // Same path as the mouse (which counts 0.15 degrees per unit), so the camera interpolates normally.
      player.changeLookDirection(stepYaw / 0.15, stepPitch / 0.15);
   }
}

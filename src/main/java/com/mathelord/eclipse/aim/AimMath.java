package com.mathelord.eclipse.aim;

import net.minecraft.util.math.Vec3d;
import net.minecraft.client.network.ClientPlayerEntity;

public final class AimMath {
   private AimMath() {
   }

   public static AimAngles currentAngles(ClientPlayerEntity player) {
      return player == null ? new AimAngles(0.0F, 0.0F) : new AimAngles(player.getYaw(), player.getPitch()).clamped();
   }

   public static AimAngles anglesTo(ClientPlayerEntity player, Vec3d point) {
      if (player != null && point != null) {
         double deltaX = point.x - player.getX();
         double deltaZ = point.z - player.getZ();
         double deltaY = point.y - (player.getY() + player.getStandingEyeHeight());
         float yaw = (float)(Math.toDegrees(Math.atan2(deltaZ, deltaX)) - 90.0);
         double horizontal = Math.hypot(deltaX, deltaZ);
         float pitch = (float)(-Math.toDegrees(Math.atan2(deltaY, horizontal)));
         return new AimAngles(yaw, pitch).clamped();
      } else {
         return new AimAngles(0.0F, 0.0F);
      }
   }

   public static Vec3d worldMovement(double sideways, double forward, float yaw) {
      double radians = Math.toRadians(yaw);
      double cos = Math.cos(radians);
      double sin = Math.sin(radians);
      return new Vec3d(sideways * cos - forward * sin, 0.0, forward * cos + sideways * sin);
   }

   public static double clamp(double value, double min, double max) {
      return Math.max(min, Math.min(max, value));
   }
}

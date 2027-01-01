package com.mathelord.eclipse.aim;

import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.MathHelper;

public record AimAngles(float yaw, float pitch) {
   public AimAngles clamped() {
      return new AimAngles(MathHelper.wrapDegrees(this.yaw), MathHelper.clamp(this.pitch, -90.0F, 90.0F));
   }

   public AimAngles clampedPitch() {
      return new AimAngles(this.yaw, MathHelper.clamp(this.pitch, -90.0F, 90.0F));
   }

   public Vec3d direction() {
      double yawRad = Math.toRadians(this.yaw);
      double pitchRad = Math.toRadians(this.pitch);
      double pitchCos = Math.cos(pitchRad);
      return new Vec3d(-Math.sin(yawRad) * pitchCos, -Math.sin(pitchRad), Math.cos(yawRad) * pitchCos);
   }
}

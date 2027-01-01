package com.mathelord.eclipse.aim;

import net.minecraft.entity.Entity;
import net.minecraft.util.math.Vec3d;
import net.minecraft.client.option.GameOptions;
import net.minecraft.util.math.MathHelper;
import net.minecraft.client.network.ClientPlayerEntity;

public final class StrafeAimAssist {
   private static final double MIN_STRAFE_BOOST_SPEED = 0.03;
   private static final double STRAFE_REFERENCE_SPEED = 0.215;

   private StrafeAimAssist() {
   }

   public static StrafeAimAssist.Result plan(
      ClientPlayerEntity player, GameOptions options, Entity targetEntity, AimAngles current, AimAngles target, StrafeAimAssist.Settings settings
   ) {
      if (player != null && current != null && target != null && settings != null && settings.enabled()) {
         Vec3d movement = movement(player, options, current);
         double multiplier = multiplier(player, targetEntity, current, target, movement, settings.boost());
         double catchup = catchupStrength(current, target, movement);
         double targetResponse = settings.targetResponse(catchup);
         double debugStrength = debugStrength(multiplier, settings.boost(), movement);
         return new StrafeAimAssist.Result(movement, targetResponse, multiplier, debugStrength);
      } else {
         return StrafeAimAssist.Result.inactive(settings);
      }
   }

   public static Vec3d movement(ClientPlayerEntity player, GameOptions options, AimAngles current) {
      if (player != null && current != null) {
         Vec3d velocity = player.getVelocity();
         double velocitySpeed = Math.hypot(velocity.x, velocity.z);
         if (velocitySpeed >= 0.03) {
            return new Vec3d(velocity.x, 0.0, velocity.z);
         } else {
            double forward = player.input != null
               ? player.input.getMovementInput().y
               : axis(options != null && options.forwardKey.isPressed(), options != null && options.backKey.isPressed());
            double sideways = player.input != null
               ? player.input.getMovementInput().x
               : axis(options != null && options.leftKey.isPressed(), options != null && options.rightKey.isPressed());
            double inputMagnitude = Math.hypot(forward, sideways);
            return inputMagnitude < 1.0E-6 ? Vec3d.ZERO : AimMath.worldMovement(sideways / inputMagnitude, forward / inputMagnitude, current.yaw());
         }
      } else {
         return Vec3d.ZERO;
      }
   }

   private static double multiplier(ClientPlayerEntity player, Entity targetEntity, AimAngles current, AimAngles target, Vec3d movement, double boost) {
      double movementSpeed = Math.hypot(movement.x, movement.z);
      if (movementSpeed < 1.0E-6) {
         return 1.0;
      } else {
         Vec3d movementDirection = new Vec3d(movement.x / movementSpeed, 0.0, movement.z / movementSpeed);
         double targetYaw = Math.toRadians(target.yaw());
         Vec3d aimForward = new Vec3d(-Math.sin(targetYaw), 0.0, Math.cos(targetYaw));
         double forwardAlignment = Math.abs(AimMath.clamp(movementDirection.dotProduct(aimForward), -1.0, 1.0));
         double strafeFactor = Math.sqrt(Math.max(0.0, 1.0 - forwardAlignment * forwardAlignment));
         double movementFactor = MathHelper.clamp(movementSpeed / 0.215, 0.0, 1.0);
         double yawCatchup = MathHelper.clamp(Math.abs(MathHelper.wrapDegrees(target.yaw() - current.yaw())) / 45.0, 0.0, 1.0);
         double orbitPressure = orbitPressure(player, targetEntity, current, target, movement);
         double boostFactor = MathHelper.clamp(strafeFactor * movementFactor * (1.0 + yawCatchup + orbitPressure), 0.0, 5.0);
         return 1.0 + boost * boostFactor;
      }
   }

   private static double catchupStrength(AimAngles current, AimAngles target, Vec3d movement) {
      if (movement.lengthSquared() < 1.0E-6) {
         return 0.0;
      } else {
         double yawDelta = Math.abs(MathHelper.wrapDegrees(target.yaw() - current.yaw()));
         double movementFactor = MathHelper.clamp(Math.hypot(movement.x, movement.z) / 0.215, 0.0, 1.0);
         return MathHelper.clamp(yawDelta / 60.0 * movementFactor, 0.0, 1.0);
      }
   }

   private static double orbitPressure(ClientPlayerEntity player, Entity targetEntity, AimAngles current, AimAngles target, Vec3d movement) {
      if (player != null && targetEntity != null) {
         Vec3d toTarget = new Vec3d(targetEntity.getX() - player.getX(), 0.0, targetEntity.getZ() - player.getZ());
         double distance = toTarget.length();
         double movementSpeed = Math.hypot(movement.x, movement.z);
         if (!(distance < 1.0E-6) && !(movementSpeed < 1.0E-6)) {
            Vec3d targetDirection = toTarget.multiply(1.0 / distance);
            Vec3d movementDirection = movement.multiply(1.0 / movementSpeed);
            double radialAlignment = AimMath.clamp(movementDirection.dotProduct(targetDirection), -1.0, 1.0);
            double tangential = Math.sqrt(Math.max(0.0, 1.0 - radialAlignment * radialAlignment));
            double closeRange = MathHelper.clamp((3.2 - distance) / 2.2, 0.0, 1.0);
            double yawDelta = MathHelper.clamp(Math.abs(MathHelper.wrapDegrees(target.yaw() - current.yaw())) / 35.0, 0.0, 1.0);
            return tangential * closeRange * (0.75 + yawDelta);
         } else {
            return 0.0;
         }
      } else {
         return 0.0;
      }
   }

   private static double debugStrength(double multiplier, double boost, Vec3d movement) {
      if (movement.lengthSquared() < 1.0E-6) {
         return 0.0;
      } else {
         double maxBoost = Math.max(0.001, boost * 5.0);
         return MathHelper.clamp(Math.max(0.0, multiplier - 1.0) / maxBoost, 0.0, 1.0);
      }
   }

   private static double axis(boolean positive, boolean negative) {
      if (positive == negative) {
         return 0.0;
      } else {
         return positive ? 1.0 : -1.0;
      }
   }

   public record Result(Vec3d movement, double targetResponse, double rotationMultiplier, double debugStrength) {
      private static StrafeAimAssist.Result inactive(StrafeAimAssist.Settings settings) {
         double response = settings == null ? 0.0 : settings.baseTargetResponse();
         return new StrafeAimAssist.Result(Vec3d.ZERO, response, 1.0, 0.0);
      }
   }

   public record Settings(boolean enabled, double boost, double baseTargetResponse, double strafeTargetResponse) {
      public Settings(boolean enabled, double boost, double baseTargetResponse, double strafeTargetResponse) {
         boost = Math.max(0.0, boost);
         baseTargetResponse = Math.max(0.0, baseTargetResponse);
         strafeTargetResponse = Math.max(baseTargetResponse, strafeTargetResponse);
         this.enabled = enabled;
         this.boost = boost;
         this.baseTargetResponse = baseTargetResponse;
         this.strafeTargetResponse = strafeTargetResponse;
      }

      double targetResponse(double catchupStrength) {
         return this.baseTargetResponse + (this.strafeTargetResponse - this.baseTargetResponse) * MathHelper.clamp(catchupStrength, 0.0, 1.0);
      }
   }
}

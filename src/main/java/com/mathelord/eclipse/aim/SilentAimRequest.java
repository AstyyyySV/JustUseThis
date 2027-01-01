package com.mathelord.eclipse.aim;

import net.minecraft.util.math.Vec3d;
import net.minecraft.client.network.ClientPlayerEntity;

public record SilentAimRequest(
   String owner,
   int priority,
   AimAngles targetAngles,
   Vec3d targetPoint,
   AimSmoothingProfile smoothingProfile,
   double targetResponse,
   double rotationMultiplier,
   boolean shortestYawPath,
   AimDebugMode debugMode,
   Vec3d debugMovement,
   double debugStrength,
   boolean decoupled,
   boolean globalDecoupledAllowed
) {
   public SilentAimRequest(
      String owner,
      int priority,
      AimAngles targetAngles,
      Vec3d targetPoint,
      AimSmoothingProfile smoothingProfile,
      double targetResponse,
      double rotationMultiplier,
      boolean shortestYawPath,
      AimDebugMode debugMode,
      Vec3d debugMovement,
      double debugStrength,
      boolean decoupled,
      boolean globalDecoupledAllowed
   ) {
      owner = owner != null && !owner.isBlank() ? owner : "unknown";
      targetAngles = targetAngles == null ? new AimAngles(0.0F, 0.0F) : (shortestYawPath ? targetAngles.clamped() : targetAngles.clampedPitch());
      smoothingProfile = smoothingProfile == null ? AimSmoothingProfile.instant() : smoothingProfile.sanitized();
      targetResponse = Math.max(0.0, targetResponse);
      rotationMultiplier = Math.max(0.0, rotationMultiplier);
      debugMode = debugMode == null ? AimDebugMode.Off : debugMode;
      debugMovement = debugMovement == null ? Vec3d.ZERO : debugMovement;
      debugStrength = Math.max(0.0, Math.min(1.0, debugStrength));
      this.owner = owner;
      this.priority = priority;
      this.targetAngles = targetAngles;
      this.targetPoint = targetPoint;
      this.smoothingProfile = smoothingProfile;
      this.targetResponse = targetResponse;
      this.rotationMultiplier = rotationMultiplier;
      this.shortestYawPath = shortestYawPath;
      this.debugMode = debugMode;
      this.debugMovement = debugMovement;
      this.debugStrength = debugStrength;
      this.decoupled = decoupled;
      this.globalDecoupledAllowed = globalDecoupledAllowed;
   }

   public static SilentAimRequest.Builder builder(String owner, AimAngles targetAngles) {
      return new SilentAimRequest.Builder(owner, targetAngles);
   }

   public static SilentAimRequest.Builder toPoint(String owner, ClientPlayerEntity player, Vec3d point) {
      return builder(owner, AimMath.anglesTo(player, point)).targetPoint(point);
   }

   public static final class Builder {
      private final String owner;
      private final AimAngles targetAngles;
      private int priority;
      private Vec3d targetPoint;
      private AimSmoothingProfile smoothingProfile = AimSmoothingProfile.instant();
      private double targetResponse = 18.0;
      private double rotationMultiplier = 1.0;
      private boolean shortestYawPath = true;
      private AimDebugMode debugMode = AimDebugMode.Off;
      private Vec3d debugMovement = Vec3d.ZERO;
      private double debugStrength;
      private boolean decoupled;
      private boolean globalDecoupledAllowed = true;

      private Builder(String owner, AimAngles targetAngles) {
         this.owner = owner;
         this.targetAngles = targetAngles;
      }

      public SilentAimRequest.Builder priority(int priority) {
         this.priority = priority;
         return this;
      }

      public SilentAimRequest.Builder targetPoint(Vec3d targetPoint) {
         this.targetPoint = targetPoint;
         return this;
      }

      public SilentAimRequest.Builder smoothingProfile(AimSmoothingProfile smoothingProfile) {
         this.smoothingProfile = smoothingProfile;
         return this;
      }

      public SilentAimRequest.Builder targetResponse(double targetResponse) {
         this.targetResponse = targetResponse;
         return this;
      }

      public SilentAimRequest.Builder rotationMultiplier(double rotationMultiplier) {
         this.rotationMultiplier = rotationMultiplier;
         return this;
      }

      public SilentAimRequest.Builder shortestYawPath(boolean shortestYawPath) {
         this.shortestYawPath = shortestYawPath;
         return this;
      }

      public SilentAimRequest.Builder debug(AimDebugMode mode, Vec3d movement, double strength) {
         this.debugMode = mode;
         this.debugMovement = movement;
         this.debugStrength = strength;
         return this;
      }

      public SilentAimRequest.Builder decoupled(boolean decoupled) {
         this.decoupled = decoupled;
         return this;
      }

      public SilentAimRequest.Builder globalDecoupledAllowed(boolean globalDecoupledAllowed) {
         this.globalDecoupledAllowed = globalDecoupledAllowed;
         return this;
      }

      public SilentAimRequest build() {
         return new SilentAimRequest(
            this.owner,
            this.priority,
            this.targetAngles,
            this.targetPoint,
            this.smoothingProfile,
            this.targetResponse,
            this.rotationMultiplier,
            this.shortestYawPath,
            this.debugMode,
            this.debugMovement,
            this.debugStrength,
            this.decoupled,
            this.globalDecoupledAllowed
         );
      }
   }
}

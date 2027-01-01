package com.mathelord.eclipse.aim;

public record AimSmoothingProfile(SmoothingMode mode, double speed, double maxYawStep, double maxPitchStep, double snapThreshold, double jitter) {
   public static AimSmoothingProfile instant() {
      return new AimSmoothingProfile(SmoothingMode.Instant, 1.0, 180.0, 90.0, 180.0, 0.0);
   }

   public static AimSmoothingProfile fastHuman() {
      return new AimSmoothingProfile(SmoothingMode.Humanized, 0.78, 74.0, 58.0, 2.2, 0.45);
   }

   public static AimSmoothingProfile clutchHuman() {
      return new AimSmoothingProfile(SmoothingMode.Humanized, 0.86, 96.0, 76.0, 2.6, 0.18);
   }

   public AimSmoothingProfile sanitized() {
      return new AimSmoothingProfile(
         this.mode == null ? SmoothingMode.Instant : this.mode,
         clamp(this.speed, 0.05, 1.0),
         clamp(this.maxYawStep, 1.0, 180.0),
         clamp(this.maxPitchStep, 1.0, 90.0),
         clamp(this.snapThreshold, 0.0, 30.0),
         clamp(this.jitter, 0.0, 2.5)
      );
   }

   private static double clamp(double value, double min, double max) {
      return Math.max(min, Math.min(max, value));
   }
}

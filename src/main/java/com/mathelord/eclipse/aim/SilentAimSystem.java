package com.mathelord.eclipse.aim;

import java.util.concurrent.ThreadLocalRandom;
import meteordevelopment.meteorclient.MeteorClient;
import meteordevelopment.meteorclient.events.render.Render3DEvent;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.util.math.Vec3d;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.math.MathHelper;
import net.minecraft.client.network.ClientPlayerEntity;

public final class SilentAimSystem {
   private static final double NANOS_TO_SECONDS = 1.0E-9;
   private static final double MIN_VISIBLE_DELTA = 0.001;
   private static final double MIN_FRAME_TIME = 0.004166666666666667;
   private static final double MAX_FRAME_TIME = 0.05;
   private static final double MAX_STEP_TO_DEGREES_PER_SECOND = 20.0;
   private static final double MOUSE_STEP_SCALE = 0.15;
   private static final double MIN_MOUSE_STEP = 1.0E-4;
   private static final double DECOUPLED_INDICATOR_DEADZONE = 0.15;
   private static final double DECOUPLED_INDICATOR_MIN_LENGTH = 8.0;
   private static final double DECOUPLED_INDICATOR_MAX_LENGTH = 22.0;
   private static final double DECOUPLED_INDICATOR_SCREEN_SCALE = 34.0;
   private static final int DECOUPLED_INDICATOR_SHADOW_COLOR = -1778384896;
   private static final int DECOUPLED_INDICATOR_COLOR = -346042881;
   private static final double HUMAN_DRIFT_RESPONSE = 10.0;
   private static final double HUMAN_DRIFT_MIN_INTERVAL = 0.08;
   private static final double HUMAN_DRIFT_MAX_INTERVAL = 0.18;
   private static final double SPEED_MOD_RESPONSE = 5.5;
   private static final double SPEED_MOD_MIN_INTERVAL = 0.15;
   private static final double SPEED_MOD_MAX_INTERVAL = 0.4;
   private static final double RELEASE_ROTATION_MULTIPLIER = 2.4;
   private static final double RELEASE_MAX_CATCH_UP_BOOST = 1.2;
   private static final double RELEASE_CATCH_UP_FULL_DELTA = 45.0;
   private static final double RELEASE_COMPLETE_DELTA = 0.3;
   private static final AimSmoothingProfile RELEASE_PROFILE = new AimSmoothingProfile(SmoothingMode.EaseOut, 1.0, 180.0, 90.0, 0.0, 0.0);
   private static final SilentAimSystem INSTANCE = new SilentAimSystem();
   private String owner;
   private int priority;
   private boolean releasingToRealRotation;
   private float lastSilentYaw;
   private float lastSilentPitch;
   private boolean hasActiveSilentAim;
   private AimAngles frameTargetAngles;
   private long lastFrameNanos;
   private double yawMoveRemainder;
   private double pitchMoveRemainder;
   private double humanYawDrift;
   private double humanPitchDrift;
   private double targetHumanYawDrift;
   private double targetHumanPitchDrift;
   private double humanDriftTimer;
   private double speedModulator = 1.0;
   private double targetSpeedModulator = 1.0;
   private double speedModulatorTimer = 0.0;

   private SilentAimSystem() {
   }

   public static SilentAimSystem get() {
      return INSTANCE;
   }

   public AimAngles apply(SilentAimRequest request) {
      return this.apply(null, request);
   }

   public AimAngles apply(Render3DEvent event, SilentAimRequest request) {
      if (MeteorClient.mc.player != null && request != null && this.accept(request)) {
         boolean ownerChanged = this.owner != null && !request.owner().equals(this.owner);
         if (ownerChanged || this.releasingToRealRotation) {
            this.releasingToRealRotation = false;
            this.resetMotionState();
         }

         this.owner = request.owner();
         this.priority = request.priority();
         AimSmoothingProfile profile = request.smoothingProfile().sanitized();
         AimAngles appliedAngles;
         if (profile.mode() == SmoothingMode.Instant) {
            appliedAngles = this.targetAngles(this.currentAngles(MeteorClient.mc.player), request.targetAngles(), request.shortestYawPath());
         } else {
            double frameTime = this.frameTimeSeconds();
            AimAngles currentAngles = this.currentAngles(MeteorClient.mc.player);
            AimAngles frameTarget = this.smoothFrameTarget(request.targetAngles(), frameTime, request.targetResponse(), request.shortestYawPath());
            AimAngles humanTarget = this.applyHumanDrift(frameTarget, profile, frameTime);
            double effectiveMultiplier = request.rotationMultiplier() * this.tickSpeedModulator(profile, frameTime);
            AimAngles steppedAngles = this.step(currentAngles, humanTarget, profile, frameTime, effectiveMultiplier, request.shortestYawPath());
            appliedAngles = this.quantizeToMouseStep(currentAngles, steppedAngles, request.shortestYawPath());
         }

         this.applyClientAngles(MeteorClient.mc.player, appliedAngles, request.shortestYawPath(), this.shouldDecouple(request));
         this.renderDebug(event, request, appliedAngles);
         return appliedAngles;
      } else {
         return null;
      }
   }

   public void clearOwner(String owner) {
      if (owner != null && owner.equals(this.owner)) {
         this.beginReleaseToRealRotation();
      }
   }

   public boolean hasActiveSilentAim() {
      return this.hasActiveSilentAim;
   }

   public float getLastSilentYaw() {
      return this.lastSilentYaw;
   }

   public float getLastSilentPitch() {
      return this.lastSilentPitch;
   }

   public void clear() {
      this.clearImmediately();
   }

   @EventHandler
   private void onRender3d(Render3DEvent event) {
      this.updateReleaseToRealRotation();
   }

   private void beginReleaseToRealRotation() {
      if (!this.releasingToRealRotation) {
         DecoupledAimState dState = DecoupledAimState.get();
         if (MeteorClient.mc.player != null && this.hasActiveSilentAim && dState.isActive()) {
            this.releasingToRealRotation = true;
            this.resetMotionState();
         } else {
            this.clearImmediately();
         }
      }
   }

   private void updateReleaseToRealRotation() {
      if (this.releasingToRealRotation) {
         ClientPlayerEntity player = MeteorClient.mc.player;
         DecoupledAimState dState = DecoupledAimState.get();
         if (player != null && dState.isActive()) {
            double frameTime = this.frameTimeSeconds();
            AimAngles current = this.currentAngles(player);
            AimAngles target = dState.getVisualAngles();
            AimAngles steppedAngles = this.step(current, target, RELEASE_PROFILE, frameTime, this.releaseMultiplier(current, target), true);
            AimAngles appliedAngles = this.quantizeToMouseStep(current, steppedAngles, true);
            AimAngles continuousAngles = this.targetAngles(current, appliedAngles, true);
            this.writeClientAngles(player, continuousAngles);
            if (this.isReleaseComplete(continuousAngles, target)) {
               dState.clear();
               this.clearState();
            }
         } else {
            this.clearImmediately();
         }
      }
   }

   private boolean isReleaseComplete(AimAngles current, AimAngles target) {
      double threshold = Math.max(0.3, this.mouseStepDegrees() * 2.0);
      double yawDelta = Math.abs(this.yawDelta(current.yaw(), target.yaw(), true));
      double pitchDelta = Math.abs(target.pitch() - current.pitch());
      return Math.hypot(yawDelta, pitchDelta) <= threshold;
   }

   private double releaseMultiplier(AimAngles current, AimAngles target) {
      double yawDelta = Math.abs(this.yawDelta(current.yaw(), target.yaw(), true));
      double pitchDelta = Math.abs(target.pitch() - current.pitch());
      double catchUp = MathHelper.clamp(Math.hypot(yawDelta, pitchDelta) / 45.0, 0.0, 1.0);
      return 2.4 + catchUp * 1.2;
   }

   private void clearImmediately() {
      DecoupledAimState.get().clear();
      this.clearState();
   }

   private void clearState() {
      this.owner = null;
      this.priority = Integer.MIN_VALUE;
      this.releasingToRealRotation = false;
      this.hasActiveSilentAim = false;
      this.resetMotionState();
   }

   private boolean shouldDecouple(SilentAimRequest request) {
      return request.decoupled() || request.globalDecoupledAllowed() && DecoupledAimState.isGloballyEnabled();
   }

   private void resetMotionState() {
      this.frameTargetAngles = null;
      this.lastFrameNanos = 0L;
      this.yawMoveRemainder = 0.0;
      this.pitchMoveRemainder = 0.0;
      this.humanYawDrift = 0.0;
      this.humanPitchDrift = 0.0;
      this.targetHumanYawDrift = 0.0;
      this.targetHumanPitchDrift = 0.0;
      this.humanDriftTimer = 0.0;
      this.speedModulator = 1.0;
      this.targetSpeedModulator = 1.0;
      this.speedModulatorTimer = 0.0;
   }

   private boolean accept(SilentAimRequest request) {
      return this.owner == null || request.owner().equals(this.owner) || request.priority() >= this.priority;
   }

   private AimAngles step(AimAngles current, AimAngles target, AimSmoothingProfile profile, double frameTime, double multiplier, boolean shortestYawPath) {
      double yawDelta = this.yawDelta(current.yaw(), target.yaw(), shortestYawPath);
      double pitchDelta = target.pitch() - current.pitch();
      double totalDelta = Math.hypot(yawDelta, pitchDelta);
      if (totalDelta <= 0.001) {
         return target;
      } else {
         double speedMultiplier = Math.max(0.0, multiplier);
         double response = this.response(profile, totalDelta) * speedMultiplier;
         double blend = 1.0 - Math.exp(-response * frameTime);
         double maxYawMove = profile.maxYawStep() * 20.0 * frameTime * speedMultiplier;
         double maxPitchMove = profile.maxPitchStep() * 20.0 * frameTime * speedMultiplier;
         double yawMove = this.clamp(yawDelta * blend, -maxYawMove, maxYawMove);
         double pitchMove = this.clamp(pitchDelta * blend, -maxPitchMove, maxPitchMove);
         if (profile.mode() == SmoothingMode.Humanized && (Math.abs(yawMove) > 0.001 || Math.abs(pitchMove) > 0.001)) {
            ThreadLocalRandom rng = ThreadLocalRandom.current();
            yawMove *= 1.0 + rng.nextDouble(-0.13, 0.13);
            pitchMove *= 1.0 + rng.nextDouble(-0.1, 0.1);
         }

         return new AimAngles((float)(current.yaw() + yawMove), (float)(current.pitch() + pitchMove)).clampedPitch();
      }
   }

   private AimAngles applyHumanDrift(AimAngles target, AimSmoothingProfile profile, double frameTime) {
      if (profile.mode() == SmoothingMode.Humanized && !(profile.jitter() <= 0.0)) {
         this.humanDriftTimer -= frameTime;
         if (this.humanDriftTimer <= 0.0) {
            ThreadLocalRandom random = ThreadLocalRandom.current();
            double jitter = profile.jitter();
            this.targetHumanYawDrift = random.nextDouble(-jitter, jitter);
            this.targetHumanPitchDrift = random.nextDouble(-jitter * 0.65, jitter * 0.65);
            this.humanDriftTimer = random.nextDouble(0.08, 0.18);
         }

         double blend = 1.0 - Math.exp(-10.0 * frameTime);
         this.humanYawDrift = this.humanYawDrift + (this.targetHumanYawDrift - this.humanYawDrift) * blend;
         this.humanPitchDrift = this.humanPitchDrift + (this.targetHumanPitchDrift - this.humanPitchDrift) * blend;
         return new AimAngles((float)(target.yaw() + this.humanYawDrift), (float)(target.pitch() + this.humanPitchDrift)).clampedPitch();
      } else {
         this.humanYawDrift = 0.0;
         this.humanPitchDrift = 0.0;
         this.targetHumanYawDrift = 0.0;
         this.targetHumanPitchDrift = 0.0;
         this.humanDriftTimer = 0.0;
         return target;
      }
   }

   private double tickSpeedModulator(AimSmoothingProfile profile, double frameTime) {
      if (profile.mode() != SmoothingMode.Humanized) {
         return 1.0;
      } else {
         this.speedModulatorTimer -= frameTime;
         if (this.speedModulatorTimer <= 0.0) {
            ThreadLocalRandom rng = ThreadLocalRandom.current();
            this.targetSpeedModulator = rng.nextDouble(0.72, 1.28);
            this.speedModulatorTimer = rng.nextDouble(0.15, 0.4);
         }

         double blend = 1.0 - Math.exp(-5.5 * frameTime);
         this.speedModulator = this.speedModulator + (this.targetSpeedModulator - this.speedModulator) * blend;
         return this.speedModulator;
      }
   }

   private AimAngles quantizeToMouseStep(AimAngles current, AimAngles target, boolean shortestYawPath) {
      double mouseStep = this.mouseStepDegrees();
      if (mouseStep <= 1.0E-4) {
         return target;
      } else {
         double yawMove = this.yawDelta(current.yaw(), target.yaw(), shortestYawPath);
         double pitchMove = target.pitch() - current.pitch();
         double quantizedYawMove = this.quantizedMove(yawMove, this.yawMoveRemainder, mouseStep);
         double quantizedPitchMove = this.quantizedMove(pitchMove, this.pitchMoveRemainder, mouseStep);
         this.yawMoveRemainder += yawMove - quantizedYawMove;
         this.pitchMoveRemainder += pitchMove - quantizedPitchMove;
         this.yawMoveRemainder = this.clamp(this.yawMoveRemainder, -mouseStep, mouseStep);
         this.pitchMoveRemainder = this.clamp(this.pitchMoveRemainder, -mouseStep, mouseStep);
         return new AimAngles((float)(current.yaw() + quantizedYawMove), (float)(current.pitch() + quantizedPitchMove)).clampedPitch();
      }
   }

   private double quantizedMove(double move, double remainder, double mouseStep) {
      double accumulatedMove = move + remainder;
      return Math.round(accumulatedMove / mouseStep) * mouseStep;
   }

   private double mouseStepDegrees() {
      if (MeteorClient.mc.options == null) {
         return 0.0;
      } else {
         double sensitivity = (Double)MeteorClient.mc.options.getMouseSensitivity().getValue();
         double factor = sensitivity * 0.6 + 0.2;
         return factor * factor * factor * 8.0 * 0.15;
      }
   }

   private AimAngles smoothFrameTarget(AimAngles target, double frameTime, double response, boolean shortestYawPath) {
      if (this.frameTargetAngles == null) {
         this.frameTargetAngles = target;
         return target;
      } else {
         double yawDelta = this.yawDelta(this.frameTargetAngles.yaw(), target.yaw(), shortestYawPath);
         double pitchDelta = target.pitch() - this.frameTargetAngles.pitch();
         if (Math.hypot(yawDelta, pitchDelta) <= 0.001) {
            this.frameTargetAngles = target;
            return target;
         } else {
            double blend = 1.0 - Math.exp(-response * frameTime);
            this.frameTargetAngles = new AimAngles(
                  (float)(this.frameTargetAngles.yaw() + yawDelta * blend), (float)(this.frameTargetAngles.pitch() + pitchDelta * blend)
               )
               .clampedPitch();
            return this.frameTargetAngles;
         }
      }
   }

   private double response(AimSmoothingProfile profile, double totalDelta) {
      return switch (profile.mode()) {
         case Instant -> Double.POSITIVE_INFINITY;
         case Linear -> Math.max(7.0, profile.maxYawStep() * 1.4);
         case EaseOut -> 7.0 + profile.speed() * 7.5 + MathHelper.clamp(totalDelta / 90.0, 0.0, 1.0) * 2.0;
         case Humanized -> 7.0 + profile.speed() * 9.0 + MathHelper.clamp(totalDelta / 120.0, 0.0, 1.0) * 3.0;
      };
   }

   private double frameTimeSeconds() {
      long now = System.nanoTime();
      if (this.lastFrameNanos == 0L) {
         this.lastFrameNanos = now;
         return 0.004166666666666667;
      } else {
         double frameTime = (now - this.lastFrameNanos) * 1.0E-9;
         this.lastFrameNanos = now;
         return this.clamp(frameTime, 0.004166666666666667, 0.05);
      }
   }

   private AimAngles currentAngles(ClientPlayerEntity player) {
      return new AimAngles(player.getYaw(), player.getPitch()).clampedPitch();
   }

   private void applyClientAngles(ClientPlayerEntity player, AimAngles angles, boolean shortestYawPath, boolean decoupled) {
      DecoupledAimState dState = DecoupledAimState.get();
      if (decoupled) {
         dState.activate(player.getYaw(), player.getPitch());
      } else if (dState.isActive()) {
         dState.clear();
      }

      AimAngles current = this.currentAngles(player);
      AimAngles continuousAngles = this.targetAngles(current, angles, shortestYawPath);
      this.writeClientAngles(player, continuousAngles);
   }

   private void writeClientAngles(ClientPlayerEntity player, AimAngles angles) {
      player.setYaw(angles.yaw());
      player.setPitch(angles.pitch());
      this.lastSilentYaw = angles.yaw();
      this.lastSilentPitch = angles.pitch();
      this.hasActiveSilentAim = true;
   }

   public void renderDecoupledCrosshairIndicator(DrawContext drawContext) {
      DecoupledAimState dState = DecoupledAimState.get();
      if (drawContext != null) {
         if (MeteorClient.mc.player != null
            && MeteorClient.mc.options != null
            && !MeteorClient.mc.options.hudHidden
            && MeteorClient.mc.currentScreen == null) {
            if (this.hasActiveSilentAim && dState.isActive()) {
               SilentAimSystem.ScreenDirection direction = this.silentAimScreenDirection(dState.getVisualAngles());
               if (direction != null && !(direction.magnitude() < 0.15)) {
                  double length = this.clamp(direction.magnitude() * 34.0, 8.0, 22.0);
                  double centerX = drawContext.getScaledWindowWidth() * 0.5;
                  double centerY = drawContext.getScaledWindowHeight() * 0.5;
                  double endX = centerX + direction.x() * length;
                  double endY = centerY + direction.y() * length;
                  this.drawHudLine(drawContext, centerX, centerY, endX, endY, 3, -1778384896);
                  this.drawHudLine(drawContext, centerX, centerY, endX, endY, 1, -346042881);
               }
            }
         }
      }
   }

   private SilentAimSystem.ScreenDirection silentAimScreenDirection(AimAngles visualAngles) {
      Vec3d forward = visualAngles.direction().normalize();
      Vec3d right = new AimAngles(visualAngles.yaw() + 90.0F, 0.0F).direction().normalize();
      Vec3d up = right.crossProduct(forward).normalize();
      Vec3d silent = new AimAngles(this.lastSilentYaw, this.lastSilentPitch).direction().normalize();
      double cameraX = silent.dotProduct(right);
      double cameraY = -silent.dotProduct(up);
      double cameraZ = silent.dotProduct(forward);
      double screenX;
      double screenY;
      if (cameraZ > 0.01) {
         screenX = cameraX / cameraZ;
         screenY = cameraY / cameraZ;
      } else {
         screenX = cameraX;
         screenY = cameraY;
      }

      double magnitude = Math.hypot(screenX, screenY);
      if (magnitude >= 0.001) {
         return new SilentAimSystem.ScreenDirection(screenX / magnitude, screenY / magnitude, magnitude);
      } else {
         double yawDelta = MathHelper.wrapDegrees(this.lastSilentYaw - visualAngles.yaw());
         double pitchDelta = this.lastSilentPitch - visualAngles.pitch();
         magnitude = Math.hypot(yawDelta, pitchDelta);
         return magnitude < 0.001 ? null : new SilentAimSystem.ScreenDirection(yawDelta / magnitude, pitchDelta / magnitude, magnitude / 45.0);
      }
   }

   private void drawHudLine(DrawContext drawContext, double x1, double y1, double x2, double y2, int size, int color) {
      double dx = x2 - x1;
      double dy = y2 - y1;
      double length = Math.hypot(dx, dy);
      if (!(length <= 0.001)) {
         int steps = Math.max(1, (int)Math.ceil(length));
         int radius = Math.max(0, size / 2);

         for (int i = 0; i <= steps; i++) {
            double progress = (double)i / steps;
            int x = (int)Math.round(x1 + dx * progress);
            int y = (int)Math.round(y1 + dy * progress);
            drawContext.fill(x - radius, y - radius, x + radius + 1, y + radius + 1, color);
         }
      }
   }

   private AimAngles targetAngles(AimAngles current, AimAngles target, boolean shortestYawPath) {
      return !shortestYawPath
         ? target.clampedPitch()
         : new AimAngles(current.yaw() + MathHelper.wrapDegrees(target.yaw() - current.yaw()), target.pitch()).clampedPitch();
   }

   private double yawDelta(float currentYaw, float targetYaw, boolean shortestYawPath) {
      double delta = targetYaw - currentYaw;
      return shortestYawPath ? MathHelper.wrapDegrees(delta) : delta;
   }

   private void renderDebug(Render3DEvent event, SilentAimRequest request, AimAngles appliedAngles) {
      if (event != null) {
         switch (request.debugMode()) {
            case Off:
            default:
               break;
            case Holo:
               AimIndicatorRenderer.renderClientAim(event, appliedAngles, request.targetPoint());
               break;
            case VelocityArrow:
               AimIndicatorRenderer.renderVelocityArrow(event, request.targetAngles(), request.debugMovement(), request.debugStrength());
               break;
            case AimGap:
               AimIndicatorRenderer.renderAimGap(event, appliedAngles, request.targetAngles(), request.targetPoint());
               break;
            case TargetPulse:
               AimIndicatorRenderer.renderTargetPulse(event, request.targetPoint(), request.debugStrength());
               break;
            case OrbitRadar:
               AimIndicatorRenderer.renderOrbitRadar(event, request.targetAngles(), request.debugMovement(), request.debugStrength());
         }
      }
   }

   private double clamp(double value, double min, double max) {
      return Math.max(min, Math.min(max, value));
   }

   private record ScreenDirection(double x, double y, double magnitude) {
   }
}

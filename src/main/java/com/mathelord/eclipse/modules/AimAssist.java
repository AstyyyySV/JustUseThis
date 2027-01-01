package com.mathelord.eclipse.modules;

import com.mathelord.eclipse.combat.Access;
import com.mathelord.eclipse.EclipseAddon;
import com.mathelord.eclipse.aim.AimAngles;
import com.mathelord.eclipse.aim.AimDebugMode;
import com.mathelord.eclipse.aim.AimMath;
import com.mathelord.eclipse.aim.AimSmoothingProfile;
import com.mathelord.eclipse.aim.SilentAimRequest;
import com.mathelord.eclipse.aim.SilentAimSystem;
import com.mathelord.eclipse.aim.SmoothingMode;
import com.mathelord.eclipse.aim.VisibleAimPointResolver;
import com.mathelord.eclipse.hud.ModuleStatusReporter;
import meteordevelopment.meteorclient.events.render.Render3DEvent;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.settings.DoubleSetting.Builder;
import meteordevelopment.meteorclient.systems.friends.Friends;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.utils.entity.SortPriority;
import meteordevelopment.meteorclient.utils.entity.TargetUtils;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.client.network.ClientPlayerEntity;

public class AimAssist extends Module {
   private static final String AIM_OWNER = "aim-assist";
   private static final double TARGET_RESPONSE = 18.0;
   private static final double BODY_AIM_HEIGHT_RATIO = 0.55;
   private final SettingGroup sgGeneral = this.settings.getDefaultGroup();
   private final SettingGroup sgAim = this.settings.createGroup("Aim");
   private final SettingGroup sgSilentAim = this.settings.createGroup("Silent Aim");
   private final Setting<Double> range = this.sgGeneral
      .add(
         ((Builder)((Builder)new Builder().name("range")).description("The range at which players can be aimed at."))
            .defaultValue(4.5)
            .range(1.0, 8.0)
            .sliderRange(2.0, 6.0)
            .build()
      );
   private final Setting<Double> fov = this.sgGeneral
      .add(
         ((Builder)((Builder)new Builder().name("fov")).description("Only aim at players inside this field of view."))
            .defaultValue(90.0)
            .range(1.0, 360.0)
            .sliderRange(10.0, 360.0)
            .build()
      );
   private final Setting<Boolean> ignoreWalls = this.sgGeneral
      .add(
         ((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)new meteordevelopment.meteorclient.settings.BoolSetting.Builder()
                     .name("ignore-walls"))
                  .description("Aim at players through walls."))
               .defaultValue(true))
            .build()
      );
   private final Setting<Boolean> ignoreFriends = this.sgGeneral
      .add(
         ((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)new meteordevelopment.meteorclient.settings.BoolSetting.Builder()
                     .name("ignore-friends"))
                  .description("Use the Meteor friends list to filter player targets."))
               .defaultValue(true))
            .build()
      );
   private final Setting<AimAssist.TargetPriority> priority = this.sgGeneral
      .add(
         ((meteordevelopment.meteorclient.settings.EnumSetting.Builder)((meteordevelopment.meteorclient.settings.EnumSetting.Builder)((meteordevelopment.meteorclient.settings.EnumSetting.Builder)new meteordevelopment.meteorclient.settings.EnumSetting.Builder()
                     .name("priority"))
                  .description("How to choose a target when multiple players are valid."))
               .defaultValue(AimAssist.TargetPriority.PreferAge))
            .build()
      );
   private final Setting<Boolean> holdMouse = this.sgAim
      .add(
         ((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)new meteordevelopment.meteorclient.settings.BoolSetting.Builder()
                     .name("hold-mouse"))
                  .description("Only aim while left mouse is held."))
               .defaultValue(true))
            .build()
      );
   private final Setting<Double> strength = this.sgAim
      .add(
         ((Builder)((Builder)new Builder().name("strength"))
               .description("How strongly the aim assist overrides your mouse movement. Lower = assists, higher = takes over."))
            .defaultValue(0.675)
            .range(0.05, 1.0)
            .sliderRange(0.05, 1.0)
            .build()
      );
   private final Setting<AimAssist.SilentSmoothingProfile> smoothingProfile = this.sgSilentAim
      .add(
         ((meteordevelopment.meteorclient.settings.EnumSetting.Builder)((meteordevelopment.meteorclient.settings.EnumSetting.Builder)((meteordevelopment.meteorclient.settings.EnumSetting.Builder)new meteordevelopment.meteorclient.settings.EnumSetting.Builder()
                     .name("smoothing-profile"))
                  .description("Preset used to smooth client rotations."))
               .defaultValue(AimAssist.SilentSmoothingProfile.Humanized))
            .build()
      );
   private final Setting<SmoothingMode> customMode = this.sgSilentAim
      .add(
         ((meteordevelopment.meteorclient.settings.EnumSetting.Builder)((meteordevelopment.meteorclient.settings.EnumSetting.Builder)((meteordevelopment.meteorclient.settings.EnumSetting.Builder)((meteordevelopment.meteorclient.settings.EnumSetting.Builder)new meteordevelopment.meteorclient.settings.EnumSetting.Builder()
                        .name("custom-mode"))
                     .description("Custom smoothing curve."))
                  .defaultValue(SmoothingMode.Humanized))
               .visible(() -> this.smoothingProfile.get() == AimAssist.SilentSmoothingProfile.Custom))
            .build()
      );
   private final Setting<Double> customSpeed = this.sgSilentAim
      .add(
         ((Builder)((Builder)((Builder)new Builder().name("custom-speed")).description("Custom interpolation speed."))
               .defaultValue(0.78)
               .range(0.05, 1.0)
               .sliderRange(0.05, 1.0)
               .visible(() -> this.smoothingProfile.get() == AimAssist.SilentSmoothingProfile.Custom))
            .build()
      );
   private final Setting<Double> customMaxYawStep = this.sgSilentAim
      .add(
         ((Builder)((Builder)((Builder)new Builder().name("custom-max-yaw-step")).description("Maximum custom client yaw speed."))
               .defaultValue(74.0)
               .range(1.0, 180.0)
               .sliderRange(10.0, 180.0)
               .visible(() -> this.smoothingProfile.get() == AimAssist.SilentSmoothingProfile.Custom))
            .build()
      );
   private final Setting<Double> customMaxPitchStep = this.sgSilentAim
      .add(
         ((Builder)((Builder)((Builder)new Builder().name("custom-max-pitch-step")).description("Maximum custom client pitch speed."))
               .defaultValue(58.0)
               .range(1.0, 90.0)
               .sliderRange(10.0, 90.0)
               .visible(() -> this.smoothingProfile.get() == AimAssist.SilentSmoothingProfile.Custom))
            .build()
      );
   private final Setting<Double> customJitter = this.sgSilentAim
      .add(
         ((Builder)((Builder)((Builder)new Builder().name("custom-jitter")).description("Small custom client-angle variation while smoothing."))
               .defaultValue(0.28)
               .range(0.0, 2.5)
               .sliderRange(0.0, 1.0)
               .visible(() -> this.smoothingProfile.get() == AimAssist.SilentSmoothingProfile.Custom))
            .build()
      );
   private final Setting<AimDebugMode> visualDebug = this.sgSilentAim
      .add(
         ((meteordevelopment.meteorclient.settings.EnumSetting.Builder)((meteordevelopment.meteorclient.settings.EnumSetting.Builder)((meteordevelopment.meteorclient.settings.EnumSetting.Builder)new meteordevelopment.meteorclient.settings.EnumSetting.Builder()
                     .name("visual-debug"))
                  .description("Draws a holographic aim marker for the current client aim target."))
               .defaultValue(AimDebugMode.Off))
            .build()
      );
   private PlayerEntity target;
   private Vec3d targetPoint;

   public AimAssist() {
      super(EclipseAddon.ECLIPSE_CATEGORY, "aim-assist", "Smoothly assists your crosshair toward nearby players, then releases once you are on an entity.");
   }

   public void onActivate() {
      this.clearAim();
      this.reportStatus("Ready", "scanning players", ModuleStatusReporter.StatusLevel.Info, 10);
   }

   public void onDeactivate() {
      this.clearAim();
      ModuleStatusReporter.clear(this);
   }

   @EventHandler
   private void onRender3d(Render3DEvent event) {
      if (!Access.allowed()) { return; }
      if (this.mc.player != null && this.mc.world != null) {
         ClientPlayerEntity player = this.mc.player;
         if (this.mc.currentScreen != null) {
            this.clearAim();
            this.reportStatus("Paused", "screen open", ModuleStatusReporter.StatusLevel.Waiting, 20);
         } else if ((Boolean)this.holdMouse.get() && !this.isAttackKeyPressed()) {
            this.clearAim();
            this.reportStatus("Waiting", "mouse hold required", ModuleStatusReporter.StatusLevel.Waiting, 55);
         } else {
            this.target = this.acquireTarget();
            if (this.target == null) {
               if (this.isCrosshairOnEntity(player)) {
                  this.clearAim();
                  this.reportStatus("Free Aim", "crosshair on entity", ModuleStatusReporter.StatusLevel.Info, 45);
               } else {
                  this.clearAim();
                  this.reportStatus("Scanning", "no player in range", ModuleStatusReporter.StatusLevel.Info, 10);
               }
            } else {
               this.targetPoint = this.resolveTargetPoint(this.target);
               if (this.targetPoint == null) {
                  if (this.isCrosshairOnEntity(player)) {
                     this.clearAim();
                     this.reportStatus("Free Aim", "crosshair on entity", ModuleStatusReporter.StatusLevel.Info, 45);
                  } else {
                     this.clearAim();
                     this.reportStatus("Scanning", "no visible point", ModuleStatusReporter.StatusLevel.Info, 15);
                  }
               } else {
                  float targetYaw = AimMath.anglesTo(player, this.targetPoint).yaw();
                  AimAngles targetAngles = new AimAngles(targetYaw, player.getPitch());
                  SilentAimSystem.get()
                     .apply(
                        event,
                        SilentAimRequest.builder("aim-assist", targetAngles)
                           .priority(80)
                           .targetPoint(this.targetPoint)
                           .smoothingProfile(this.buildSmoothingProfile())
                           .targetResponse(18.0)
                           .rotationMultiplier((Double)this.strength.get())
                           .globalDecoupledAllowed(false)
                           .debug((AimDebugMode)this.visualDebug.get(), Vec3d.ZERO, 0.0)
                           .build()
                     );
                  this.reportStatus("Aim Assist", this.target.getName().getString(), ModuleStatusReporter.StatusLevel.Working, 50);
               }
            }
         }
      }
   }

   private PlayerEntity acquireTarget() {
      if (this.priority.get() == AimAssist.TargetPriority.PreferAge) {
         return this.acquireStickyTarget();
      } else {
         return TargetUtils.get(
               entity -> entity instanceof PlayerEntity playerx && this.isTargetCandidate(playerx),
               ((AimAssist.TargetPriority)this.priority.get()).sortPriority()
            ) instanceof PlayerEntity player
            ? player
            : null;
      }
   }

   private PlayerEntity acquireStickyTarget() {
      if (this.isTargetCandidate(this.target)) {
         return this.target;
      } else {
         return TargetUtils.get(entity -> entity instanceof PlayerEntity playerx && this.isTargetCandidate(playerx), SortPriority.ClosestAngle) instanceof PlayerEntity player
            ? player
            : null;
      }
   }

   private boolean isTargetCandidate(PlayerEntity player) {
      if (!this.isValidTarget(player)) {
         return false;
      } else if (this.mc.player.squaredDistanceTo(player) > (Double)this.range.get() * (Double)this.range.get()) {
         return false;
      } else {
         return this.resolveTargetPoint(player) == null ? false : this.isWithinFov(player);
      }
   }

   private boolean isValidTarget(PlayerEntity player) {
      if (this.mc.player == null || player == null) {
         return false;
      } else {
         return player != this.mc.player && !player.isRemoved() && player.isAlive()
            ? !(Boolean)this.ignoreFriends.get() || !Friends.get().isFriend(player)
            : false;
      }
   }

   private boolean isWithinFov(PlayerEntity player) {
      if (this.mc.player == null) {
         return false;
      } else if ((Double)this.fov.get() >= 360.0) {
         return true;
      } else {
         Vec3d point = this.resolveTargetPoint(player);
         if (point == null) {
            return false;
         } else {
            AimAngles angles = AimMath.anglesTo(this.mc.player, point);
            double yawDelta = Math.abs(MathHelper.wrapDegrees(angles.yaw() - this.mc.player.getYaw()));
            double pitchDelta = Math.abs(angles.pitch() - this.mc.player.getPitch());
            return Math.hypot(yawDelta, pitchDelta) <= (Double)this.fov.get();
         }
      }
   }

   private Vec3d resolveTargetPoint(PlayerEntity player) {
      Vec3d point = this.bodyAimPoint(player);
      if (point == null) {
         return null;
      } else {
         return !this.ignoreWalls.get()
               && !VisibleAimPointResolver.hasLineOfSight(this.mc.player, this.mc.world, this.mc.player.getEyePos(), point)
            ? null
            : point;
      }
   }

   private Vec3d bodyAimPoint(PlayerEntity target) {
      return target == null ? null : target.getLerpedPos(1.0F).add(0.0, target.getHeight() * 0.55, 0.0);
   }

   private boolean isCrosshairOnEntity(ClientPlayerEntity player) {
      if (!(this.mc.crosshairTarget instanceof EntityHitResult entityHit)) {
         return false;
      } else {
         Entity entity = entityHit.getEntity();
         return entity != null && entity != player && !entity.isRemoved();
      }
   }

   private boolean isAttackKeyPressed() {
      return this.mc.options != null && this.mc.options.attackKey.isPressed();
   }

   private AimSmoothingProfile buildSmoothingProfile() {
      return switch ((AimAssist.SilentSmoothingProfile)this.smoothingProfile.get()) {
         case Instant -> AimSmoothingProfile.instant();
         case Linear -> new AimSmoothingProfile(SmoothingMode.Linear, 1.0, 5.0, 5.0, 5.0, 0.0);
         case EaseOut -> new AimSmoothingProfile(SmoothingMode.EaseOut, 0.58, 64.0, 48.0, 1.8, 0.0);
         case Humanized -> AimSmoothingProfile.fastHuman();
         case ClutchHuman -> AimSmoothingProfile.clutchHuman();
         case Custom -> new AimSmoothingProfile(
            (SmoothingMode)this.customMode.get(),
            (Double)this.customSpeed.get(),
            (Double)this.customMaxYawStep.get(),
            (Double)this.customMaxPitchStep.get(),
            0.0,
            (Double)this.customJitter.get()
         );
      };
   }

   private void clearAim() {
      this.target = null;
      this.targetPoint = null;
      SilentAimSystem.get().clearOwner("aim-assist");
   }

   private void reportStatus(String activity, String detail, ModuleStatusReporter.StatusLevel level, int priority) {
      ModuleStatusReporter.update(this, activity, detail, level, priority);
   }

   public String getInfoString() {
      return this.target != null ? this.target.getName().getString() : null;
   }

   private static enum SilentSmoothingProfile {
      Instant,
      Linear,
      EaseOut,
      Humanized,
      ClutchHuman,
      Custom;
   }

   private static enum TargetPriority {
      LowestDistance(SortPriority.LowestDistance),
      HighestDistance(SortPriority.HighestDistance),
      LowestHealth(SortPriority.LowestHealth),
      HighestHealth(SortPriority.HighestHealth),
      ClosestAngle(SortPriority.ClosestAngle),
      PreferAge(null);

      private final SortPriority sortPriority;

      private TargetPriority(SortPriority sortPriority) {
         this.sortPriority = sortPriority;
      }

      private SortPriority sortPriority() {
         return this.sortPriority;
      }
   }
}

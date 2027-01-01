package com.mathelord.eclipse.modules;

import com.mathelord.eclipse.combat.Access;
import com.mathelord.eclipse.EclipseAddon;
import com.mathelord.eclipse.aim.AimAngles;
import com.mathelord.eclipse.aim.AimDebugMode;
import com.mathelord.eclipse.aim.AimMath;
import com.mathelord.eclipse.aim.AimSmoothingProfile;
import com.mathelord.eclipse.aim.BodyAimOffset;
import com.mathelord.eclipse.aim.DecoupledAimState;
import com.mathelord.eclipse.aim.SilentAimRequest;
import com.mathelord.eclipse.aim.SilentAimSystem;
import com.mathelord.eclipse.aim.SmoothingMode;
import com.mathelord.eclipse.aim.StrafeAimAssist;
import com.mathelord.eclipse.aim.VisibleAimPointResolver;
import com.mathelord.eclipse.hud.ModuleStatusReporter;
import com.mathelord.eclipse.input.ActivationClickSuppressor;
import com.mathelord.eclipse.input.RealClickSimulator;
import com.mathelord.eclipse.util.ServerVersionDetector;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;
import meteordevelopment.meteorclient.events.render.Render3DEvent;
import meteordevelopment.meteorclient.events.world.TickEvent.Pre;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.settings.DoubleSetting.Builder;
import meteordevelopment.meteorclient.systems.friends.Friends;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.systems.modules.Modules;
import meteordevelopment.meteorclient.utils.entity.SortPriority;
import meteordevelopment.meteorclient.utils.entity.TargetUtils;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.client.network.ClientPlayerEntity;

public class SilentAura extends Module {
   private static final double PERFECT_COOLDOWN_THRESHOLD = 0.99;
   private static final double PERFECT_EARLY_COOLDOWN_THRESHOLD = 0.848;
   private static final int PERFECT_LATE_EXTRA_MIN_MS = 80;
   private static final int PERFECT_LATE_EXTRA_MAX_MS = 180;
   private static final String AIM_OWNER = "silent-aura";
   private static final double TARGET_RESPONSE = 18.0;
   private static final double STRAFE_TARGET_RESPONSE = 52.0;
   private static final double VISIBLE_POINT_REACH_BONUS = 0.08;
   private static final float CRIT_COOLDOWN_THRESHOLD = 0.9F;
   private static final float SPRINT_KNOCKBACK_COOLDOWN_THRESHOLD = 0.848F;
   private static final double FALLING_VELOCITY_THRESHOLD = -0.08;
   private static final long SPIN_360_DURATION_MS = 430L;
   private static final double SPIN_360_DEGREES = 360.0;
   private static final double SPIN_360_TARGET_RESPONSE = 34.0;
   private static final double SPIN_360_ROTATION_MULTIPLIER = 1.35;
   private static final double SPIN_360_PROGRESS_WOBBLE = 0.014;
   private static final double SPIN_360_YAW_WOBBLE_DEGREES = 4.8;
   private static final double SPIN_360_PITCH_WOBBLE_DEGREES = 3.2;
   private static final double SPIN_360_RANDOM_YAW_JITTER = 1.6;
   private static final double SPIN_360_RANDOM_PITCH_JITTER = 1.1;
   private static final long SPIN_360_JITTER_MIN_INTERVAL_MS = 18L;
   private static final long SPIN_360_JITTER_MAX_INTERVAL_MS = 55L;
   private static final long CRIT_INTENT_DURATION_MS = 700L;
   private static final float CRIT_JUMP_REQUEST_COOLDOWN_THRESHOLD = 0.86F;
   private final SettingGroup sgGeneral = this.settings.getDefaultGroup();
   private final SettingGroup sgAim = this.settings.createGroup("Aim");
   private final SettingGroup sgHit = this.settings.createGroup("Hit");
   private final SettingGroup sgSilentAim = this.settings.createGroup("Silent Aim");
   private final Setting<Double> range = this.sgGeneral
      .add(
         ((Builder)((Builder)new Builder().name("range")).description("The range at which an entity can be aimed at."))
            .defaultValue(4.5)
            .range(1.0, 8.0)
            .sliderRange(2.0, 6.0)
            .build()
      );
   private final Setting<Set<EntityType<?>>> entities = this.sgGeneral
      .add(
         ((meteordevelopment.meteorclient.settings.EntityTypeListSetting.Builder)((meteordevelopment.meteorclient.settings.EntityTypeListSetting.Builder)new meteordevelopment.meteorclient.settings.EntityTypeListSetting.Builder()
                  .name("entities"))
               .description("Which entity types SilentAura is allowed to target."))
            .defaultValue(new EntityType[]{EntityType.PLAYER})
            .onlyAttackable()
            .build()
      );
   private final Setting<Double> fov = this.sgGeneral
      .add(
         ((Builder)((Builder)new Builder().name("fov")).description("Only aim at entities inside this field of view."))
            .defaultValue(360.0)
            .range(1.0, 360.0)
            .sliderRange(10.0, 360.0)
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
   private final Setting<SilentAura.TargetPriority> priority = this.sgGeneral
      .add(
         ((meteordevelopment.meteorclient.settings.EnumSetting.Builder)((meteordevelopment.meteorclient.settings.EnumSetting.Builder)((meteordevelopment.meteorclient.settings.EnumSetting.Builder)new meteordevelopment.meteorclient.settings.EnumSetting.Builder()
                     .name("priority"))
                  .description("How to choose a target when multiple players are valid."))
               .defaultValue(SilentAura.TargetPriority.PreferAge))
            .build()
      );
   private final Setting<SilentAura.SilentAimTarget> aimTarget = this.sgAim
      .add(
         ((meteordevelopment.meteorclient.settings.EnumSetting.Builder)((meteordevelopment.meteorclient.settings.EnumSetting.Builder)((meteordevelopment.meteorclient.settings.EnumSetting.Builder)new meteordevelopment.meteorclient.settings.EnumSetting.Builder()
                     .name("aim-target"))
                  .description("Which part of the target to aim at."))
               .defaultValue(SilentAura.SilentAimTarget.Chin))
            .build()
      );
   private final Setting<Boolean> holdMouse = this.sgAim
      .add(
         ((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)new meteordevelopment.meteorclient.settings.BoolSetting.Builder()
                     .name("hold-mouse"))
                  .description("Only aim and attack while left mouse is held. Physical left-click attacks are blocked."))
               .defaultValue(false))
            .build()
      );
   private final Setting<SilentAura.CritMode> critMode = this.sgHit
      .add(
         ((meteordevelopment.meteorclient.settings.EnumSetting.Builder)((meteordevelopment.meteorclient.settings.EnumSetting.Builder)((meteordevelopment.meteorclient.settings.EnumSetting.Builder)new meteordevelopment.meteorclient.settings.EnumSetting.Builder()
                     .name("crit-mode"))
                  .description("Off disables crit timing. AirCrit attacks normally on ground and waits for critical timing in air."))
               .defaultValue(SilentAura.CritMode.AirCrit))
            .build()
      );
   private final Setting<Integer> perfectEarlySwingChance = this.sgHit
      .add(
         ((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)new meteordevelopment.meteorclient.settings.IntSetting.Builder()
                     .name("perfect-early-swing"))
                  .description("Chance that a Perfect swing attacks slightly before full cooldown."))
               .defaultValue(6))
            .range(0, 100)
            .sliderRange(0, 100)
            .build()
      );
   private final Setting<Integer> perfectLateSwingChance = this.sgHit
      .add(
         ((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)new meteordevelopment.meteorclient.settings.IntSetting.Builder()
                     .name("perfect-late-swing"))
                  .description("Chance that a Perfect swing waits extra time after full cooldown."))
               .defaultValue(6))
            .range(0, 100)
            .sliderRange(0, 100)
            .build()
      );
   private final Setting<Boolean> pauseOnConsume = this.sgHit
      .add(
         ((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)new meteordevelopment.meteorclient.settings.BoolSetting.Builder()
                     .name("pause-on-consume"))
                  .description("Do not attack while eating or drinking."))
               .defaultValue(true))
            .build()
      );
   private final Setting<Boolean> releaseShield = this.sgHit
      .add(
         ((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)new meteordevelopment.meteorclient.settings.BoolSetting.Builder()
                     .name("release-shield"))
                  .description("Briefly stop blocking with a shield before attacking."))
               .defaultValue(false))
            .build()
      );
   private final Setting<SilentAura.SilentSmoothingProfile> smoothingProfile = this.sgSilentAim
      .add(
         ((meteordevelopment.meteorclient.settings.EnumSetting.Builder)((meteordevelopment.meteorclient.settings.EnumSetting.Builder)((meteordevelopment.meteorclient.settings.EnumSetting.Builder)new meteordevelopment.meteorclient.settings.EnumSetting.Builder()
                     .name("smoothing-profile"))
                  .description("Preset used to smooth client rotations."))
               .defaultValue(SilentAura.SilentSmoothingProfile.Humanized))
            .build()
      );
   private final Setting<SilentAura.CustomSmoothingMode> customMode = this.sgSilentAim
      .add(
         ((meteordevelopment.meteorclient.settings.EnumSetting.Builder)((meteordevelopment.meteorclient.settings.EnumSetting.Builder)((meteordevelopment.meteorclient.settings.EnumSetting.Builder)((meteordevelopment.meteorclient.settings.EnumSetting.Builder)new meteordevelopment.meteorclient.settings.EnumSetting.Builder()
                        .name("custom-mode"))
                     .description("Custom smoothing curve."))
                  .defaultValue(SilentAura.CustomSmoothingMode.Humanized))
               .visible(() -> this.smoothingProfile.get() == SilentAura.SilentSmoothingProfile.Custom))
            .build()
      );
   private final Setting<Double> customSpeed = this.sgSilentAim
      .add(
         ((Builder)((Builder)((Builder)new Builder().name("custom-speed")).description("Custom interpolation speed."))
               .defaultValue(0.78)
               .range(0.05, 1.0)
               .sliderRange(0.05, 1.0)
               .visible(() -> this.smoothingProfile.get() == SilentAura.SilentSmoothingProfile.Custom))
            .build()
      );
   private final Setting<Double> customMaxYawStep = this.sgSilentAim
      .add(
         ((Builder)((Builder)((Builder)new Builder().name("custom-max-yaw-step")).description("Maximum custom client yaw speed."))
               .defaultValue(74.0)
               .range(1.0, 180.0)
               .sliderRange(10.0, 180.0)
               .visible(() -> this.smoothingProfile.get() == SilentAura.SilentSmoothingProfile.Custom))
            .build()
      );
   private final Setting<Double> customMaxPitchStep = this.sgSilentAim
      .add(
         ((Builder)((Builder)((Builder)new Builder().name("custom-max-pitch-step")).description("Maximum custom client pitch speed."))
               .defaultValue(58.0)
               .range(1.0, 90.0)
               .sliderRange(10.0, 90.0)
               .visible(() -> this.smoothingProfile.get() == SilentAura.SilentSmoothingProfile.Custom))
            .build()
      );
   private final Setting<Double> customJitter = this.sgSilentAim
      .add(
         ((Builder)((Builder)((Builder)new Builder().name("custom-jitter")).description("Small custom client-angle variation while smoothing."))
               .defaultValue(0.28)
               .range(0.0, 2.5)
               .sliderRange(0.0, 1.0)
               .visible(() -> this.smoothingProfile.get() == SilentAura.SilentSmoothingProfile.Custom))
            .build()
      );
   private final Setting<Boolean> strafeAimIncrease = this.sgSilentAim
      .add(
         ((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)new meteordevelopment.meteorclient.settings.BoolSetting.Builder()
                     .name("strafe-aim-increase"))
                  .description("Adaptively increases aim speed when your movement is sideways to the aim direction."))
               .defaultValue(true))
            .build()
      );
   private final Setting<Double> strafeAimBoost = this.sgSilentAim
      .add(
         ((Builder)((Builder)((Builder)new Builder().name("strafe-aim-boost")).description("Maximum aim speed increase while strafing sideways."))
               .defaultValue(0.35)
               .range(0.0, 1.5)
               .sliderRange(0.0, 1.0)
               .visible(this.strafeAimIncrease::get))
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
   private final Setting<Boolean> spin360Mode = this.sgSilentAim
      .add(
         ((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)new meteordevelopment.meteorclient.settings.BoolSetting.Builder()
                     .name("360-mode"))
                  .description("Sometimes performs a full 360 turn after a real hit cycle."))
               .defaultValue(false))
            .build()
      );
   private final Setting<Integer> spin360Chance = this.sgSilentAim
      .add(
         ((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)new meteordevelopment.meteorclient.settings.IntSetting.Builder()
                        .name("360-chance"))
                     .description("Chance from 0 to 100 percent that 360 mode starts after a real hit cycle."))
                  .defaultValue(25))
               .range(0, 100)
               .sliderRange(0, 100)
               .visible(this.spin360Mode::get))
            .build()
      );
   private final SettingGroup sgLegacyCombat = this.settings.createGroup("1.8 Combat");
   private final Setting<Double> legacyMinCps = this.sgLegacyCombat
      .add(
         ((Builder)((Builder)((Builder)new Builder().name("min-cps")).description("Minimum clicks per second on 1.8 servers."))
               .defaultValue(8.2)
               .range(1.0, 25.0)
               .sliderRange(1.0, 20.0)
               .decimalPlaces(1)
               .visible(ServerVersionDetector::is18Combat))
            .build()
      );
   private final Setting<Double> legacyMaxCps = this.sgLegacyCombat
      .add(
         ((Builder)((Builder)((Builder)new Builder().name("max-cps")).description("Maximum clicks per second on 1.8 servers."))
               .defaultValue(12.5)
               .range(1.0, 25.0)
               .sliderRange(1.0, 20.0)
               .decimalPlaces(1)
               .visible(ServerVersionDetector::is18Combat))
            .build()
      );
   private final Setting<SilentAura.LegacyCombatRandomization> legacyRandomization = this.sgLegacyCombat
      .add(
         ((meteordevelopment.meteorclient.settings.EnumSetting.Builder)((meteordevelopment.meteorclient.settings.EnumSetting.Builder)((meteordevelopment.meteorclient.settings.EnumSetting.Builder)((meteordevelopment.meteorclient.settings.EnumSetting.Builder)new meteordevelopment.meteorclient.settings.EnumSetting.Builder()
                        .name("randomization"))
                     .description("Controls the randomness of CPS to avoid detection."))
                  .defaultValue(SilentAura.LegacyCombatRandomization.ExtraPlus))
               .visible(ServerVersionDetector::is18Combat))
            .build()
      );
   private long pendingAttackReadyAt;
   private int pendingAttackEntityId = Integer.MIN_VALUE;
   private boolean pendingAttackShouldHit;
   private Entity target;
   private SilentAura.PerfectTiming perfectTiming;
   private AimAngles targetAngles;
   private Vec3d targetPoint;
   private Entity aimTargetEntity;
   private boolean spin360Active;
   private long spin360StartedAt;
   private float spin360StartYaw;
   private int spin360Direction = 1;
   private double spin360YawPhase;
   private double spin360PitchPhase;
   private double spin360YawJitter;
   private double spin360PitchJitter;
   private double spin360TargetYawJitter;
   private double spin360TargetPitchJitter;
   private long nextSpin360JitterAt;
   private int critIntentEntityId = Integer.MIN_VALUE;
   private long critIntentUntilMs;
   private boolean lastAttackWasSprintKnockback;
   private boolean legacy18Active;
   private long legacy18SessionStartAt;
   private long legacy18NextClickAt;
   private long legacy18NextRhythmShiftAt;
   private double legacy18SessionCpsBias;
   private double legacy18RhythmOffset;
   private int legacy18ClicksSincePause;
   private final BodyAimOffset bodyAimOffset = new BodyAimOffset(0.16, 0.2, 0.18, 12, 34);
   private final BodyAimOffset chinAimOffset = new BodyAimOffset(0.1, 0.07, 0.16, 12, 34);
   private final BodyAimOffset microMouseMovement = new BodyAimOffset(0.025, 0.018, 0.24, 3, 7);

   public SilentAura() {
      super(EclipseAddon.ECLIPSE_CATEGORY, "silent-aura", "Uses silent aim with smoothed client-side rotations.");
   }

   public void onActivate() {
      this.perfectTiming = this.rollPerfectTiming();
      this.clearPendingAttack();
      this.resetLegacy18State();
      this.target = null;
      ActivationClickSuppressor.armIfAttackKeyHeld((Boolean)this.holdMouse.get());
      this.clearSpin360();
      this.clearCriticalIntent();
      this.lastAttackWasSprintKnockback = false;
   }

   public void onDeactivate() {
      this.target = null;
      ActivationClickSuppressor.clear();
      this.clearPendingAttack();
      this.resetLegacy18State();
      ModuleStatusReporter.clear(this);
      this.lastAttackWasSprintKnockback = false;
      this.clearAimTarget();
      SilentAimSystem.get().clearOwner("silent-aura");
   }

   @EventHandler
   private void onTick(Pre event) {
      if (!Access.allowed()) { if (this.isActive()) { this.warning("Blocked: only your own world, as OP, or a server without other players."); this.toggle(); } return; }
      if (this.mc.player != null && this.mc.world != null && this.mc.interactionManager != null) {
         ClientPlayerEntity player = this.mc.player;
         if (this.mc.currentScreen != null) {
            this.target = null;
            this.clearAimTarget();
            this.clearPendingAttack();
            this.reportStatus("Paused", "screen open", ModuleStatusReporter.StatusLevel.Waiting, 20);
         } else if ((Boolean)this.holdMouse.get() && !this.isAttackKeyPressed()) {
            this.clearAimTarget();
            this.clearPendingAttack();
            this.reportStatus("Waiting", "mouse hold required", ModuleStatusReporter.StatusLevel.Waiting, 55);
         } else {
            this.target = this.acquireTarget();
            if (this.target != null) {
               this.applyAim(player, this.target);
            } else {
               this.clearAimTarget();
               this.reportStatus("Scanning", "no target in range", ModuleStatusReporter.StatusLevel.Info, 10);
            }

            if (this.shouldPauseForConsume(player)) {
               this.clearPendingAttack();
               this.reportStatus("Paused", "eating or drinking", ModuleStatusReporter.StatusLevel.Waiting, 30);
            } else {
               ActivationClickSuppressor.armIfAttackKeyHeld((Boolean)this.holdMouse.get());
               long now = System.currentTimeMillis();
               if (ServerVersionDetector.is18Combat()) {
                  this.handleLegacy18Tick(player, now);
               } else {
                  Entity hitEntity = this.getCrosshairTarget(player);
                  if (hitEntity == null) {
                     this.clearPendingAttack();
                     this.reportStatus(
                        this.target == null ? "Scanning" : "Aiming",
                        this.target == null ? "crosshair empty" : this.targetName(this.target),
                        ModuleStatusReporter.StatusLevel.Working,
                        20
                     );
                  } else if (!this.isValidTarget(hitEntity)) {
                     this.clearPendingAttack();
                     this.reportStatus("Waiting", "crosshair target invalid", ModuleStatusReporter.StatusLevel.Waiting, 20);
                  } else if (!this.isPerfectCooldownReady(player, hitEntity)) {
                     this.clearPendingAttack();
                     this.reportStatus(
                        "Cooldown",
                        this.targetName(hitEntity) + " " + Math.round(player.getAttackCooldownProgress(0.0F) * 100.0F) + "%",
                        ModuleStatusReporter.StatusLevel.Waiting,
                        40
                     );
                  } else if (!this.canAttemptAttack(player, hitEntity)) {
                     this.clearPendingAttack();
                     this.reportStatus("Waiting", this.targetName(hitEntity), ModuleStatusReporter.StatusLevel.Waiting, 45);
                  } else {
                     if (!this.isPendingAttackFor(hitEntity)) {
                        this.startPendingAttack(hitEntity, now);
                     }

                     if (now < this.pendingAttackReadyAt) {
                        this.reportStatus(
                           "Reacting",
                           this.targetName(hitEntity) + " " + Math.max(0L, this.pendingAttackReadyAt - now) + "ms",
                           ModuleStatusReporter.StatusLevel.Working,
                           50
                        );
                     } else {
                        boolean attemptedHit = false;
                        if (this.pendingAttackShouldHit) {
                           if (this.shouldReleaseShieldBeforeAttack(player)) {
                              this.mc.interactionManager.stopUsingItem(player);
                           }

                           this.prepareHitSwap(hitEntity);
                           boolean shouldUseCrystalCombo = this.shouldUseSprintCrystalCombo(hitEntity);
                           if (!shouldUseCrystalCombo && this.shouldPrepareCriticalAttack(player, hitEntity)) {
                              player.setSprinting(false);
                           }

                           this.lastAttackWasSprintKnockback = shouldUseCrystalCombo && this.isSprintKnockbackAttackReady(player);
                           RealClickSimulator.leftClick();
                           attemptedHit = true;
                        }

                        this.reportStatus(
                           attemptedHit ? "Hit" : "Cycle",
                           this.targetName(hitEntity),
                           attemptedHit ? ModuleStatusReporter.StatusLevel.Working : ModuleStatusReporter.StatusLevel.Info,
                           60
                        );
                        if (attemptedHit) {
                           if (this.lastAttackWasSprintKnockback) {
                              this.queueCrystalAuraCombo(hitEntity);
                           }

                           this.lastAttackWasSprintKnockback = false;
                           this.clearCriticalIntent();
                           this.tryStartSpin360(player);
                        }

                        this.perfectTiming = this.rollPerfectTiming();
                        this.clearPendingAttack();
                     }
                  }
               }
            }
         }
      }
   }

   @EventHandler
   private void onRender3d(Render3DEvent event) {
      if (!Access.allowed()) { return; }
      if (this.mc.player != null && this.targetAngles != null) {
         if (this.mc.currentScreen == null && !AutoGapPlus.isAnyEatingGap()) {
            this.refreshRenderTarget(this.mc.player);
            AimAngles requestAngles = this.targetAnglesForRender();
            boolean spinning360 = this.spin360Active;
            AimSmoothingProfile profile = this.buildSmoothingProfile();
            AimAngles currentAngles = AimMath.currentAngles(this.mc.player);
            StrafeAimAssist.Result strafe = StrafeAimAssist.plan(
               this.mc.player,
               this.mc.options,
               this.aimTargetEntity,
               currentAngles,
               this.targetAngles,
               new StrafeAimAssist.Settings((Boolean)this.strafeAimIncrease.get(), (Double)this.strafeAimBoost.get(), 18.0, 52.0)
            );
            SilentAimSystem.get()
               .apply(
                  event,
                  SilentAimRequest.builder("silent-aura", requestAngles)
                     .priority(100)
                     .targetPoint(this.targetPoint)
                     .smoothingProfile(spinning360 ? this.spin360SmoothingProfile() : profile)
                     .targetResponse(spinning360 ? 34.0 : strafe.targetResponse())
                     .rotationMultiplier(spinning360 ? 1.35 : strafe.rotationMultiplier())
                     .shortestYawPath(!spinning360)
                     .debug((AimDebugMode)this.visualDebug.get(), strafe.movement(), strafe.debugStrength())
                     .globalDecoupledAllowed(!spinning360)
                     .build()
               );
         } else {
            this.clearAimTarget();
            SilentAimSystem.get().clearOwner("silent-aura");
         }
      }
   }

   public boolean canRequestCriticalJump(Entity target) {
      if (this.mc.player == null || target == null || this.critMode.get() != SilentAura.CritMode.AirCrit) {
         return false;
      } else if (this.aimTargetEntity == null || this.aimTargetEntity.getId() != target.getId()) {
         return false;
      } else if (!(target instanceof LivingEntity)) {
         return false;
      } else if (!this.mc.player.isOnGround() || !this.canBecomeAirCrit(this.mc.player)) {
         return false;
      } else {
         return this.isCriticalIntentActive(target) ? false : this.mc.player.getAttackCooldownProgress(0.5F) >= 0.86F;
      }
   }

   public void requestCriticalJump(Entity target) {
      if (this.canRequestCriticalJump(target)) {
         this.critIntentEntityId = target.getId();
         this.critIntentUntilMs = System.currentTimeMillis() + 700L;
      }
   }

   public boolean shouldSuppressPhysicalAttackMouseClick(int button) {
      return (Boolean)this.holdMouse.get() && button == 0;
   }

   public Entity getCurrentAimTarget() {
      return this.aimTargetEntity != null && !this.aimTargetEntity.isRemoved() && this.aimTargetEntity.isAlive() ? this.aimTargetEntity : null;
   }

   public String getInfoString() {
      return this.target != null ? this.target.getName().getString() : null;
   }

   private void applyAim(ClientPlayerEntity player, Entity target) {
      if (AutoGapPlus.isAnyEatingGap()) {
         this.clearAimTarget();
         this.reportStatus("Paused", "gapping", ModuleStatusReporter.StatusLevel.Waiting, 70);
      } else {
         this.aimTargetEntity = target;
         this.updateTargetAngles(player, target);
         this.reportStatus(this.spin360Active ? "360" : "Silent Aim", target.getName().getString(), ModuleStatusReporter.StatusLevel.Working, 65);
         if (!this.spin360Active && this.smoothingProfile.get() == SilentAura.SilentSmoothingProfile.Instant) {
            player.setYaw(this.targetAngles.yaw());
         }

         if (!this.spin360Active && this.smoothingProfile.get() == SilentAura.SilentSmoothingProfile.Instant) {
            player.setPitch(this.targetAngles.pitch());
         }
      }
   }

   private boolean canAttemptAttack(ClientPlayerEntity player, Entity target) {
      if (AutoGapPlus.isAnyEatingGap()) {
         this.clearAimTarget();
         this.reportStatus("Paused", "gapping", ModuleStatusReporter.StatusLevel.Waiting, 70);
         return false;
      } else if (this.shouldHoldGroundHitForCriticalIntent(player, target)) {
         this.reportStatus("Crit Timing", "jump window", ModuleStatusReporter.StatusLevel.Waiting, 65);
         return false;
      } else if (this.shouldUseSprintCrystalCombo(target) && !this.isSprintKnockbackAttackReady(player)) {
         this.reportStatus("Sprint Hit", target.getName().getString(), ModuleStatusReporter.StatusLevel.Waiting, 65);
         return false;
      } else {
         boolean canAttack = switch ((SilentAura.CritMode)this.critMode.get()) {
            case Off -> true;
            case AirCrit -> this.canAttackWithAirCritTiming(player, target);
         };
         if (!canAttack) {
            this.reportStatus("Crit Timing", target.getName().getString(), ModuleStatusReporter.StatusLevel.Waiting, 65);
         }

         return canAttack;
      }
   }

   private boolean isPerfectCooldownReady(ClientPlayerEntity player, Entity target) {
      double threshold = this.perfectTiming == SilentAura.PerfectTiming.Early ? 0.848 : 0.99;
      if (this.critMode.get() == SilentAura.CritMode.AirCrit && !player.isOnGround() && target instanceof LivingEntity && this.canBecomeAirCrit(player)) {
         threshold = Math.min(threshold, 0.9F);
      }

      return player.getAttackCooldownProgress(0.0F) >= threshold;
   }

   private int getReactionDelayMs(Entity target) {
      if (this.isCritLockedAndReady()) {
         return 0;
      } else {
         return this.perfectTiming == SilentAura.PerfectTiming.Late ? this.rollRange(80, 180) : 0;
      }
   }

   private Entity acquireTarget() {
      if (this.priority.get() == SilentAura.TargetPriority.PreferAge) {
         return this.acquireStickyTarget();
      } else {
         Entity candidate = TargetUtils.get(entity -> this.isTargetCandidate(entity), ((SilentAura.TargetPriority)this.priority.get()).sortPriority());
         return !this.isValidTarget(candidate) ? null : candidate;
      }
   }

   private Entity acquireStickyTarget() {
      if (this.isTargetCandidate(this.target)) {
         return this.target;
      } else {
         Entity candidate = TargetUtils.get(entity -> this.isTargetCandidate(entity), SortPriority.ClosestAngle);
         return !this.isValidTarget(candidate) ? null : candidate;
      }
   }

   private boolean isTargetCandidate(Entity entity) {
      if (!this.isValidTarget(entity)) {
         return false;
      } else if (this.mc.player == null || this.mc.player.squaredDistanceTo(entity) > (Double)this.range.get() * (Double)this.range.get()) {
         return false;
      } else {
         return this.bestVisibleTargetPoint(entity) == null ? false : this.isWithinFov(entity);
      }
   }

   private boolean isValidTarget(Entity entity) {
      if (this.mc.player == null || entity == null) {
         return false;
      } else if (entity != this.mc.player && !entity.isRemoved() && entity.isAlive()) {
         return !((Set)this.entities.get()).contains(entity.getType())
            ? false
            : !(entity instanceof PlayerEntity player && (Boolean)this.ignoreFriends.get() && Friends.get().isFriend(player));
      } else {
         return false;
      }
   }

   private boolean isWithinFov(Entity entity) {
      if (this.mc.player == null) {
         return false;
      } else if ((Double)this.fov.get() >= 360.0) {
         return true;
      } else {
         SilentAura.Rotation targetRotation = this.getTargetRotation(this.mc.player, entity);
         DecoupledAimState dState = DecoupledAimState.get();
         float refYaw = dState.isActive() ? dState.getVisualYaw() : this.mc.player.getYaw();
         float refPitch = dState.isActive() ? dState.getVisualPitch() : this.mc.player.getPitch();
         double yawDelta = Math.abs(MathHelper.wrapDegrees(targetRotation.yaw - refYaw));
         double pitchDelta = Math.abs(MathHelper.wrapDegrees(targetRotation.pitch - refPitch));
         return Math.hypot(yawDelta, pitchDelta) <= (Double)this.fov.get();
      }
   }

   private Entity getCrosshairTarget(ClientPlayerEntity player) {
      if (this.mc.crosshairTarget instanceof EntityHitResult entityHit) {
         Entity entity = entityHit.getEntity();
         return entity == player ? null : entity;
      } else {
         return null;
      }
   }

   private SilentAura.Rotation getTargetRotation(ClientPlayerEntity player, Entity target) {
      Vec3d point = this.getTargetPoint(target);
      double deltaX = point.x - player.getX();
      double deltaZ = point.z - player.getZ();
      double deltaY = point.y - (player.getY() + player.getStandingEyeHeight());
      float yaw = (float)(Math.toDegrees(Math.atan2(deltaZ, deltaX)) - 90.0);
      double horizontal = Math.sqrt(deltaX * deltaX + deltaZ * deltaZ);
      float pitch = (float)(-Math.toDegrees(Math.atan2(deltaY, horizontal)));
      return new SilentAura.Rotation(yaw, pitch);
   }

   private Vec3d getTargetPoint(Entity target) {
      double targetHeight = target.getHeight();
      double eyeHeight = target instanceof LivingEntity living ? living.getStandingEyeHeight() : targetHeight * 0.85;
      SilentAura.AimTarget resolvedAimTarget = ((SilentAura.SilentAimTarget)this.aimTarget.get()).aimTarget();

      double targetY = switch (resolvedAimTarget) {
         case Head -> target.getY() + eyeHeight;
         case Body -> target.getY() + Math.min(targetHeight * 0.5, eyeHeight * 0.5 + targetHeight * 0.15);
         case Chin -> target.getY() + Math.min(targetHeight * 0.72, eyeHeight * 0.82);
         case HeadBody -> target.getY() + Math.min(targetHeight * 0.5, eyeHeight * 0.5 + targetHeight * 0.15);
      };
      return this.adjustTargetPoint(target, resolvedAimTarget, new Vec3d(target.getX(), targetY, target.getZ()));
   }

   private Vec3d adjustTargetPoint(Entity target, SilentAura.AimTarget aimTarget, Vec3d targetPoint) {
      Vec3d visiblePoint = this.bestVisibleTargetPoint(target);
      if (visiblePoint != null && !this.isVisibleAimPoint(targetPoint)) {
         targetPoint = visiblePoint;
      }

      if (this.mc.player == null) {
         return targetPoint;
      } else {
         targetPoint = switch (aimTarget) {
            case Body -> this.bodyAimOffset.apply(this.mc.player, target, targetPoint, this::isVisibleAimPoint);
            case Chin -> this.chinAimOffset.apply(this.mc.player, target, targetPoint, this::isVisibleAimPoint);
            default -> targetPoint;
         };
         return this.microMouseMovement.apply(this.mc.player, target, targetPoint, this::isVisibleAimPoint);
      }
   }

   private void startPendingAttack(Entity entity, long now) {
      this.pendingAttackEntityId = entity.getId();
      this.pendingAttackShouldHit = true;
      this.pendingAttackReadyAt = now + this.getReactionDelayMs(entity);
   }

   private boolean isPendingAttackFor(Entity entity) {
      return this.pendingAttackEntityId == entity.getId() && this.pendingAttackReadyAt > 0L;
   }

   private void clearPendingAttack() {
      this.pendingAttackReadyAt = 0L;
      this.pendingAttackEntityId = Integer.MIN_VALUE;
      this.pendingAttackShouldHit = false;
   }

   private SilentAura.PerfectTiming rollPerfectTiming() {
      ThreadLocalRandom random = ThreadLocalRandom.current();
      if (random.nextInt(100) < (Integer)this.perfectEarlySwingChance.get()) {
         return SilentAura.PerfectTiming.Early;
      } else {
         return random.nextInt(100) < this.perfectLateSwingChance.get() ? SilentAura.PerfectTiming.Late : SilentAura.PerfectTiming.Full;
      }
   }

   private boolean shouldPauseForConsume(ClientPlayerEntity player) {
      return this.pauseOnConsume.get() && player.isUsingItem() ? this.hasUseAction(player.getActiveItem(), "EAT", "DRINK") : false;
   }

   private boolean shouldReleaseShieldBeforeAttack(ClientPlayerEntity player) {
      if ((Boolean)this.releaseShield.get() && player.isUsingItem()) {
         ItemStack activeItem = player.getActiveItem();
         return activeItem.isEmpty() ? false : this.hasUseAction(activeItem, "BLOCK");
      } else {
         return false;
      }
   }

   private boolean hasUseAction(ItemStack stack, String... expectedNames) {
      if (stack.getUseAction() instanceof Enum<?> enumAction) {
         String name = enumAction.name();

         for (String expectedName : expectedNames) {
            if (expectedName.equals(name)) {
               return true;
            }
         }

         return false;
      } else {
         return false;
      }
   }

   private boolean isAttackKeyPressed() {
      return this.mc.options != null && this.mc.options.attackKey.isPressed();
   }

   private void handleLegacy18Tick(ClientPlayerEntity player, long now) {
      if (this.target == null) {
         this.resetLegacy18State();
         this.clearPendingAttack();
         this.reportStatus("Scanning", "no target", ModuleStatusReporter.StatusLevel.Info, 10);
      } else {
         this.clearPendingAttack();
         if (!this.legacy18Active) {
            this.startLegacy18Session(now);
            this.reportStatus("1.8 Mode", this.targetName(this.target), ModuleStatusReporter.StatusLevel.Working, 60);
         } else if (now < this.legacy18NextClickAt) {
            this.reportStatus("1.8 Mode", this.targetName(this.target), ModuleStatusReporter.StatusLevel.Working, 60);
         } else {
            if (this.shouldReleaseShieldBeforeAttack(player)) {
               this.mc.interactionManager.stopUsingItem(player);
            }

            this.prepareHitSwap(this.target);
            RealClickSimulator.leftClick();
            this.scheduleLegacy18Next(now, this.legacy18NextClickAt);
            this.reportStatus("1.8 Hit", this.targetName(this.target), ModuleStatusReporter.StatusLevel.Working, 60);
         }
      }
   }

   private void startLegacy18Session(long now) {
      this.legacy18Active = true;
      this.legacy18SessionStartAt = now;
      this.legacy18NextRhythmShiftAt = now + this.rollRange(300, 900);
      this.legacy18SessionCpsBias = this.legacyRandomization.get() == SilentAura.LegacyCombatRandomization.ExtraPlus
         ? ThreadLocalRandom.current().nextDouble(0.93, 1.07)
         : 1.0;
      this.legacy18RhythmOffset = ThreadLocalRandom.current().nextDouble(-0.05, 0.05);
      this.legacy18ClicksSincePause = 0;
      this.legacy18NextClickAt = now + this.nextLegacy18Delay(now);
   }

   private void scheduleLegacy18Next(long now, long dueAt) {
      if (this.shouldMicroLegacy18Pause(now)) {
         this.legacy18ClicksSincePause = 0;
         this.shiftLegacy18Rhythm(now);
         this.legacy18NextClickAt = now + this.rollRange(120, 380);
      } else {
         long baseAt = now - dueAt > 200L ? now : dueAt;
         this.legacy18NextClickAt = baseAt + this.nextLegacy18Delay(now);
         this.legacy18ClicksSincePause++;
      }
   }

   private long nextLegacy18Delay(long now) {
      double min = Math.min((Double)this.legacyMinCps.get(), (Double)this.legacyMaxCps.get());
      double max = Math.max((Double)this.legacyMinCps.get(), (Double)this.legacyMaxCps.get());
      double cps = ThreadLocalRandom.current().nextDouble(min, max);
      double base = 1000.0 / cps;

      return switch ((SilentAura.LegacyCombatRandomization)this.legacyRandomization.get()) {
         case Normal -> Math.round(MathHelper.clamp(base, 35.0, 1200.0));
         case Extra, ExtraPlus -> this.humanLegacy18Delay(base, now);
      };
   }

   private long humanLegacy18Delay(double base, long now) {
      if (now >= this.legacy18NextRhythmShiftAt) {
         this.shiftLegacy18Rhythm(now);
      }

      double bias = this.legacy18SessionCpsBias * (1.0 + this.legacy18RhythmOffset * 0.6) * this.fatigueLegacy18Multiplier(now);
      double adjusted = base / bias;
      double sigma = adjusted * ThreadLocalRandom.current().nextDouble(0.05, 0.14) + 5.0;
      double gaussian = MathHelper.clamp(ThreadLocalRandom.current().nextGaussian(), -2.0, 2.5);
      double asymmetric = gaussian >= 0.0 ? gaussian * 1.1 : gaussian * 0.75;
      double delay = adjusted + asymmetric * sigma + this.rollRange(-10, 10) * 0.4;
      if (this.legacy18ClicksSincePause > 3 && ThreadLocalRandom.current().nextDouble() < 0.07) {
         delay += this.rollRange(8, 30);
      }

      return Math.round(MathHelper.clamp(delay, 35.0, 650.0));
   }

   private boolean shouldMicroLegacy18Pause(long now) {
      if (this.legacyRandomization.get() == SilentAura.LegacyCombatRandomization.ExtraPlus && this.legacy18ClicksSincePause >= 5) {
         long heldMs = now - this.legacy18SessionStartAt;
         if (heldMs < 1000L) {
            return false;
         } else {
            double holdPressure = MathHelper.clamp((heldMs - 1000.0) / 20000.0, 0.0, 0.03);
            double streakPressure = MathHelper.clamp((this.legacy18ClicksSincePause - 9) / 22.0, 0.0, 0.04);
            return ThreadLocalRandom.current().nextDouble() < 0.008 + holdPressure + streakPressure;
         }
      } else {
         return false;
      }
   }

   private double fatigueLegacy18Multiplier(long now) {
      if (this.legacyRandomization.get() != SilentAura.LegacyCombatRandomization.ExtraPlus) {
         return 1.0;
      } else {
         double secs = (now - this.legacy18SessionStartAt) / 1000.0;
         return secs <= 4.0 ? 1.0 : 1.0 - MathHelper.clamp((secs - 4.0) * 0.01, 0.0, 0.12);
      }
   }

   private void shiftLegacy18Rhythm(long now) {
      this.legacy18RhythmOffset = MathHelper.clamp(this.legacy18RhythmOffset + ThreadLocalRandom.current().nextGaussian() * 0.04, -0.14, 0.14);
      this.legacy18NextRhythmShiftAt = now + this.rollRange(300, 1100);
   }

   private void resetLegacy18State() {
      this.legacy18Active = false;
      this.legacy18SessionStartAt = 0L;
      this.legacy18NextClickAt = 0L;
      this.legacy18NextRhythmShiftAt = 0L;
      this.legacy18SessionCpsBias = 0.0;
      this.legacy18RhythmOffset = 0.0;
      this.legacy18ClicksSincePause = 0;
   }

   private void reportStatus(String activity, String detail, ModuleStatusReporter.StatusLevel level, int priority) {
      ModuleStatusReporter.update(this, activity, detail, level, priority);
   }

   private String targetName(Entity entity) {
      return entity == null ? "" : entity.getName().getString();
   }

   private int rollRange(int min, int max) {
      int sanitizedMax = Math.max(min, max);
      return min == sanitizedMax ? min : ThreadLocalRandom.current().nextInt(min, sanitizedMax + 1);
   }

   private void queueCrystalAuraCombo(Entity target) {
      CrystalAuraPlus crystalAuraPlus = (CrystalAuraPlus)Modules.get().get(CrystalAuraPlus.class);
      if (crystalAuraPlus != null && crystalAuraPlus.isActive()) {
         crystalAuraPlus.queueSilentAuraCombo(target);
      }
   }

   private boolean shouldUseSprintCrystalCombo(Entity target) {
      CrystalAuraPlus crystalAuraPlus = (CrystalAuraPlus)Modules.get().get(CrystalAuraPlus.class);
      return crystalAuraPlus != null && crystalAuraPlus.canStartSilentAuraCombo(target);
   }

   private boolean isSprintKnockbackAttackReady(ClientPlayerEntity player) {
      return player != null && player.isSprinting() && player.getAttackCooldownProgress(0.5F) >= 0.848F;
   }

   private void prepareHitSwap(Entity target) {
      if (target instanceof PlayerEntity playerTarget) {
         HitSwap hitSwap = (HitSwap)Modules.get().get(HitSwap.class);
         if (hitSwap != null && hitSwap.isActive()) {
            hitSwap.prepareAxeForTarget(playerTarget);
         }
      }
   }

   private boolean shouldPrepareCriticalAttack(ClientPlayerEntity player, Entity target) {
      return this.critMode.get() != SilentAura.CritMode.Off && player.isSprinting() && this.canCriticalHit(player, target, true);
   }

   private boolean isCritLockedAndReady() {
      return this.mc.player != null
         && this.critMode.get() != SilentAura.CritMode.Off
         && this.aimTargetEntity != null
         && this.canCriticalHit(this.mc.player, this.aimTargetEntity, true);
   }

   private boolean canAttackWithAirCritTiming(ClientPlayerEntity player, Entity target) {
      if (player.isOnGround()) {
         return true;
      } else {
         return target instanceof LivingEntity && this.canBecomeAirCrit(player) ? this.canCriticalHit(player, target, true) : true;
      }
   }

   private boolean shouldHoldGroundHitForCriticalIntent(ClientPlayerEntity player, Entity target) {
      return this.critMode.get() == SilentAura.CritMode.AirCrit
         && player.isOnGround()
         && target instanceof LivingEntity
         && this.canBecomeAirCrit(player)
         && this.isCriticalIntentActive(target);
   }

   private boolean isCriticalIntentActive(Entity target) {
      if (target == null || this.critIntentEntityId != target.getId()) {
         return false;
      } else if (System.currentTimeMillis() <= this.critIntentUntilMs) {
         return true;
      } else {
         this.clearCriticalIntent();
         return false;
      }
   }

   private void clearCriticalIntent() {
      this.critIntentEntityId = Integer.MIN_VALUE;
      this.critIntentUntilMs = 0L;
   }

   private boolean canCriticalHit(ClientPlayerEntity player, Entity target, boolean allowSprintCancel) {
      return !(target instanceof LivingEntity)
         ? false
         : !player.isOnGround()
            && player.getAttackCooldownProgress(0.5F) >= 0.9F
            && this.isFallingForCritical(player)
            && !player.isClimbing()
            && !player.isTouchingWater()
            && !player.isInLava()
            && !player.hasStatusEffect(StatusEffects.BLINDNESS)
            && !player.hasStatusEffect(StatusEffects.SLOW_FALLING)
            && !player.hasStatusEffect(StatusEffects.LEVITATION)
            && !player.hasVehicle()
            && (allowSprintCancel || !player.isSprinting());
   }

   private boolean isFallingForCritical(ClientPlayerEntity player) {
      return player.fallDistance > 0.0F || player.getVelocity().y < -0.08;
   }

   private boolean canBecomeAirCrit(ClientPlayerEntity player) {
      return !player.isClimbing()
         && !player.isTouchingWater()
         && !player.isInLava()
         && !player.hasStatusEffect(StatusEffects.BLINDNESS)
         && !player.hasStatusEffect(StatusEffects.SLOW_FALLING)
         && !player.hasStatusEffect(StatusEffects.LEVITATION)
         && !player.hasVehicle();
   }

   private AimSmoothingProfile buildSmoothingProfile() {
      return switch ((SilentAura.SilentSmoothingProfile)this.smoothingProfile.get()) {
         case Instant -> AimSmoothingProfile.instant();
         case EaseOut -> new AimSmoothingProfile(SmoothingMode.EaseOut, 0.58, 64.0, 48.0, 1.8, 0.0);
         case Humanized -> AimSmoothingProfile.fastHuman();
         case ClutchHuman -> AimSmoothingProfile.clutchHuman();
         case Custom -> new AimSmoothingProfile(
            ((SilentAura.CustomSmoothingMode)this.customMode.get()).smoothingMode(),
            (Double)this.customSpeed.get(),
            (Double)this.customMaxYawStep.get(),
            (Double)this.customMaxPitchStep.get(),
            0.0,
            (Double)this.customJitter.get()
         );
      };
   }

   private AimSmoothingProfile spin360SmoothingProfile() {
      return new AimSmoothingProfile(SmoothingMode.Humanized, 1.0, 180.0, 90.0, 0.4, 0.9);
   }

   private void refreshRenderTarget(ClientPlayerEntity player) {
      if (this.aimTargetEntity != null && !this.aimTargetEntity.isRemoved() && this.aimTargetEntity.isAlive()) {
         this.updateTargetAngles(player, this.aimTargetEntity);
      }
   }

   private void updateTargetAngles(ClientPlayerEntity player, Entity target) {
      Vec3d resolvedTargetPoint = this.getTargetPoint(target);
      this.targetPoint = resolvedTargetPoint;
      this.targetAngles = AimMath.anglesTo(player, this.targetPoint);
   }

   private AimAngles targetAnglesForRender() {
      if (!this.spin360Active) {
         return this.targetAngles;
      } else {
         long now = System.currentTimeMillis();
         long elapsedMs = Math.max(0L, now - this.spin360StartedAt);
         if (elapsedMs >= 430L) {
            this.clearSpin360();
            return this.targetAngles;
         } else {
            double rawProgress = elapsedMs / 430.0;
            double progress = this.humanizedSpinProgress(rawProgress);
            double endpointScale = this.endpointScale(rawProgress);
            this.updateSpin360Jitter(now);
            double yawWobble = endpointScale
               * (
                  Math.sin(rawProgress * Math.PI * 2.0 + this.spin360YawPhase) * 4.8
                     + Math.sin(rawProgress * Math.PI * 7.0 + this.spin360PitchPhase) * 4.8 * 0.35
                     + this.spin360YawJitter
               );
            double pitchWobble = endpointScale
               * (
                  Math.sin(rawProgress * Math.PI * 3.0 + this.spin360PitchPhase) * 3.2
                     + Math.sin(rawProgress * Math.PI * 9.0 + this.spin360YawPhase) * 3.2 * 0.25
                     + this.spin360PitchJitter
               );
            float yaw = (float)(this.spin360StartYaw + this.spin360Direction * 360.0 * progress + yawWobble);
            float pitch = (float)(this.targetAngles.pitch() + pitchWobble);
            return new AimAngles(yaw, pitch).clampedPitch();
         }
      }
   }

   private double smoothSpinProgress(double progress) {
      double t = AimMath.clamp(progress, 0.0, 1.0);
      return t * t * t * (t * (t * 6.0 - 15.0) + 10.0);
   }

   private double humanizedSpinProgress(double progress) {
      double t = AimMath.clamp(progress, 0.0, 1.0);
      double eased = this.smoothSpinProgress(t);
      double wobble = this.endpointScale(t)
         * (Math.sin(t * Math.PI * 2.0 + this.spin360YawPhase) * 0.014 + Math.sin(t * Math.PI * 5.0 + this.spin360PitchPhase) * 0.014 * 0.45);
      return AimMath.clamp(eased + wobble, 0.0, 1.0);
   }

   private double endpointScale(double progress) {
      return Math.sin(AimMath.clamp(progress, 0.0, 1.0) * Math.PI);
   }

   private void updateSpin360Jitter(long now) {
      ThreadLocalRandom random = ThreadLocalRandom.current();
      if (now >= this.nextSpin360JitterAt) {
         this.spin360TargetYawJitter = random.nextDouble(-1.6, 1.6);
         this.spin360TargetPitchJitter = random.nextDouble(-1.1, 1.1);
         this.nextSpin360JitterAt = now + random.nextLong(18L, 56L);
      }

      this.spin360YawJitter = this.spin360YawJitter + (this.spin360TargetYawJitter - this.spin360YawJitter) * 0.45;
      this.spin360PitchJitter = this.spin360PitchJitter + (this.spin360TargetPitchJitter - this.spin360PitchJitter) * 0.45;
   }

   private void tryStartSpin360(ClientPlayerEntity player) {
      if ((Boolean)this.spin360Mode.get() && !this.spin360Active && player != null) {
         int chance = (Integer)this.spin360Chance.get();
         if (chance > 0 && ThreadLocalRandom.current().nextInt(100) < chance) {
            this.spin360Active = true;
            this.spin360StartedAt = System.currentTimeMillis();
            this.spin360StartYaw = player.getYaw();
            this.spin360Direction = ThreadLocalRandom.current().nextBoolean() ? 1 : -1;
            this.spin360YawPhase = ThreadLocalRandom.current().nextDouble(0.0, Math.PI * 2);
            this.spin360PitchPhase = ThreadLocalRandom.current().nextDouble(0.0, Math.PI * 2);
            this.spin360YawJitter = 0.0;
            this.spin360PitchJitter = 0.0;
            this.spin360TargetYawJitter = 0.0;
            this.spin360TargetPitchJitter = 0.0;
            this.nextSpin360JitterAt = this.spin360StartedAt;
         }
      }
   }

   private void clearSpin360() {
      this.spin360Active = false;
      this.spin360StartedAt = 0L;
      this.spin360StartYaw = 0.0F;
      this.spin360Direction = 1;
      this.spin360YawPhase = 0.0;
      this.spin360PitchPhase = 0.0;
      this.spin360YawJitter = 0.0;
      this.spin360PitchJitter = 0.0;
      this.spin360TargetYawJitter = 0.0;
      this.spin360TargetPitchJitter = 0.0;
      this.nextSpin360JitterAt = 0L;
   }

   private void clearAimTarget() {
      this.targetAngles = null;
      this.targetPoint = null;
      this.aimTargetEntity = null;
      this.clearSpin360();
      this.clearCriticalIntent();
      SilentAimSystem.get().clearOwner("silent-aura");
      this.bodyAimOffset.reset();
      this.chinAimOffset.reset();
      this.microMouseMovement.reset();
   }

   private Vec3d bestVisibleTargetPoint(Entity target) {
      return VisibleAimPointResolver.bestVisiblePoint(this.mc.player, this.mc.world, target, (Double)this.range.get(), 0.08);
   }

   private boolean isVisibleAimPoint(Vec3d point) {
      return this.mc.player != null && this.mc.world != null && point != null
         ? VisibleAimPointResolver.hasLineOfSight(this.mc.player, this.mc.world, this.mc.player.getEyePos(), point)
         : false;
   }

   private static enum AimTarget implements SilentAura.AimTargetOption {
      Head,
      Body,
      Chin,
      HeadBody;

      @Override
      public SilentAura.AimTarget aimTarget() {
         return this;
      }
   }

   private interface AimTargetOption {
      SilentAura.AimTarget aimTarget();
   }

   private static enum CritMode {
      Off,
      AirCrit;
   }

   private static enum CustomSmoothingMode {
      Instant(SmoothingMode.Instant),
      EaseOut(SmoothingMode.EaseOut),
      Humanized(SmoothingMode.Humanized);

      private final SmoothingMode smoothingMode;

      private CustomSmoothingMode(SmoothingMode smoothingMode) {
         this.smoothingMode = smoothingMode;
      }

      private SmoothingMode smoothingMode() {
         return this.smoothingMode;
      }
   }

   private static enum LegacyCombatRandomization {
      Normal,
      Extra,
      ExtraPlus;
   }

   private static enum PerfectTiming {
      Early,
      Full,
      Late;
   }

   private record Rotation(float yaw, float pitch) {
   }

   private static enum SilentAimTarget implements SilentAura.AimTargetOption {
      Body(SilentAura.AimTarget.Body),
      Chin(SilentAura.AimTarget.Chin);

      private final SilentAura.AimTarget aimTarget;

      private SilentAimTarget(SilentAura.AimTarget aimTarget) {
         this.aimTarget = aimTarget;
      }

      @Override
      public SilentAura.AimTarget aimTarget() {
         return this.aimTarget;
      }
   }

   private static enum SilentSmoothingProfile {
      Instant,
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

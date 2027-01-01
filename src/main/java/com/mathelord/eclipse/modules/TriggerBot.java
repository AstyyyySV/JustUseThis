package com.mathelord.eclipse.modules;

import com.mathelord.eclipse.combat.Access;
import com.mathelord.eclipse.EclipseAddon;
import com.mathelord.eclipse.hud.ModuleStatusReporter;
import com.mathelord.eclipse.input.ActivationClickSuppressor;
import com.mathelord.eclipse.input.CpsTracker;
import java.util.concurrent.ThreadLocalRandom;
import meteordevelopment.meteorclient.events.world.TickEvent.Pre;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.settings.EnumSetting.Builder;
import meteordevelopment.meteorclient.systems.friends.Friends;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.systems.modules.Modules;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.util.Hand;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.client.network.ClientPlayerEntity;

public class TriggerBot extends Module {
   private static final float PERFECT_COOLDOWN_THRESHOLD = 0.99F;
   private static final float PERFECT_EARLY_COOLDOWN_THRESHOLD = 0.848F;
   private static final int PERFECT_LATE_EXTRA_MIN_MS = 80;
   private static final int PERFECT_LATE_EXTRA_MAX_MS = 180;
   private static final float CRIT_COOLDOWN_THRESHOLD = 0.9F;
   private static final double FALLING_VELOCITY_THRESHOLD = -0.08;
   private final SettingGroup sgGeneral = this.settings.getDefaultGroup();
   private final SettingGroup sgSwing = this.settings.createGroup("Swing");
   private final Setting<TriggerBot.CritMode> critMode = this.sgSwing
      .add(
         ((Builder)((Builder)((Builder)new Builder().name("crit-mode"))
                  .description("Off disables crit timing. AirCrit attacks normally on ground and waits for critical timing in air."))
               .defaultValue(TriggerBot.CritMode.AirCrit))
            .build()
      );
   private final Setting<Integer> perfectEarlySwingChance = this.sgSwing
      .add(
         ((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)new meteordevelopment.meteorclient.settings.IntSetting.Builder()
                     .name("perfect-early-swing"))
                  .description("Chance that a Perfect swing attacks slightly before full cooldown."))
               .defaultValue(0))
            .range(0, 100)
            .sliderRange(0, 100)
            .build()
      );
   private final Setting<Integer> perfectLateSwingChance = this.sgSwing
      .add(
         ((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)new meteordevelopment.meteorclient.settings.IntSetting.Builder()
                     .name("perfect-late-swing"))
                  .description("Chance that a Perfect swing waits extra time after full cooldown."))
               .defaultValue(0))
            .range(0, 100)
            .sliderRange(0, 100)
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
   private final Setting<Boolean> pauseOnConsume = this.sgGeneral
      .add(
         ((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)new meteordevelopment.meteorclient.settings.BoolSetting.Builder()
                     .name("pause-on-consume"))
                  .description("Do not attack while eating or drinking."))
               .defaultValue(true))
            .build()
      );
   private final Setting<Boolean> releaseShield = this.sgGeneral
      .add(
         ((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)new meteordevelopment.meteorclient.settings.BoolSetting.Builder()
                     .name("release-shield"))
                  .description("Briefly stop blocking with a shield before attacking."))
               .defaultValue(true))
            .build()
      );
   private final Setting<Boolean> holdMouse = this.sgGeneral
      .add(
         ((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)new meteordevelopment.meteorclient.settings.BoolSetting.Builder()
                     .name("hold-mouse"))
                  .description("Only trigger while left mouse is held. Physical left-click attacks are blocked."))
               .defaultValue(false))
            .build()
      );
   private long nextAttackAt;
   private TriggerBot.PerfectTiming perfectTiming = TriggerBot.PerfectTiming.Full;
   private boolean lateSwingDelayQueued;

   public TriggerBot() {
      super(EclipseAddon.ECLIPSE_CATEGORY, "triggerbot", "Automatically swings when a player is under your crosshair.");
   }

   public void onActivate() {
      this.perfectTiming = this.rollPerfectTiming();
      this.scheduleNext(0);
      ActivationClickSuppressor.armIfAttackKeyHeld((Boolean)this.holdMouse.get());
      this.reportStatus("Ready", "watching crosshair", ModuleStatusReporter.StatusLevel.Info, 10);
   }

   public void onDeactivate() {
      ActivationClickSuppressor.clear();
      ModuleStatusReporter.clear(this);
   }

   private void scheduleNext(int overrideDelay) {
      this.lateSwingDelayQueued = false;
      if (overrideDelay > 0) {
         this.nextAttackAt = System.currentTimeMillis() + overrideDelay;
      } else {
         this.nextAttackAt = System.currentTimeMillis();
      }
   }

   @EventHandler
   private void onTick(Pre event) {
      if (!Access.allowed()) { ActivationClickSuppressor.clear(); if (this.isActive()) { this.warning("Blocked: only your own world, as OP, or a server without other players."); this.toggle(); } return; }
      if (this.mc.player != null && this.mc.world != null && this.mc.interactionManager != null) {
         long now = System.currentTimeMillis();
         if (now < this.nextAttackAt) {
            this.reportStatus("Delay", Math.max(0L, this.nextAttackAt - now) + "ms", ModuleStatusReporter.StatusLevel.Waiting, 25);
         } else {
            ClientPlayerEntity player = this.mc.player;
            if (this.shouldWaitForHoldMouse()) {
               ActivationClickSuppressor.armIfAttackKeyHeld((Boolean)this.holdMouse.get());
               this.reportStatus("Waiting", "mouse hold required", ModuleStatusReporter.StatusLevel.Waiting, 55);
               this.scheduleNext(40);
            } else {
               ActivationClickSuppressor.armIfAttackKeyHeld((Boolean)this.holdMouse.get());
               if (this.mc.crosshairTarget instanceof EntityHitResult entityHit) {
                  if (this.shouldPauseForConsume(player)) {
                     this.reportStatus("Paused", "eating or drinking", ModuleStatusReporter.StatusLevel.Waiting, 35);
                     this.scheduleNext(80);
                  } else {
                     Entity entity = entityHit.getEntity();
                     if (!(entity instanceof PlayerEntity playerTarget && entity != this.mc.player)) {
                        this.reportStatus("Waiting", "not a player", ModuleStatusReporter.StatusLevel.Waiting, 15);
                        this.scheduleNext(60);
                     } else if ((Boolean)this.ignoreFriends.get() && Friends.get().isFriend(playerTarget)) {
                        this.reportStatus("Waiting", this.filteredPlayerReason(playerTarget), ModuleStatusReporter.StatusLevel.Waiting, 20);
                        this.scheduleNext(80);
                     } else if (playerTarget.isDead() || playerTarget.isRemoved()) {
                        this.reportStatus("Waiting", "target dead", ModuleStatusReporter.StatusLevel.Waiting, 20);
                        this.scheduleNext(80);
                     } else if (!this.isAttackCooldownReady(player, playerTarget)) {
                        this.reportStatus(
                           "Cooldown",
                           playerTarget.getName().getString() + " " + Math.round(player.getAttackCooldownProgress(0.0F) * 100.0F) + "%",
                           ModuleStatusReporter.StatusLevel.Waiting,
                           45
                        );
                        this.scheduleNext(50);
                     } else if (!this.canAttackWithCritTiming(player, playerTarget)) {
                        this.reportStatus("Crit Timing", playerTarget.getName().getString(), ModuleStatusReporter.StatusLevel.Waiting, 45);
                        this.scheduleNext(50);
                     } else if (this.shouldQueueLateSwingDelay()) {
                        this.reportStatus("Reacting", playerTarget.getName().getString(), ModuleStatusReporter.StatusLevel.Working, 50);
                     } else {
                        if (this.shouldReleaseShieldBeforeAttack(player)) {
                           this.mc.interactionManager.stopUsingItem(player);
                        }

                        if (this.shouldPrepareCriticalAttack(player, playerTarget)) {
                           player.setSprinting(false);
                        }

                        this.prepareHitSwap(playerTarget);
                        this.mc.interactionManager.attackEntity(player, playerTarget);
                        CpsTracker.recordDirectLeftClick();
                        player.swingHand(Hand.MAIN_HAND);
                        this.reportStatus("Triggered", playerTarget.getName().getString(), ModuleStatusReporter.StatusLevel.Working, 60);
                        this.perfectTiming = this.rollPerfectTiming();
                        this.scheduleNext(0);
                     }
                  }
               } else {
                  this.reportStatus("Scanning", "crosshair empty", ModuleStatusReporter.StatusLevel.Info, 10);
                  this.scheduleNext(40);
               }
            }
         }
      }
   }

   private void reportStatus(String activity, String detail, ModuleStatusReporter.StatusLevel level, int priority) {
      ModuleStatusReporter.update(this, activity, detail, level, priority);
   }

   public boolean shouldSuppressPhysicalAttackMouseClick(int button) {
      return (Boolean)this.holdMouse.get() && button == 0;
   }

   private boolean shouldWaitForHoldMouse() {
      return (Boolean)this.holdMouse.get() && !this.isAttackKeyPressed();
   }

   private boolean isAttackKeyPressed() {
      return this.mc.options != null && this.mc.options.attackKey.isPressed();
   }

   private void prepareHitSwap(PlayerEntity target) {
      HitSwap hitSwap = (HitSwap)Modules.get().get(HitSwap.class);
      if (hitSwap != null && hitSwap.isActive()) {
         hitSwap.prepareAxeForTarget(target, (Boolean)this.holdMouse.get());
      }
   }

   private boolean isAttackCooldownReady(ClientPlayerEntity player, Entity target) {
      float threshold = this.perfectTiming == TriggerBot.PerfectTiming.Early ? 0.848F : 0.99F;
      if (this.critMode.get() == TriggerBot.CritMode.AirCrit && !player.isOnGround() && target instanceof LivingEntity && this.canBecomeAirCrit(player)) {
         threshold = Math.min(threshold, 0.9F);
      }

      return player.getAttackCooldownProgress(0.0F) >= threshold;
   }

   private boolean shouldQueueLateSwingDelay() {
      if (this.perfectTiming == TriggerBot.PerfectTiming.Late && !this.lateSwingDelayQueued) {
         this.lateSwingDelayQueued = true;
         this.nextAttackAt = System.currentTimeMillis() + this.randomRange(80, 180);
         return true;
      } else {
         return false;
      }
   }

   private TriggerBot.PerfectTiming rollPerfectTiming() {
      ThreadLocalRandom random = ThreadLocalRandom.current();
      if (random.nextInt(100) < (Integer)this.perfectEarlySwingChance.get()) {
         return TriggerBot.PerfectTiming.Early;
      } else {
         return random.nextInt(100) < this.perfectLateSwingChance.get() ? TriggerBot.PerfectTiming.Late : TriggerBot.PerfectTiming.Full;
      }
   }

   private int randomRange(int min, int max) {
      int sanitizedMax = Math.max(min, max);
      return min == sanitizedMax ? min : ThreadLocalRandom.current().nextInt(min, sanitizedMax + 1);
   }

   private boolean canAttackWithCritTiming(ClientPlayerEntity player, Entity target) {
      return switch ((TriggerBot.CritMode)this.critMode.get()) {
         case Off -> true;
         case AirCrit -> this.canAttackWithAirCritTiming(player, target);
      };
   }

   private boolean canAttackWithAirCritTiming(ClientPlayerEntity player, Entity target) {
      if (player.isOnGround()) {
         return true;
      } else {
         return target instanceof LivingEntity && this.canBecomeAirCrit(player) ? this.canCriticalHit(player, target, true) : true;
      }
   }

   private boolean shouldPrepareCriticalAttack(ClientPlayerEntity player, Entity target) {
      return this.critMode.get() != TriggerBot.CritMode.Off && player.isSprinting() && this.canCriticalHit(player, target, true);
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

   public LivingEntity getFocusTarget() {
      if (this.mc.player != null && this.mc.world != null) {
         if (this.mc.crosshairTarget instanceof EntityHitResult entityHit) {
            if (!(entityHit.getEntity() instanceof PlayerEntity player && player != this.mc.player)) {
               return null;
            } else if ((Boolean)this.ignoreFriends.get() && Friends.get().isFriend(player)) {
               return null;
            } else {
               return !player.isDead() && !player.isRemoved() ? player : null;
            }
         } else {
            return null;
         }
      } else {
         return null;
      }
   }

   private String filteredPlayerReason(PlayerEntity player) {
      return "friend " + player.getName().getString();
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

   private static enum CritMode {
      Off,
      AirCrit;
   }

   private static enum PerfectTiming {
      Early,
      Full,
      Late;
   }
}

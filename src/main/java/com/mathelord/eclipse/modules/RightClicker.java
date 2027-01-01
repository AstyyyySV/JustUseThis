package com.mathelord.eclipse.modules;

import com.mathelord.eclipse.combat.Access;
import com.mathelord.eclipse.EclipseAddon;
import com.mathelord.eclipse.input.RealClickSimulator;
import java.util.concurrent.ThreadLocalRandom;
import meteordevelopment.meteorclient.events.world.TickEvent.Pre;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.settings.BoolSetting.Builder;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.util.math.MathHelper;

public class RightClicker extends Module {
   private static final long MAX_SCHEDULE_CATCH_UP_MS = 200L;
   private final SettingGroup sgGeneral = this.settings.getDefaultGroup();
   private final Setting<Boolean> holdMouse = this.sgGeneral
      .add(
         ((Builder)((Builder)((Builder)new Builder().name("hold-mouse")).description("Only right-click while right mouse is held.")).defaultValue(false))
            .build()
      );
   private final Setting<Double> minCps = this.sgGeneral
      .add(
         ((meteordevelopment.meteorclient.settings.DoubleSetting.Builder)((meteordevelopment.meteorclient.settings.DoubleSetting.Builder)new meteordevelopment.meteorclient.settings.DoubleSetting.Builder()
                  .name("min-cps"))
               .description("Minimum right clicks per second."))
            .defaultValue(10.0)
            .range(1.0, 25.0)
            .sliderRange(1.0, 20.0)
            .decimalPlaces(1)
            .build()
      );
   private final Setting<Double> maxCps = this.sgGeneral
      .add(
         ((meteordevelopment.meteorclient.settings.DoubleSetting.Builder)((meteordevelopment.meteorclient.settings.DoubleSetting.Builder)new meteordevelopment.meteorclient.settings.DoubleSetting.Builder()
                  .name("max-cps"))
               .description("Maximum right clicks per second."))
            .defaultValue(14.0)
            .range(1.0, 25.0)
            .sliderRange(1.0, 20.0)
            .decimalPlaces(1)
            .build()
      );
   private final Setting<RightClicker.Randomization> randomization = this.sgGeneral
      .add(
         ((meteordevelopment.meteorclient.settings.EnumSetting.Builder)((meteordevelopment.meteorclient.settings.EnumSetting.Builder)((meteordevelopment.meteorclient.settings.EnumSetting.Builder)new meteordevelopment.meteorclient.settings.EnumSetting.Builder()
                     .name("randomization"))
                  .description("Controls the randomness of CPS to avoid detection."))
               .defaultValue(RightClicker.Randomization.ExtraPlus))
            .build()
      );
   private long sessionStartAt;
   private long nextClickAt;
   private long nextRhythmShiftAt;
   private double sessionCpsBias;
   private double rhythmOffset;
   private int clicksSincePause;
   private boolean active;

   public RightClicker() {
      super(EclipseAddon.ECLIPSE_CATEGORY, "right-clicker", "Automatically right-clicks for you.", new String[]{"rclicker"});
   }

   public void onActivate() {
      this.resetState();
   }

   public void onDeactivate() {
      this.resetState();
   }

   @EventHandler
   private void onTick(Pre event) {
      if (!Access.allowed()) { if (this.isActive()) { this.warning("Blocked: only your own world, as OP, or a server without other players."); this.toggle(); } return; }
      if (this.mc.player == null || this.mc.world == null || this.mc.interactionManager == null || this.mc.currentScreen != null) {
         this.resetState();
      } else if (this.shouldWaitForHoldMouse()) {
         this.resetState();
      } else {
         long now = System.currentTimeMillis();
         if (!this.active) {
            this.startSession(now);
         } else if (now >= this.nextClickAt) {
            long dueAt = this.nextClickAt;
            RealClickSimulator.rightClick();
            this.scheduleNext(now, dueAt);
         }
      }
   }

   private void startSession(long now) {
      this.active = true;
      this.sessionStartAt = now;
      this.nextRhythmShiftAt = now + this.randomInt(300, 900);
      this.sessionCpsBias = this.randomization.get() == RightClicker.Randomization.ExtraPlus ? this.randomDouble(0.93, 1.07) : 1.0;
      this.rhythmOffset = this.randomDouble(-0.05, 0.05);
      this.clicksSincePause = 0;
      this.nextClickAt = now + this.nextDelay(now);
   }

   private void scheduleNext(long now, long dueAt) {
      if (this.shouldMicroPause(now)) {
         this.clicksSincePause = 0;
         this.shiftRhythm(now);
         this.nextClickAt = now + this.randomInt(120, 380);
      } else {
         long baseAt = now - dueAt > 200L ? now : dueAt;
         this.nextClickAt = baseAt + this.nextDelay(now);
         this.clicksSincePause++;
      }
   }

   private long nextDelay(long now) {
      double min = Math.min((Double)this.minCps.get(), (Double)this.maxCps.get());
      double max = Math.max((Double)this.minCps.get(), (Double)this.maxCps.get());
      double cps = this.randomDouble(min, max);
      double base = 1000.0 / cps;

      return switch ((RightClicker.Randomization)this.randomization.get()) {
         case Normal -> Math.round(MathHelper.clamp(base, 35.0, 1200.0));
         case Extra, ExtraPlus -> this.humanDelay(base, now);
      };
   }

   private long humanDelay(double base, long now) {
      if (now >= this.nextRhythmShiftAt) {
         this.shiftRhythm(now);
      }

      double bias = this.sessionCpsBias * (1.0 + this.rhythmOffset * 0.6) * this.fatigueMultiplier(now);
      double adjusted = base / bias;
      double sigma = adjusted * this.randomDouble(0.05, 0.14) + 5.0;
      double gaussian = MathHelper.clamp(ThreadLocalRandom.current().nextGaussian(), -2.0, 2.5);
      double asymmetric = gaussian >= 0.0 ? gaussian * 1.1 : gaussian * 0.75;
      double delay = adjusted + asymmetric * sigma + this.randomInt(-10, 10) * 0.4;
      if (this.clicksSincePause > 3 && this.randomDouble(0.0, 1.0) < 0.07) {
         delay += this.randomInt(8, 30);
      }

      return Math.round(MathHelper.clamp(delay, 35.0, 650.0));
   }

   private boolean shouldMicroPause(long now) {
      if (this.randomization.get() == RightClicker.Randomization.ExtraPlus && this.clicksSincePause >= 5) {
         long heldMs = now - this.sessionStartAt;
         if (heldMs < 1000L) {
            return false;
         } else {
            double holdPressure = MathHelper.clamp((heldMs - 1000.0) / 20000.0, 0.0, 0.03);
            double streakPressure = MathHelper.clamp((this.clicksSincePause - 9) / 22.0, 0.0, 0.04);
            return this.randomDouble(0.0, 1.0) < 0.008 + holdPressure + streakPressure;
         }
      } else {
         return false;
      }
   }

   private double fatigueMultiplier(long now) {
      if (this.randomization.get() != RightClicker.Randomization.ExtraPlus) {
         return 1.0;
      } else {
         double secs = (now - this.sessionStartAt) / 1000.0;
         return secs <= 4.0 ? 1.0 : 1.0 - MathHelper.clamp((secs - 4.0) * 0.01, 0.0, 0.12);
      }
   }

   private void shiftRhythm(long now) {
      this.rhythmOffset = MathHelper.clamp(this.rhythmOffset + ThreadLocalRandom.current().nextGaussian() * 0.04, -0.14, 0.14);
      this.nextRhythmShiftAt = now + this.randomInt(300, 1100);
   }

   private void resetState() {
      this.active = false;
      this.sessionStartAt = 0L;
      this.nextClickAt = 0L;
      this.nextRhythmShiftAt = 0L;
      this.sessionCpsBias = 0.0;
      this.rhythmOffset = 0.0;
      this.clicksSincePause = 0;
   }

   private boolean shouldWaitForHoldMouse() {
      return (Boolean)this.holdMouse.get() && !this.isUseKeyPressed();
   }

   private boolean isUseKeyPressed() {
      return this.mc.options != null && this.mc.options.useKey.isPressed();
   }

   private int randomInt(int min, int max) {
      return min == max ? min : ThreadLocalRandom.current().nextInt(Math.min(min, max), Math.max(min, max) + 1);
   }

   private double randomDouble(double min, double max) {
      return min == max ? min : ThreadLocalRandom.current().nextDouble(Math.min(min, max), Math.max(min, max));
   }

   private static enum Randomization {
      Normal,
      Extra,
      ExtraPlus;
   }
}

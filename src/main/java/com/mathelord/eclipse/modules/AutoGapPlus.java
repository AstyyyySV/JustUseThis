package com.mathelord.eclipse.modules;

import com.mathelord.eclipse.combat.Access;
import com.mathelord.eclipse.EclipseAddon;
import com.mathelord.eclipse.hud.ModuleStatusReporter;
import com.mathelord.eclipse.input.RealClickSimulator;
import com.mathelord.eclipse.util.InventorySlots;
import meteordevelopment.meteorclient.events.meteor.MouseClickEvent;
import meteordevelopment.meteorclient.events.world.TickEvent.Pre;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.settings.DoubleSetting.Builder;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.utils.misc.input.KeyAction;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;

public class AutoGapPlus extends Module {
   private static final int HOTBAR_SIZE = 9;
   private static final int MAX_INTERRUPTION_RESTARTS = 3;
   private static boolean anyEatingGap;
   private final SettingGroup sgGeneral = this.settings.getDefaultGroup();
   private final Setting<Double> health = this.sgGeneral
      .add(
         ((Builder)((Builder)new Builder().name("health")).description("Eat a golden apple when health is at or below this value. Full health is 20."))
            .defaultValue(10.0)
            .range(1.0, 20.0)
            .sliderRange(1.0, 20.0)
            .decimalPlaces(1)
            .build()
      );
   private final Setting<Double> dangerHealth = this.sgGeneral
      .add(
         ((Builder)((Builder)new Builder().name("danger-health"))
               .description("After eating a gap, allow another one only when effective health is at or below this emergency value."))
            .defaultValue(6.0)
            .range(1.0, 20.0)
            .sliderRange(1.0, 20.0)
            .decimalPlaces(1)
            .build()
      );
   private final Setting<Boolean> includeEnchanted = this.sgGeneral
      .add(
         ((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)new meteordevelopment.meteorclient.settings.BoolSetting.Builder()
                     .name("enchanted-gaps"))
                  .description("Also allow enchanted golden apples."))
               .defaultValue(true))
            .build()
      );
   private final Setting<Boolean> preferOffhand = this.sgGeneral
      .add(
         ((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)new meteordevelopment.meteorclient.settings.BoolSetting.Builder()
                     .name("prefer-offhand"))
                  .description("Use an offhand golden apple before hotbar apples."))
               .defaultValue(true))
            .build()
      );
   private final Setting<Boolean> restoreSlot = this.sgGeneral
      .add(
         ((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)new meteordevelopment.meteorclient.settings.BoolSetting.Builder()
                     .name("restore-slot"))
                  .description("Switch back to the previous hotbar slot after eating a hotbar apple."))
               .defaultValue(true))
            .build()
      );
   private final Setting<Integer> retryDelayMs = this.sgGeneral
      .add(
         ((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)new meteordevelopment.meteorclient.settings.IntSetting.Builder()
                     .name("retry-delay-ms"))
                  .description("Delay before retrying after a failed swap or use input."))
               .defaultValue(220))
            .range(50, 1000)
            .sliderRange(100, 500)
            .build()
      );
   private final Setting<Integer> postEatDelayMs = this.sgGeneral
      .add(
         ((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)new meteordevelopment.meteorclient.settings.IntSetting.Builder()
                     .name("post-eat-delay-ms"))
                  .description("Minimum delay after successfully eating a gap before AutoGap+ may eat another one."))
               .defaultValue(2500))
            .range(250, 10000)
            .sliderRange(500, 5000)
            .build()
      );
   private boolean eating;
   private boolean useStarted;
   private boolean usingHotbarSlot;
   private int previousSlot = -1;
   private int activeGapSlot = -1;
   private int initialGapCount;
   private long nextTryAt;
   private boolean recoveringAfterEat;
   private boolean waitingForHealthRecovery;
   private int interruptionRestarts;

   public AutoGapPlus() {
      super(
         EclipseAddon.ECLIPSE_CATEGORY,
         "autogap+",
         "Eats a hotbar or offhand golden apple with real use input when health is low.",
         new String[]{"auto-gap-plus"}
      );
   }

   public void onActivate() {
      this.reset(false);
      this.report("Ready", this.thresholdText(), ModuleStatusReporter.StatusLevel.Info, 10);
   }

   public void onDeactivate() {
      this.reset(true);
      ModuleStatusReporter.clear(this);
   }

   public boolean isEatingGap() {
      return this.eating;
   }

   public static boolean isAnyEatingGap() {
      return anyEatingGap;
   }

   @EventHandler
   private void onTick(Pre event) {
      if (!Access.allowed()) { this.reset(true); if (this.isActive()) { this.warning("Blocked: only your own world, as OP, or a server without other players."); this.toggle(); } return; }
      if (this.mc.player == null || this.mc.world == null || this.mc.options == null || this.mc.currentScreen != null) {
         this.reset(true);
      } else if (this.eating) {
         this.updateEating();
      } else {
         long now = System.currentTimeMillis();
         boolean recoveryDanger = false;
         if (this.waitingForHealthRecovery) {
            if (!this.shouldEatNow()) {
               this.clearRecoveryWait();
            } else {
               if (!this.shouldEatDuringRecovery()) {
                  this.report("Recovery", this.recoveryText(), ModuleStatusReporter.StatusLevel.Waiting, 20);
                  return;
               }

               recoveryDanger = true;
               this.clearRecoveryWait();
            }
         }

         if (!this.shouldEatNow()) {
            this.report("Ready", this.thresholdText(), ModuleStatusReporter.StatusLevel.Info, 10);
         } else if (!recoveryDanger && now < this.nextTryAt) {
            this.report(
               this.recoveringAfterEat ? "Recovering" : "Delay", Math.max(0L, this.nextTryAt - now) + "ms", ModuleStatusReporter.StatusLevel.Waiting, 20
            );
         } else {
            this.recoveringAfterEat = false;
            AutoGapPlus.GapSource gap = this.findGap();
            if (gap == null) {
               this.report("No Gap", this.currentHealthText(), ModuleStatusReporter.StatusLevel.Warning, 50);
               this.delayRetry(now);
            } else {
               this.startEating(gap, now);
            }
         }
      }
   }

   private void startEating(AutoGapPlus.GapSource gap, long now) {
      this.previousSlot = InventorySlots.selected(this.mc.player.getInventory());
      this.usingHotbarSlot = gap.hotbarSlot() >= 0;
      this.activeGapSlot = gap.hotbarSlot();
      if (this.usingHotbarSlot && this.previousSlot != gap.hotbarSlot() && !RealClickSimulator.hotbarSlot(gap.hotbarSlot())) {
         this.report("Swap Failed", "slot " + (gap.hotbarSlot() + 1), ModuleStatusReporter.StatusLevel.Warning, 55);
         this.reset(true);
         this.delayRetry(now);
      } else if (!RealClickSimulator.holdRightClick()) {
         this.report("Use Failed", "right click", ModuleStatusReporter.StatusLevel.Warning, 55);
         this.reset(true);
         this.delayRetry(now);
      } else {
         this.eating = true;
         anyEatingGap = true;
         this.useStarted = false;
         this.initialGapCount = this.currentGapCount();
         this.interruptionRestarts = 0;
         this.report("Eating", gap.name(), ModuleStatusReporter.StatusLevel.Working, 75);
      }
   }

   private void updateEating() {
      if (this.mc.player.isUsingItem() && this.isGoldenApple(this.mc.player.getActiveItem())) {
         this.useStarted = true;
         RealClickSimulator.holdRightClick();
         this.report("Eating", this.currentHealthText(), ModuleStatusReporter.StatusLevel.Working, 75);
      } else if (this.shouldResumeInterruptedEat()) {
         this.interruptionRestarts++;
         RealClickSimulator.holdRightClick();
         this.report("Resuming", this.currentHealthText(), ModuleStatusReporter.StatusLevel.Working, 72);
      } else if (!this.useStarted && this.isHoldingGapForUse()) {
         RealClickSimulator.holdRightClick();
         this.report("Starting", this.currentHealthText(), ModuleStatusReporter.StatusLevel.Working, 70);
      } else {
         boolean completedEat = this.hasConsumedGap();
         this.reset(true);
         if (completedEat) {
            this.delayAfterSuccessfulEat(System.currentTimeMillis());
         } else {
            this.delayRetry(System.currentTimeMillis());
         }

         this.report("Ready", this.thresholdText(), ModuleStatusReporter.StatusLevel.Info, 10);
      }
   }

   private boolean shouldResumeInterruptedEat() {
      return this.useStarted && this.interruptionRestarts < 3 && !this.hasConsumedGap() && this.isHoldingGapForUse();
   }

   private boolean isHoldingGapForUse() {
      if (this.mc.player == null) {
         return false;
      } else if (this.mc.player.isUsingItem() && this.isGoldenApple(this.mc.player.getActiveItem())) {
         return true;
      } else {
         return this.usingHotbarSlot && this.isGoldenApple(this.mc.player.getMainHandStack())
            ? true
            : !this.usingHotbarSlot && this.isGoldenApple(this.mc.player.getOffHandStack());
      }
   }

   private boolean hasConsumedGap() {
      return this.useStarted && this.initialGapCount > 0 && this.currentGapCount() < this.initialGapCount;
   }

   private int currentGapCount() {
      if (this.mc.player == null) {
         return 0;
      } else {
         ItemStack stack;
         if (this.usingHotbarSlot) {
            if (this.activeGapSlot < 0 || this.activeGapSlot >= 9) {
               return 0;
            }

            stack = this.mc.player.getInventory().getStack(this.activeGapSlot);
         } else {
            stack = this.mc.player.getOffHandStack();
         }

         return this.isGoldenApple(stack) ? stack.getCount() : 0;
      }
   }

   private AutoGapPlus.GapSource findGap() {
      if ((Boolean)this.preferOffhand.get() && this.isGoldenApple(this.mc.player.getOffHandStack())) {
         return new AutoGapPlus.GapSource(-1, "offhand");
      } else {
         int hotbarSlot = this.findHotbarGap();
         if (hotbarSlot >= 0) {
            return new AutoGapPlus.GapSource(hotbarSlot, "slot " + (hotbarSlot + 1));
         } else {
            return !this.preferOffhand.get() && this.isGoldenApple(this.mc.player.getOffHandStack()) ? new AutoGapPlus.GapSource(-1, "offhand") : null;
         }
      }
   }

   private int findHotbarGap() {
      for (int slot = 0; slot < 9; slot++) {
         if (this.isGoldenApple(this.mc.player.getInventory().getStack(slot))) {
            return slot;
         }
      }

      return -1;
   }

   private boolean isGoldenApple(ItemStack stack) {
      if (stack == null || stack.isEmpty()) {
         return false;
      } else {
         return stack.isOf(Items.GOLDEN_APPLE) ? true : (Boolean)this.includeEnchanted.get() && stack.isOf(Items.ENCHANTED_GOLDEN_APPLE);
      }
   }

   private boolean shouldEatNow() {
      return this.mc.player == null ? false : this.effectiveHealth() <= (Double)this.health.get();
   }

   private boolean shouldEatDuringRecovery() {
      return this.mc.player == null ? false : this.effectiveHealth() <= this.recoveryDangerHealth();
   }

   private double recoveryDangerHealth() {
      return Math.min((Double)this.health.get(), (Double)this.dangerHealth.get());
   }

   private double effectiveHealth() {
      return this.mc.player == null ? 0.0 : this.mc.player.getHealth() + this.mc.player.getAbsorptionAmount();
   }

   private void clearRecoveryWait() {
      this.recoveringAfterEat = false;
      this.waitingForHealthRecovery = false;
   }

   private void delayRetry(long now) {
      this.nextTryAt = now + ((Integer)this.retryDelayMs.get()).intValue();
      this.recoveringAfterEat = false;
   }

   private void delayAfterSuccessfulEat(long now) {
      this.nextTryAt = now + ((Integer)this.postEatDelayMs.get()).intValue();
      this.recoveringAfterEat = true;
      this.waitingForHealthRecovery = true;
   }

   @EventHandler(
      priority = 200
   )
   private void onMouseButton(MouseClickEvent event) {
      if (!Access.allowed()) { return; }
      if (this.eating && event.button() == 1 && event.action == KeyAction.Release) {
         event.cancel();
         RealClickSimulator.holdRightClick();
      }
   }

   private void reset(boolean releaseInput) {
      this.eating = false;
      anyEatingGap = false;
      this.useStarted = false;
      this.initialGapCount = 0;
      this.interruptionRestarts = 0;
      if (releaseInput) {
         RealClickSimulator.releaseHeldRightClick();
      }

      if ((Boolean)this.restoreSlot.get()
         && this.usingHotbarSlot
         && this.previousSlot >= 0
         && this.mc.player != null
         && this.mc.world != null
         && this.mc.currentScreen == null
         && InventorySlots.selected(this.mc.player.getInventory()) != this.previousSlot) {
         RealClickSimulator.hotbarSlot(this.previousSlot);
      }

      this.usingHotbarSlot = false;
      this.previousSlot = -1;
      this.activeGapSlot = -1;
      this.nextTryAt = 0L;
      this.recoveringAfterEat = false;
      this.waitingForHealthRecovery = false;
   }

   private String thresholdText() {
      return this.currentHealthText() + " <= " + String.format("%.1f", this.health.get());
   }

   private String recoveryText() {
      return this.currentHealthText() + " > danger " + String.format("%.1f", this.recoveryDangerHealth());
   }

   private String currentHealthText() {
      if (this.mc.player == null) {
         return "no player";
      } else {
         double absorption = this.mc.player.getAbsorptionAmount();
         return absorption > 0.05
            ? String.format("%.1f hp + %.1f abs", this.mc.player.getHealth(), absorption)
            : String.format("%.1f hp", this.mc.player.getHealth());
      }
   }

   private void report(String activity, String detail, ModuleStatusReporter.StatusLevel level, int priority) {
      ModuleStatusReporter.update(this, activity, detail, level, priority);
   }

   private record GapSource(int hotbarSlot, String name) {
   }
}

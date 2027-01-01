package com.mathelord.eclipse.modules;

import com.mathelord.eclipse.combat.Access;
import com.mathelord.eclipse.EclipseAddon;
import com.mathelord.eclipse.hud.ModuleStatusReporter;
import com.mathelord.eclipse.input.RealClickSimulator;
import com.mathelord.eclipse.util.InventorySlots;
import meteordevelopment.meteorclient.events.world.TickEvent.Pre;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.settings.DoubleSetting.Builder;
import meteordevelopment.meteorclient.systems.friends.Friends;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.AxeItem;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ShieldItem;
import net.minecraft.util.hit.EntityHitResult;

public class HitSwap extends Module {
   private final SettingGroup sgGeneral = this.settings.getDefaultGroup();
   private final Setting<Double> range = this.sgGeneral
      .add(
         ((Builder)((Builder)new Builder().name("range")).description("Maximum distance to a blocking shield target under the crosshair."))
            .defaultValue(4.2)
            .range(1.0, 8.0)
            .sliderRange(2.0, 6.0)
            .decimalPlaces(1)
            .build()
      );
   private final Setting<Integer> delayMs = this.sgGeneral
      .add(
         ((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)new meteordevelopment.meteorclient.settings.IntSetting.Builder()
                     .name("delay-ms"))
                  .description("Minimum delay between player-triggered axe swaps."))
               .defaultValue(250))
            .range(150, 2000)
            .sliderRange(250, 1200)
            .build()
      );
   private final Setting<Integer> restoreDelayMs = this.sgGeneral
      .add(
         ((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)new meteordevelopment.meteorclient.settings.IntSetting.Builder()
                     .name("restore-delay-ms"))
                  .description("Delay before switching back to the previous hotbar slot after an axe swap."))
               .defaultValue(180))
            .range(50, 800)
            .sliderRange(80, 400)
            .build()
      );
   private final Setting<Integer> chance = this.sgGeneral
      .add(
         ((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)new meteordevelopment.meteorclient.settings.IntSetting.Builder()
                     .name("chance"))
                  .description("Probability (0-100%) that the axe swap fires on any given hit."))
               .defaultValue(100))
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
   private long nextHitAt;
   private long restoreAt;
   private int restoreSlot = -1;
   private boolean attackWasPressed;
   private boolean restoreWhileAttackHeld;

   public HitSwap() {
      super(EclipseAddon.ECLIPSE_CATEGORY, "hitswap", "Swaps to a hotbar axe on your own attack click when a crosshair target is blocking with a shield.");
   }

   public void onActivate() {
      this.nextHitAt = 0L;
      this.restoreAt = 0L;
      this.restoreSlot = -1;
      this.attackWasPressed = false;
      this.restoreWhileAttackHeld = false;
      this.report("Ready", "real input", ModuleStatusReporter.StatusLevel.Info, 10);
   }

   public void onDeactivate() {
      ModuleStatusReporter.clear(this);
   }

   public boolean prepareAxeForTarget(PlayerEntity target) {
      return this.prepareAxeForTarget(target, false);
   }

   public boolean prepareAxeForTarget(PlayerEntity target, boolean restoreWhileAttackHeld) {
      if (!Access.allowed()) return false;
      if (this.mc.player != null && this.mc.world != null && this.mc.options != null && this.mc.currentScreen == null) {
         this.updateRestore();
         long now = System.currentTimeMillis();
         if (now >= this.nextHitAt && this.isBlockingShieldTarget(target)) {
            if ((Integer)this.chance.get() < 100 && Math.random() * 100.0 >= ((Integer)this.chance.get()).intValue()) {
               this.nextHitAt = now + ((Integer)this.delayMs.get()).intValue();
               return false;
            } else {
               int axeSlot = this.findAxeSlot();
               if (axeSlot < 0) {
                  this.report("No Axe", target.getName().getString(), ModuleStatusReporter.StatusLevel.Warning, 45);
                  this.nextHitAt = now + 250L;
                  return false;
               } else if (!this.swapToAxe(axeSlot, now)) {
                  return false;
               } else {
                  this.restoreWhileAttackHeld = restoreWhileAttackHeld;
                  this.report("Axe Ready", target.getName().getString(), ModuleStatusReporter.StatusLevel.Working, 70);
                  this.nextHitAt = now + ((Integer)this.delayMs.get()).intValue();
                  return true;
               }
            }
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   public int preferredRestoreSlot() {
      if (this.mc.player == null) {
         return -1;
      } else {
         return this.restoreSlot >= 0 ? this.restoreSlot : InventorySlots.selected(this.mc.player.getInventory());
      }
   }

   @EventHandler
   private void onTick(Pre event) {
      if (!Access.allowed()) { if (this.isActive()) { this.warning("Blocked: only your own world, as OP, or a server without other players."); this.toggle(); } return; }
      if (this.mc.player != null && this.mc.world != null && this.mc.options != null && this.mc.currentScreen == null) {
         this.updateRestore();
         boolean attackPressed = this.mc.options.attackKey.isPressed();
         if (!attackPressed) {
            this.attackWasPressed = false;
            this.report("Waiting", "your hit", ModuleStatusReporter.StatusLevel.Waiting, 20);
         } else if (this.attackWasPressed) {
            this.report("Waiting", "next click", ModuleStatusReporter.StatusLevel.Waiting, 20);
         } else {
            this.attackWasPressed = true;
            long now = System.currentTimeMillis();
            if (now < this.nextHitAt) {
               this.report("Delay", Math.max(0L, this.nextHitAt - now) + "ms", ModuleStatusReporter.StatusLevel.Waiting, 25);
            } else {
               PlayerEntity target = this.crosshairBlockingShieldTarget();
               if (target == null) {
                  this.report("Scanning", "no blocking shield", ModuleStatusReporter.StatusLevel.Info, 10);
               } else if ((Integer)this.chance.get() < 100 && Math.random() * 100.0 >= ((Integer)this.chance.get()).intValue()) {
                  this.nextHitAt = now + ((Integer)this.delayMs.get()).intValue();
               } else {
                  int axeSlot = this.findAxeSlot();
                  if (axeSlot < 0) {
                     this.report("No Axe", target.getName().getString(), ModuleStatusReporter.StatusLevel.Warning, 45);
                     this.nextHitAt = now + 250L;
                  } else if (this.swapToAxe(axeSlot, now)) {
                     this.report("Axe Ready", target.getName().getString(), ModuleStatusReporter.StatusLevel.Working, 70);
                     this.nextHitAt = now + ((Integer)this.delayMs.get()).intValue();
                  }
               }
            }
         }
      }
   }

   private void updateRestore() {
      if (this.restoreSlot >= 0 && System.currentTimeMillis() >= this.restoreAt) {
         if (!this.restoreWhileAttackHeld && this.mc.options.attackKey.isPressed()) {
            this.restoreAt = System.currentTimeMillis() + 50L;
         } else {
            int slot = this.restoreSlot;
            this.restoreSlot = -1;
            this.restoreAt = 0L;
            this.restoreWhileAttackHeld = false;
            if (InventorySlots.selected(this.mc.player.getInventory()) != slot) {
               RealClickSimulator.hotbarSlot(slot);
            }
         }
      }
   }

   private PlayerEntity crosshairBlockingShieldTarget() {
      if (this.mc.crosshairTarget instanceof EntityHitResult entityHit) {
         if (!(entityHit.getEntity() instanceof PlayerEntity player && player != this.mc.player)) {
            return null;
         } else {
            return !this.isBlockingShieldTarget(player) ? null : player;
         }
      } else {
         return null;
      }
   }

   private boolean isBlockingShieldTarget(PlayerEntity player) {
      if (player == null || player == this.mc.player) {
         return false;
      } else if (!player.isDead() && !player.isRemoved() && !player.isSpectator()) {
         if ((Boolean)this.ignoreFriends.get() && Friends.get().isFriend(player)) {
            return false;
         } else {
            return this.mc.player.squaredDistanceTo(player) > this.range.get() * this.range.get() ? false : this.isBlockingWithShield(player);
         }
      } else {
         return false;
      }
   }

   private boolean isBlockingWithShield(PlayerEntity player) {
      if (!player.isBlocking()) {
         return false;
      } else {
         ItemStack activeItem = player.getActiveItem();
         return this.isShield(activeItem);
      }
   }

   private boolean isShield(ItemStack stack) {
      return !stack.isEmpty() && stack.getItem() instanceof ShieldItem;
   }

   private int findAxeSlot() {
      for (int slot = 0; slot < 9; slot++) {
         ItemStack stack = this.mc.player.getInventory().getStack(slot);
         if (!stack.isEmpty() && stack.getItem() instanceof AxeItem) {
            return slot;
         }
      }

      return -1;
   }

   private boolean swapToAxe(int axeSlot, long now) {
      int previousSlot = InventorySlots.selected(this.mc.player.getInventory());
      if (previousSlot != axeSlot && !RealClickSimulator.hotbarSlot(axeSlot)) {
         this.report("Swap Failed", "slot " + (axeSlot + 1), ModuleStatusReporter.StatusLevel.Warning, 50);
         this.nextHitAt = now + 180L;
         return false;
      } else {
         if (previousSlot != axeSlot) {
            this.restoreSlot = previousSlot;
            this.restoreAt = now + ((Integer)this.restoreDelayMs.get()).intValue();
            this.restoreWhileAttackHeld = false;
         }

         return true;
      }
   }

   private void report(String activity, String detail, ModuleStatusReporter.StatusLevel level, int priority) {
      ModuleStatusReporter.update(this, activity, detail, level, priority);
   }
}

package com.mathelord.eclipse.modules;

import com.mathelord.eclipse.EclipseAddon;
import com.mathelord.eclipse.hud.ModuleStatusReporter;
import com.mathelord.eclipse.input.RealClickSimulator;
import com.mathelord.eclipse.util.InventorySlots;
import meteordevelopment.meteorclient.events.world.TickEvent.Pre;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.settings.IntSetting.Builder;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.BlockPos;
import net.minecraft.block.BlockState;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult.Type;

public class AutoToolPlus extends Module {
   private final SettingGroup sgGeneral = this.settings.getDefaultGroup();
   private final Setting<Integer> swapDelayMs = this.sgGeneral
      .add(
         ((Builder)((Builder)((Builder)new Builder().name("swap-delay-ms")).description("How long you need to hold attack on the same block before swapping."))
               .defaultValue(140))
            .range(0, 1000)
            .sliderRange(0, 500)
            .build()
      );
   private final Setting<Integer> swapBackDelayMs = this.sgGeneral
      .add(
         ((Builder)((Builder)((Builder)new Builder().name("swap-back-delay-ms"))
                  .description("How long to wait before returning to the previous slot after you stop holding attack."))
               .defaultValue(120))
            .range(0, 1000)
            .sliderRange(0, 500)
            .build()
      );
   private final Setting<Boolean> ignoreAlreadyOptimal = this.sgGeneral
      .add(
         ((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)new meteordevelopment.meteorclient.settings.BoolSetting.Builder()
                     .name("ignore-already-optimal"))
                  .description("Keeps waiting silent when the selected hotbar slot is already the best tool."))
               .defaultValue(true))
            .build()
      );
   private BlockPos trackedBlock;
   private long trackingStartedAt;
   private long nextSwapAttemptAt;
   private int restoreSlot = -1;
   private long restoreAt;

   public AutoToolPlus() {
      super(
         EclipseAddon.ECLIPSE_CATEGORY,
         "autotool+",
         "After holding left click on a block for a short delay, swaps to the best hotbar tool using real inputs.",
         new String[]{"auto-tool+", "autotool", "autotoolplus"}
      );
   }

   public void onActivate() {
      this.resetTracking();
      this.report("Ready", "hold left click", ModuleStatusReporter.StatusLevel.Info, 15);
   }

   public void onDeactivate() {
      this.resetTracking();
      ModuleStatusReporter.clear(this);
   }

   @EventHandler
   private void onTick(Pre event) {
      if (this.mc.player != null && this.mc.world != null && this.mc.options != null && this.mc.currentScreen == null) {
         this.updateRestore();
         if (!this.mc.options.attackKey.isPressed()) {
            this.queueRestore();
            this.resetTracking();
            if (this.restoreSlot >= 0) {
               this.report("Swap Back", Math.max(0L, this.restoreAt - System.currentTimeMillis()) + "ms", ModuleStatusReporter.StatusLevel.Waiting, 30);
            } else {
               this.report("Waiting", "left click", ModuleStatusReporter.StatusLevel.Waiting, 20);
            }
         } else if (this.mc.crosshairTarget instanceof BlockHitResult hit && hit.getType() == Type.BLOCK) {
            BlockPos pos = hit.getBlockPos().toImmutable();
            BlockState state = this.mc.world.getBlockState(pos);
            if (!state.isAir() && !(state.getHardness(this.mc.world, pos) < 0.0F)) {
               long now = System.currentTimeMillis();
               if (!pos.equals(this.trackedBlock)) {
                  this.trackedBlock = pos;
                  this.trackingStartedAt = now;
               }

               int bestSlot = this.findBestToolSlot(state);
               if (bestSlot < 0) {
                  this.report("No Tool", state.getBlock().getName().getString(), ModuleStatusReporter.StatusLevel.Warning, 40);
               } else {
                  int selectedSlot = InventorySlots.selected(this.mc.player.getInventory());
                  if (selectedSlot == bestSlot) {
                     if (!(Boolean)this.ignoreAlreadyOptimal.get()) {
                        this.report("Best Tool", state.getBlock().getName().getString(), ModuleStatusReporter.StatusLevel.Working, 35);
                     } else {
                        ModuleStatusReporter.clear(this);
                     }

                     this.nextSwapAttemptAt = 0L;
                  } else {
                     long elapsed = now - this.trackingStartedAt;
                     long remaining = ((Integer)this.swapDelayMs.get()).intValue() - elapsed;
                     if (remaining > 0L) {
                        this.report("Delay", remaining + "ms", ModuleStatusReporter.StatusLevel.Waiting, 25);
                     } else if (now < this.nextSwapAttemptAt) {
                        this.report("Retry", this.nextSwapAttemptAt - now + "ms", ModuleStatusReporter.StatusLevel.Waiting, 25);
                     } else {
                        if (RealClickSimulator.hotbarSlot(bestSlot)) {
                           if (this.restoreSlot < 0) {
                              this.restoreSlot = selectedSlot;
                           }

                           this.report("Swapped", this.slotName(bestSlot), ModuleStatusReporter.StatusLevel.Working, 60);
                           this.nextSwapAttemptAt = 0L;
                        } else {
                           this.report("Swap Failed", this.slotName(bestSlot), ModuleStatusReporter.StatusLevel.Warning, 50);
                           this.nextSwapAttemptAt = now + 150L;
                        }
                     }
                  }
               }
            } else {
               this.resetTracking();
               this.report("Invalid", "unbreakable", ModuleStatusReporter.StatusLevel.Warning, 30);
            }
         } else {
            this.resetTracking();
            this.report("Scanning", "no block", ModuleStatusReporter.StatusLevel.Info, 15);
         }
      } else {
         this.updateRestore();
         this.resetTracking();
      }
   }

   private int findBestToolSlot(BlockState state) {
      int bestSlot = -1;
      double bestScore = Double.NEGATIVE_INFINITY;

      for (int slot = 0; slot < 9; slot++) {
         ItemStack stack = this.mc.player.getInventory().getStack(slot);
         if (!stack.isEmpty()) {
            double score = this.scoreTool(stack, state, slot);
            if (score > bestScore) {
               bestScore = score;
               bestSlot = slot;
            }
         }
      }

      return bestScore > 1.0 ? bestSlot : -1;
   }

   private double scoreTool(ItemStack stack, BlockState state, int slot) {
      double speed = stack.getMiningSpeedMultiplier(state);
      boolean suitable = stack.isSuitableFor(state);
      double score = speed;
      if (suitable) {
         score = speed + 8.0;
      }

      int selectedSlot = InventorySlots.selected(this.mc.player.getInventory());
      if (slot == selectedSlot) {
         score += 0.05;
      }

      return score;
   }

   private String slotName(int slot) {
      return "slot " + (slot + 1);
   }

   private void resetTracking() {
      this.trackedBlock = null;
      this.trackingStartedAt = 0L;
      this.nextSwapAttemptAt = 0L;
   }

   private void queueRestore() {
      if (this.restoreSlot >= 0) {
         if (this.restoreAt <= 0L) {
            this.restoreAt = System.currentTimeMillis() + ((Integer)this.swapBackDelayMs.get()).intValue();
         }
      }
   }

   private void updateRestore() {
      if (this.mc.player != null && this.restoreSlot >= 0 && this.restoreAt > 0L) {
         if (System.currentTimeMillis() >= this.restoreAt) {
            int slot = this.restoreSlot;
            this.restoreSlot = -1;
            this.restoreAt = 0L;
            if (InventorySlots.selected(this.mc.player.getInventory()) != slot) {
               RealClickSimulator.hotbarSlot(slot);
            }
         }
      }
   }

   private void report(String activity, String detail, ModuleStatusReporter.StatusLevel level, int priority) {
      ModuleStatusReporter.update(this, activity, detail, level, priority);
   }
}

package com.mathelord.eclipse.modules;

import com.mathelord.eclipse.EclipseAddon;
import com.mathelord.eclipse.mixin.KeyBindingAccessor;
import com.mathelord.eclipse.util.EdgeSupportDetector;
import java.util.concurrent.ThreadLocalRandom;
import meteordevelopment.meteorclient.events.world.TickEvent.Pre;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.settings.DoubleSetting.Builder;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.BlockItem;
import net.minecraft.item.ItemStack;
import net.minecraft.block.Blocks;
import net.minecraft.block.Block;
import net.minecraft.util.math.BlockPos;
import net.minecraft.block.FallingBlock;
import net.minecraft.util.math.Direction;
import net.minecraft.block.BlockState;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil.Key;
import net.minecraft.client.util.InputUtil.Type;
import org.lwjgl.glfw.GLFW;

public class Eagle extends Module {
   private final SettingGroup sgGeneral = this.settings.getDefaultGroup();
   private final SettingGroup sgConditional = this.settings.createGroup("Conditional");
   private final Setting<Double> edgeDistanceMin = this.sgGeneral
      .add(
         ((Builder)((Builder)new Builder().name("edge-distance-min")).description("Minimum distance from the ledge before Eagle starts sneaking."))
            .defaultValue(0.4)
            .range(0.01, 1.3)
            .sliderRange(0.05, 1.0)
            .build()
      );
   private final Setting<Double> edgeDistanceMax = this.sgGeneral
      .add(
         ((Builder)((Builder)new Builder().name("edge-distance-max")).description("Maximum randomized distance from the ledge before Eagle starts sneaking."))
            .defaultValue(0.6)
            .range(0.01, 1.3)
            .sliderRange(0.05, 1.0)
            .build()
      );
   private final Setting<Double> pitchMin = this.sgConditional
      .add(
         ((Builder)((Builder)new Builder().name("pitch-min")).description("Minimum pitch allowed for Eagle activation."))
            .defaultValue(-90.0)
            .range(-90.0, 90.0)
            .sliderRange(-90.0, 90.0)
            .build()
      );
   private final Setting<Double> pitchMax = this.sgConditional
      .add(
         ((Builder)((Builder)new Builder().name("pitch-max")).description("Maximum pitch allowed for Eagle activation."))
            .defaultValue(90.0)
            .range(-90.0, 90.0)
            .sliderRange(-90.0, 90.0)
            .build()
      );
   private final Setting<Boolean> requireLeft = this.sgConditional
      .add(
         ((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)new meteordevelopment.meteorclient.settings.BoolSetting.Builder()
                     .name("left"))
                  .description("Require holding left strafe."))
               .defaultValue(false))
            .build()
      );
   private final Setting<Boolean> requireRight = this.sgConditional
      .add(
         ((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)new meteordevelopment.meteorclient.settings.BoolSetting.Builder()
                     .name("right"))
                  .description("Require holding right strafe."))
               .defaultValue(false))
            .build()
      );
   private final Setting<Boolean> requireForwards = this.sgConditional
      .add(
         ((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)new meteordevelopment.meteorclient.settings.BoolSetting.Builder()
                     .name("forwards"))
                  .description("Require holding forward."))
               .defaultValue(false))
            .build()
      );
   private final Setting<Boolean> requireBackwards = this.sgConditional
      .add(
         ((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)new meteordevelopment.meteorclient.settings.BoolSetting.Builder()
                     .name("backwards"))
                  .description("Require holding backward."))
               .defaultValue(false))
            .build()
      );
   private final Setting<Boolean> requireHoldingBlocks = this.sgConditional
      .add(
         ((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)new meteordevelopment.meteorclient.settings.BoolSetting.Builder()
                     .name("holding-blocks"))
                  .description("Require holding a valid block in either hand."))
               .defaultValue(false))
            .build()
      );
   private final Setting<Boolean> requireOnGround = this.sgConditional
      .add(
         ((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)new meteordevelopment.meteorclient.settings.BoolSetting.Builder()
                     .name("on-ground"))
                  .description("Only activate while on the ground."))
               .defaultValue(true))
            .build()
      );
   private final Setting<Boolean> controlSneak = this.sgConditional
      .add(
         ((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)new meteordevelopment.meteorclient.settings.BoolSetting.Builder()
                     .name("sneak"))
                  .description("Require the sneak key and take over sneak state while Eagle is active."))
               .defaultValue(false))
            .build()
      );
   private double currentEdgeDistance;
   private boolean wasSneaking;
   private boolean sneakCaptured;
   private boolean sneakOwned;

   public Eagle() {
      super(
         EclipseAddon.ECLIPSE_CATEGORY,
         "eagle",
         "Sneaks near edges to assist with legit bridging.",
         new String[]{"fastbridge", "bridge-assistant", "legit-scaffold"}
      );
   }

   public void onActivate() {
      this.resetState();
   }

   public void onDeactivate() {
      this.releaseSneak();
      this.resetState();
   }

   @EventHandler
   private void onTick(Pre event) {
      if (this.mc.player != null && this.mc.world != null && this.mc.options != null) {
         boolean originalSneak = this.isPhysicalSneakDown();
         boolean conditionsMet = this.conditionsMet(this.mc.player, originalSneak);
         boolean active = this.shouldActivateEagle(this.mc.player, conditionsMet);
         this.updateSneakCapture(originalSneak, active);
         boolean overrideSneak = this.shouldOverrideSneak(conditionsMet, active);
         boolean desiredSneak = overrideSneak ? active : originalSneak || active;
         this.setSneak(desiredSneak);
         this.updateSneakState(desiredSneak);
      } else {
         this.releaseSneak();
         this.updateSneakState(false);
      }
   }

   private boolean shouldActivateEagle(PlayerEntity player, boolean conditionsMet) {
      return !player.getAbilities().flying && conditionsMet
         ? EdgeSupportDetector.isCloseToEdge(this.mc.world, this.mc.options, player, this.currentEdgeDistance, player.getYaw())
         : false;
   }

   private boolean conditionsMet(PlayerEntity player, boolean originalSneak) {
      float pitch = player.getPitch();
      if (pitch < Math.min((Double)this.pitchMin.get(), (Double)this.pitchMax.get())
         || pitch > Math.max((Double)this.pitchMin.get(), (Double)this.pitchMax.get())) {
         return false;
      } else if ((Boolean)this.requireLeft.get() && !this.mc.options.leftKey.isPressed()) {
         return false;
      } else if ((Boolean)this.requireRight.get() && !this.mc.options.rightKey.isPressed()) {
         return false;
      } else if ((Boolean)this.requireForwards.get() && !this.mc.options.forwardKey.isPressed()) {
         return false;
      } else if ((Boolean)this.requireBackwards.get() && !this.mc.options.backKey.isPressed()) {
         return false;
      } else if ((Boolean)this.requireHoldingBlocks.get() && !this.isHoldingValidBlock(player)) {
         return false;
      } else {
         return this.requireOnGround.get() && !player.isOnGround() ? false : !(Boolean)this.controlSneak.get() || originalSneak;
      }
   }

   private void updateSneakCapture(boolean originalSneak, boolean active) {
      if (!(Boolean)this.controlSneak.get()) {
         this.sneakCaptured = false;
      } else {
         if (!this.sneakCaptured && active && originalSneak) {
            this.sneakCaptured = true;
         } else if (this.sneakCaptured && !originalSneak) {
            this.sneakCaptured = false;
         }
      }
   }

   private boolean shouldOverrideSneak(boolean conditionsMet, boolean active) {
      return conditionsMet && (Boolean)this.controlSneak.get() && (active || this.sneakCaptured);
   }

   private void updateSneakState(boolean sneaking) {
      if (sneaking) {
         this.wasSneaking = true;
      } else {
         if (this.wasSneaking) {
            this.rerollEdgeDistance();
            this.wasSneaking = false;
         }
      }
   }

   private void setSneak(boolean shouldPress) {
      KeyBinding sneakKey = this.mc.options.sneakKey;
      if (sneakKey != null) {
         if (shouldPress) {
            sneakKey.setPressed(true);
            this.sneakOwned = true;
         } else {
            this.releaseSneak();
         }
      }
   }

   private void releaseSneak() {
      if (this.sneakOwned && this.mc.options != null && this.mc.options.sneakKey != null) {
         this.mc.options.sneakKey.setPressed(false);
         this.sneakOwned = false;
      } else {
         this.sneakOwned = false;
      }
   }

   private void resetState() {
      this.rerollEdgeDistance();
      this.wasSneaking = false;
      this.sneakCaptured = false;
   }

   private void rerollEdgeDistance() {
      double min = Math.min((Double)this.edgeDistanceMin.get(), (Double)this.edgeDistanceMax.get());
      double max = Math.max((Double)this.edgeDistanceMin.get(), (Double)this.edgeDistanceMax.get());
      this.currentEdgeDistance = min == max ? min : ThreadLocalRandom.current().nextDouble(min, max);
   }

   private boolean isHoldingValidBlock(PlayerEntity player) {
      return this.isValidBlock(player.getMainHandStack()) || this.isValidBlock(player.getOffHandStack());
   }

   private boolean isValidBlock(ItemStack stack) {
      if (stack != null && stack.getItem() instanceof BlockItem blockItem) {
         Block block = blockItem.getBlock();
         BlockState defaultState = block.getDefaultState();
         if (!defaultState.isSideSolidFullSquare(this.mc.world, BlockPos.ORIGIN, Direction.UP)) {
            return false;
         } else {
            return block instanceof FallingBlock ? false : block != Blocks.TNT && block != Blocks.COBWEB && block != Blocks.NETHER_PORTAL;
         }
      } else {
         return false;
      }
   }

   private boolean isPhysicalSneakDown() {
      KeyBinding sneakKey = this.mc.options.sneakKey;
      if (sneakKey != null && this.mc.getWindow() != null && !sneakKey.isUnbound()) {
         Key boundKey = ((KeyBindingAccessor)sneakKey).eclipse$getBoundKey();
         if (boundKey == null) {
            return sneakKey.isPressed();
         } else {
            return boundKey.getCategory() == Type.MOUSE
               ? GLFW.glfwGetMouseButton(this.mc.getWindow().getHandle(), boundKey.getCode()) == 1
               : GLFW.glfwGetKey(this.mc.getWindow().getHandle(), boundKey.getCode()) == 1;
         }
      } else {
         return false;
      }
   }
}

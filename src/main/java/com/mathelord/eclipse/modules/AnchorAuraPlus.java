package com.mathelord.eclipse.modules;

import com.mathelord.eclipse.combat.Access;
import com.mathelord.eclipse.EclipseAddon;
import com.mathelord.eclipse.aim.AimAngles;
import com.mathelord.eclipse.aim.AimMath;
import com.mathelord.eclipse.aim.AimSmoothingProfile;
import com.mathelord.eclipse.aim.SilentAimRequest;
import com.mathelord.eclipse.aim.SilentAimSystem;
import com.mathelord.eclipse.aim.SmoothingMode;
import com.mathelord.eclipse.hud.ModuleStatusReporter;
import com.mathelord.eclipse.input.RealClickSimulator;
import com.mathelord.eclipse.util.InventorySlots;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import meteordevelopment.meteorclient.events.render.Render3DEvent;
import meteordevelopment.meteorclient.events.world.TickEvent.Pre;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.settings.BoolSetting.Builder;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.entity.Entity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.block.Blocks;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Box;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.block.BlockState;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.block.RespawnAnchorBlock;
import net.minecraft.registry.Registries;
import net.minecraft.util.hit.HitResult.Type;

public class AnchorAuraPlus extends Module {
   private static final String AIM_OWNER = "anchor-aura-plus";
   private static final double REACH = 4.7;
   private static final double AIM_THRESHOLD_DEGREES = 8.0;
   private static final int PLACE_CONFIRM_TIMEOUT = 8;
   private static final int DETONATION_CONFIRM_TIMEOUT = 12;
   private static final int CONFIRM_SPAM_TICKS = 12;
   private static final int CONFIRM_SPAM_CLICKS_PER_TICK = 1;
   private static final int DEFAULT_CHAIN_CYCLES = 4;
   private static final int MAX_CHAIN_CYCLES = 6;
   private final SettingGroup sgGeneral = this.settings.getDefaultGroup();
   private final Setting<Boolean> safeAnchor = this.sgGeneral
      .add(
         ((Builder)((Builder)((Builder)new Builder().name("safe-anchor"))
                  .description("Attempts to place glowstone cover between you and the anchor before charging."))
               .defaultValue(true))
            .build()
      );
   private final Setting<Double> aimSpeed = this.sgGeneral
      .add(
         ((meteordevelopment.meteorclient.settings.DoubleSetting.Builder)((meteordevelopment.meteorclient.settings.DoubleSetting.Builder)new meteordevelopment.meteorclient.settings.DoubleSetting.Builder()
                  .name("aim-speed"))
               .description("Silent aim interpolation speed for anchor clicks."))
            .defaultValue(1.0)
            .range(0.1, 1.0)
            .sliderRange(0.1, 1.0)
            .decimalPlaces(2)
            .build()
      );
   private final Setting<Integer> aimTimeoutTicks = this.sgGeneral
      .add(
         ((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)new meteordevelopment.meteorclient.settings.IntSetting.Builder()
                     .name("aim-timeout-ticks"))
                  .description("Ticks to wait for the real crosshair to reach each click target before aborting."))
               .defaultValue(12))
            .range(3, 40)
            .sliderRange(5, 25)
            .build()
      );
   private AnchorAuraPlus.Phase phase = AnchorAuraPlus.Phase.IDLE;
   private BlockPos anchorPos;
   private BlockPos coverPos;
   private BlockHitResult anchorPlacementHit;
   private BlockHitResult coverPlacementHit;
   private Vec3d aimTarget;
   private int aimTicks;
   private int waitTicks;
   private boolean pendingDisable;

   public AnchorAuraPlus() {
      super(EclipseAddon.ECLIPSE_CATEGORY, "autoanchor", "One-shot bound safe anchor combo using real hotbar and right-click input.");
   }

   public void onActivate() {
      if (!this.keybind.isSet()) {
         this.info("must be bound", new Object[0]);
         this.toggle();
      } else {
         this.resetState();
         if (!this.canUseClient()) {
            this.finish("Blocked", "no client", ModuleStatusReporter.StatusLevel.Warning);
         } else if (this.mc.crosshairTarget instanceof BlockHitResult hit && hit.getType() != Type.MISS) {
            BlockPos placePos = this.placementPosFromHit(hit);
            if (!this.canPlaceFullBlock(placePos)) {
               this.finish("Blocked", "anchor space", ModuleStatusReporter.StatusLevel.Warning);
            } else if (this.countHotbarItem(Items.RESPAWN_ANCHOR) < 1) {
               this.finish("No Anchor", "hotbar", ModuleStatusReporter.StatusLevel.Warning);
            } else if (this.countHotbarItem(Items.GLOWSTONE) < 1) {
               this.finish("No Glowstone", "hotbar", ModuleStatusReporter.StatusLevel.Warning);
            } else if (this.findDetonationSlot() < 0) {
               this.finish("No Detonator", "totem or sword", ModuleStatusReporter.StatusLevel.Warning);
            } else {
               this.anchorPos = placePos.toImmutable();
               this.anchorPlacementHit = hit;
               this.beginAnchorPlacement();
            }
         } else {
            this.finish("No Target", "crosshair", ModuleStatusReporter.StatusLevel.Warning);
         }
      }
   }

   public void onDeactivate() {
      SilentAimSystem.get().clearOwner("anchor-aura-plus");
      this.resetState();
   }

   @EventHandler
   private void onTick(Pre event) {
      if (!Access.allowed()) { if (this.isActive()) { this.warning("Blocked: only your own world, as OP, or a server without other players."); this.toggle(); } return; }
      if (this.pendingDisable) {
         if (this.isActive()) {
            this.toggle();
         }
      } else if (this.phase != AnchorAuraPlus.Phase.IDLE && this.phase != AnchorAuraPlus.Phase.DONE) {
         if (!this.canUseClient()) {
            this.finish("Blocked", "client state", ModuleStatusReporter.StatusLevel.Warning);
         } else {
            switch (this.phase) {
               case AIMING_ANCHOR:
                  this.tickAnchorPlacement();
                  break;
               case WAITING_ANCHOR:
                  this.tickAnchorWait();
                  break;
               case AIMING_COVER:
                  this.tickCoverPlacement();
                  break;
               case WAITING_COVER:
                  this.tickCoverWait();
                  break;
               case AIMING_CHARGE:
                  this.tickCharge();
                  break;
               case WAITING_CHARGE:
                  this.tickChargeWait();
                  break;
               case AIMING_DETONATE:
                  this.tickDetonate();
                  break;
               case WAITING_DETONATION:
                  this.tickDetonationWait();
            }
         }
      }
   }

   @EventHandler
   private void onRender3d(Render3DEvent event) {
      if (!Access.allowed()) { return; }
      if (this.mc.player != null && this.aimTarget != null && this.phase != AnchorAuraPlus.Phase.IDLE && this.phase != AnchorAuraPlus.Phase.DONE) {
         AimAngles angles = AimMath.anglesTo(this.mc.player, this.aimTarget);
         SilentAimSystem.get()
            .apply(
               event,
               SilentAimRequest.builder("anchor-aura-plus", angles)
                  .priority(115)
                  .targetPoint(this.aimTarget)
                  .smoothingProfile(new AimSmoothingProfile(SmoothingMode.Humanized, (Double)this.aimSpeed.get(), 180.0, 90.0, 0.25, 0.02))
                  .targetResponse(32.0)
                  .rotationMultiplier(2.4)
                  .shortestYawPath(true)
                  .build()
            );
      } else {
         SilentAimSystem.get().clearOwner("anchor-aura-plus");
      }
   }

   private void tickAnchorPlacement() {
      if (this.anchorPos != null && this.canPlaceFullBlock(this.anchorPos)) {
         this.anchorPlacementHit = this.findPlacementHit(this.anchorPos, this.anchorPlacementHit);
         if (this.anchorPlacementHit == null) {
            this.finish("Blocked", "no support", ModuleStatusReporter.StatusLevel.Warning);
         } else {
            this.aimTarget = this.anchorPlacementHit.getPos();
            this.report("Aiming", "anchor", ModuleStatusReporter.StatusLevel.Working, 70);
            if (!this.ensureSlot(Items.RESPAWN_ANCHOR)) {
               this.finish("No Anchor", "hotbar key", ModuleStatusReporter.StatusLevel.Warning);
            } else if (!this.readyForPlacementClick(this.anchorPlacementHit)) {
               this.waitForAim("anchor");
            } else if (!this.placeBlock(this.anchorPlacementHit)) {
               this.finish("Click Failed", "anchor", ModuleStatusReporter.StatusLevel.Warning);
            } else {
               this.phase = AnchorAuraPlus.Phase.WAITING_ANCHOR;
               this.waitTicks = 0;
               this.aimTicks = 0;
               this.report("Placing", "anchor", ModuleStatusReporter.StatusLevel.Working, 75);
            }
         }
      } else {
         this.finish("Blocked", "anchor space", ModuleStatusReporter.StatusLevel.Warning);
      }
   }

   private void tickAnchorWait() {
      if (this.isAnchor(this.anchorPos)) {
         this.beginCoverOrCharge();
      } else {
         this.spamPlacementConfirm(this.anchorPlacementHit);
         if (++this.waitTicks > 8) {
            this.finish("Place Failed", "anchor", ModuleStatusReporter.StatusLevel.Warning);
         }
      }
   }

   private void tickCoverPlacement() {
      if (this.coverPlacementHit != null && this.coverPos != null && this.canPlaceFullBlock(this.coverPos)) {
         this.aimTarget = this.coverPlacementHit.getPos();
         this.report("Cover", "aiming", ModuleStatusReporter.StatusLevel.Working, 65);
         if (!this.ensureSlot(Items.GLOWSTONE)) {
            this.beginCharge();
         } else if (!this.readyForPlacementClick(this.coverPlacementHit)) {
            this.waitForAim("cover");
         } else if (!this.placeBlock(this.coverPlacementHit)) {
            this.beginCharge();
         } else {
            this.phase = AnchorAuraPlus.Phase.WAITING_COVER;
            this.waitTicks = 0;
            this.aimTicks = 0;
            this.report("Cover", "placing", ModuleStatusReporter.StatusLevel.Working, 70);
         }
      } else {
         this.beginCharge();
      }
   }

   private void tickCoverWait() {
      if (this.isGlowstone(this.coverPos)) {
         this.beginCharge();
      } else {
         this.spamPlacementConfirm(this.coverPlacementHit);
         if (++this.waitTicks > 8) {
            this.beginCharge();
         }
      }
   }

   private void tickCharge() {
      if (!this.isAnchor(this.anchorPos)) {
         this.finish("Missing", "anchor", ModuleStatusReporter.StatusLevel.Warning);
      } else if (this.countHotbarItem(Items.GLOWSTONE) < 1) {
         this.finish("No Glowstone", "charge", ModuleStatusReporter.StatusLevel.Warning);
      } else {
         this.aimTarget = this.anchorUsePoint(this.anchorPos);
         this.report("Charging", "aiming", ModuleStatusReporter.StatusLevel.Working, 75);
         if (!this.ensureSlot(Items.GLOWSTONE)) {
            this.finish("No Glowstone", "hotbar key", ModuleStatusReporter.StatusLevel.Warning);
         } else if (!this.readyForBlockUse(this.anchorPos)) {
            this.waitForAim("charge");
         } else if (!RealClickSimulator.rightClick()) {
            this.finish("Click Failed", "charge", ModuleStatusReporter.StatusLevel.Warning);
         } else {
            this.phase = AnchorAuraPlus.Phase.WAITING_CHARGE;
            this.waitTicks = 0;
            this.aimTicks = 0;
            this.report("Charging", "clicked", ModuleStatusReporter.StatusLevel.Working, 80);
         }
      }
   }

   private void tickChargeWait() {
      if (this.anchorCharges(this.anchorPos) > 0) {
         this.beginDetonation();
      } else {
         this.spamBlockUseConfirm(this.anchorPos, Items.GLOWSTONE);
         if (++this.waitTicks > 8) {
            this.finish("Charge Failed", "anchor", ModuleStatusReporter.StatusLevel.Warning);
         }
      }
   }

   private void tickDetonate() {
      if (this.anchorCharges(this.anchorPos) <= 0) {
         this.finish("Missing", "charged anchor", ModuleStatusReporter.StatusLevel.Warning);
      } else {
         int detonatorSlot = this.findDetonationSlot();
         if (detonatorSlot < 0) {
            this.finish("No Detonator", "totem or sword", ModuleStatusReporter.StatusLevel.Warning);
         } else {
            this.aimTarget = this.anchorUsePoint(this.anchorPos);
            this.report("Detonating", "aiming", ModuleStatusReporter.StatusLevel.Working, 90);
            if (!this.selectHotbarSlot(detonatorSlot)) {
               this.finish("Swap Failed", "detonator", ModuleStatusReporter.StatusLevel.Warning);
            } else if (!this.readyForBlockUse(this.anchorPos)) {
               this.waitForAim("detonate");
            } else if (!RealClickSimulator.rightClick()) {
               this.finish("Click Failed", "detonate", ModuleStatusReporter.StatusLevel.Warning);
            } else {
               this.phase = AnchorAuraPlus.Phase.WAITING_DETONATION;
               this.waitTicks = 0;
               this.aimTicks = 0;
               this.report("Detonating", "clicked", ModuleStatusReporter.StatusLevel.Working, 95);
            }
         }
      }
   }

   private void tickDetonationWait() {
      if (!this.isAnchor(this.anchorPos)) {
         this.finish("Done", "detonated", ModuleStatusReporter.StatusLevel.Info);
      } else {
         this.spamDetonationConfirm(this.anchorPos);
         if (++this.waitTicks > 12) {
            this.finish("Detonate Failed", "anchor remained", ModuleStatusReporter.StatusLevel.Warning);
         }
      }
   }

   private void beginAnchorPlacement() {
      this.phase = AnchorAuraPlus.Phase.AIMING_ANCHOR;
      this.aimTicks = 0;
      this.waitTicks = 0;
      this.coverPos = null;
      this.coverPlacementHit = null;
      this.aimTarget = this.anchorPlacementHit == null ? this.center(this.anchorPos) : this.anchorPlacementHit.getPos();
      this.report("Aiming", "anchor", ModuleStatusReporter.StatusLevel.Working, 70);
   }

   private void beginCoverOrCharge() {
      AnchorAuraPlus.CoverPlacement cover = this.findCoverPlacement();
      if (cover != null) {
         this.coverPos = cover.pos();
         this.coverPlacementHit = cover.hit();
         this.phase = AnchorAuraPlus.Phase.AIMING_COVER;
         this.aimTarget = this.coverPlacementHit.getPos();
         this.aimTicks = 0;
         this.waitTicks = 0;
         this.report("Cover", "ready", ModuleStatusReporter.StatusLevel.Working, 65);
      } else {
         this.beginCharge();
      }
   }

   private void beginCharge() {
      this.phase = AnchorAuraPlus.Phase.AIMING_CHARGE;
      this.aimTarget = this.anchorUsePoint(this.anchorPos);
      this.aimTicks = 0;
      this.waitTicks = 0;
      this.report("Charging", "anchor", ModuleStatusReporter.StatusLevel.Working, 75);
   }

   private void beginDetonation() {
      this.phase = AnchorAuraPlus.Phase.AIMING_DETONATE;
      this.aimTarget = this.anchorUsePoint(this.anchorPos);
      this.aimTicks = 0;
      this.waitTicks = 0;
      this.report("Detonating", "totem/sword", ModuleStatusReporter.StatusLevel.Working, 90);
   }

   private AnchorAuraPlus.CoverPlacement findCoverPlacement() {
      if ((Boolean)this.safeAnchor.get() && this.anchorPos != null && this.countHotbarItem(Items.GLOWSTONE) >= 2) {
         for (Direction direction : this.horizontalDirectionsTowardPlayer()) {
            BlockPos candidate = this.anchorPos.offset(direction);
            if (this.canPlaceFullBlock(candidate)) {
               BlockPos support = candidate.down();
               BlockState supportState = this.mc.world.getBlockState(support);
               if (!supportState.isAir() && supportState.isSideSolidFullSquare(this.mc.world, support, Direction.UP)) {
                  BlockHitResult hit = new BlockHitResult(this.topFace(support), Direction.UP, support, false);
                  if (this.withinReach(hit.getPos())) {
                     return new AnchorAuraPlus.CoverPlacement(candidate.toImmutable(), hit);
                  }
               }
            }
         }

         return null;
      } else {
         return null;
      }
   }

   private List<Direction> horizontalDirectionsTowardPlayer() {
      List<Direction> directions = new ArrayList<>(List.of(Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST));
      if (this.mc.player != null && this.anchorPos != null) {
         Vec3d anchorCenter = this.center(this.anchorPos);
         Vec3d toPlayer = this.mc.player.getLerpedPos(1.0F).subtract(anchorCenter);
         directions.sort(
            Comparator.comparingDouble(direction -> -(direction.getOffsetX() * toPlayer.x + direction.getOffsetZ() * toPlayer.z))
         );
         return directions;
      } else {
         return directions;
      }
   }

   private boolean isFireAt(BlockPos pos) {
      return pos != null && this.mc.world != null ? this.isFire(this.mc.world.getBlockState(pos)) : false;
   }

   private boolean isReplaceablePlacementBlock(BlockPos pos) {
      if (pos != null && this.mc.world != null) {
         BlockState state = this.mc.world.getBlockState(pos);
         return state.isAir() || state.isReplaceable() || this.isFire(state);
      } else {
         return false;
      }
   }

   private boolean isFire(BlockState state) {
      return state != null && (state.isOf(Blocks.FIRE) || state.isOf(Blocks.SOUL_FIRE));
   }

   private BlockPos placementPosFromHit(BlockHitResult hit) {
      if (hit == null) {
         return null;
      } else {
         BlockPos hitPos = hit.getBlockPos();
         return this.isReplaceablePlacementBlock(hitPos) ? hitPos : hitPos.offset(hit.getSide());
      }
   }

   private BlockHitResult findPlacementHit(BlockPos targetPos, BlockHitResult preferred) {
      if (this.isFireAt(targetPos)) {
         Vec3d fireCenter = this.center(targetPos);
         if (this.withinReach(fireCenter)) {
            return new BlockHitResult(fireCenter, Direction.UP, targetPos, false);
         }
      }

      if (preferred != null
         && preferred.getBlockPos().offset(preferred.getSide()).equals(targetPos)
         && this.isUsableSupport(preferred.getBlockPos())) {
         return preferred;
      } else {
         Direction[] faces = new Direction[]{
            Direction.UP, Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST, Direction.DOWN
         };

         for (Direction side : faces) {
            BlockPos support = targetPos.offset(side.getOpposite());
            if (this.isUsableSupport(support)) {
               BlockHitResult hit = new BlockHitResult(this.faceCenter(support, side), side, support, false);
               if (this.withinReach(hit.getPos())) {
                  return hit;
               }
            }
         }

         return null;
      }
   }

   private boolean readyForPlacementClick(BlockHitResult expected) {
      if (expected == null || !this.isAimed(expected.getPos())) {
         return false;
      } else if (this.isFireAt(expected.getBlockPos())) {
         return true;
      } else {
         return !(this.mc.crosshairTarget instanceof BlockHitResult actual)
            ? false
            : actual.getBlockPos().equals(expected.getBlockPos()) && actual.getSide() == expected.getSide();
      }
   }

   private boolean placeBlock(BlockHitResult hit) {
      return hit == null ? false : this.rightClickBlock(hit, false);
   }

   private void spamPlacementConfirm(BlockHitResult hit) {
      if (this.waitTicks < 12 && hit != null && this.readyForPlacementClick(hit)) {
         for (int i = 0; i < 1; i++) {
            this.rightClickBlock(hit, true);
         }
      }
   }

   private void spamBlockUseConfirm(BlockPos pos, Item item) {
      if (this.waitTicks < 12 && pos != null && this.anchorCharges(pos) <= 0 && this.ensureSlot(item)) {
         if (this.readyForBlockUse(pos)) {
            for (int i = 0; i < 1; i++) {
               RealClickSimulator.rightClickImmediate();
            }
         }
      }
   }

   private void spamDetonationConfirm(BlockPos pos) {
      if (this.waitTicks < 12 && pos != null && this.anchorCharges(pos) > 0) {
         if (this.readyForBlockUse(pos)) {
            int detonatorSlot = this.findDetonationSlot();
            if (detonatorSlot >= 0 && this.selectHotbarSlot(detonatorSlot)) {
               for (int i = 0; i < 1; i++) {
                  RealClickSimulator.rightClickImmediate();
               }
            }
         }
      }
   }

   private boolean rightClickAnchor(BlockPos pos, boolean immediate) {
      return pos == null ? false : this.rightClickBlock(new BlockHitResult(this.anchorUsePoint(pos), Direction.UP, pos, false), immediate);
   }

   private boolean rightClickBlock(BlockHitResult hit, boolean immediate) {
      if (hit == null) {
         return false;
      } else {
         HitResult previousCrosshairTarget = this.mc.crosshairTarget;
         Entity previousTargetedEntity = this.mc.targetedEntity;
         this.mc.crosshairTarget = hit;
         this.mc.targetedEntity = null;

         boolean var5;
         try {
            var5 = immediate ? RealClickSimulator.rightClickImmediate() : RealClickSimulator.rightClick();
         } finally {
            this.mc.crosshairTarget = previousCrosshairTarget;
            this.mc.targetedEntity = previousTargetedEntity;
         }

         return var5;
      }
   }

   private boolean readyForBlockUse(BlockPos pos) {
      if (pos != null && this.isAimed(this.anchorUsePoint(pos))) {
         return this.mc.crosshairTarget instanceof BlockHitResult actual ? actual.getBlockPos().equals(pos) : false;
      } else {
         return false;
      }
   }

   private void waitForAim(String detail) {
      if (++this.aimTicks > (Integer)this.aimTimeoutTicks.get()) {
         this.finish("Aim Timeout", detail, ModuleStatusReporter.StatusLevel.Warning);
      }
   }

   private boolean ensureSlot(Item item) {
      int slot = this.findHotbarSlot(item);
      return slot < 0 ? false : this.selectHotbarSlot(slot);
   }

   private boolean selectHotbarSlot(int slot) {
      if (this.mc.player != null && slot >= 0 && slot <= 8) {
         return InventorySlots.selected(this.mc.player.getInventory()) == slot
            ? true
            : RealClickSimulator.hotbarSlot(slot) && InventorySlots.selected(this.mc.player.getInventory()) == slot;
      } else {
         return false;
      }
   }

   private int findHotbarSlot(Item item) {
      if (this.mc.player != null && item != null) {
         for (int slot = 0; slot < 9; slot++) {
            if (this.mc.player.getInventory().getStack(slot).isOf(item)) {
               return slot;
            }
         }

         return -1;
      } else {
         return -1;
      }
   }

   private boolean hasHotbarItem(Item item) {
      return this.findHotbarSlot(item) >= 0;
   }

   private int countHotbarItem(Item item) {
      if (this.mc.player != null && item != null) {
         int count = 0;

         for (int slot = 0; slot < 9; slot++) {
            ItemStack stack = this.mc.player.getInventory().getStack(slot);
            if (stack.isOf(item)) {
               count += stack.getCount();
            }
         }

         return count;
      } else {
         return 0;
      }
   }

   private int findDetonationSlot() {
      int totem = this.findHotbarSlot(Items.TOTEM_OF_UNDYING);
      if (totem >= 0) {
         return totem;
      } else if (this.mc.player == null) {
         return -1;
      } else {
         for (int slot = 0; slot < 9; slot++) {
            ItemStack stack = this.mc.player.getInventory().getStack(slot);
            if (!stack.isEmpty() && Registries.ITEM.getId(stack.getItem()).getPath().endsWith("_sword")) {
               return slot;
            }
         }

         return -1;
      }
   }

   private boolean canUseClient() {
      return this.mc.player != null && this.mc.world != null && this.mc.options != null && this.mc.interactionManager != null && this.mc.currentScreen == null;
   }

   private boolean canPlaceFullBlock(BlockPos pos) {
      if (pos != null && this.mc.world != null) {
         BlockState state = this.mc.world.getBlockState(pos);
         boolean isFire = this.isFire(state);
         return !state.isAir() && !state.isReplaceable() && !isFire
            ? false
            : this.mc.world.getOtherEntities(null, new Box(pos), entity -> entity != null && !entity.isRemoved()).isEmpty();
      } else {
         return false;
      }
   }

   private boolean isUsableSupport(BlockPos pos) {
      if (pos != null && this.mc.world != null) {
         BlockState state = this.mc.world.getBlockState(pos);
         return !state.isAir() && !state.isReplaceable();
      } else {
         return false;
      }
   }

   private boolean isAnchor(BlockPos pos) {
      return pos != null && this.mc.world != null && this.mc.world.getBlockState(pos).isOf(Blocks.RESPAWN_ANCHOR);
   }

   private boolean isGlowstone(BlockPos pos) {
      return pos != null && this.mc.world != null && this.mc.world.getBlockState(pos).isOf(Blocks.GLOWSTONE);
   }

   private int anchorCharges(BlockPos pos) {
      if (!this.isAnchor(pos)) {
         return 0;
      } else {
         BlockState state = this.mc.world.getBlockState(pos);
         return (Integer)state.get(RespawnAnchorBlock.CHARGES);
      }
   }

   private boolean isAimed(Vec3d target) {
      if (this.mc.player != null && target != null) {
         AimAngles targetAngles = AimMath.anglesTo(this.mc.player, target);
         AimAngles currentAngles = AimMath.currentAngles(this.mc.player);
         return Math.abs(MathHelper.wrapDegrees(currentAngles.yaw() - targetAngles.yaw())) <= 8.0
            && Math.abs(currentAngles.pitch() - targetAngles.pitch()) <= 8.0;
      } else {
         return false;
      }
   }

   private boolean withinReach(Vec3d target) {
      return this.mc.player != null && target != null && this.mc.player.getEyePos().distanceTo(target) <= 4.7;
   }

   private Vec3d anchorUsePoint(BlockPos pos) {
      return pos == null ? null : new Vec3d(pos.getX() + 0.5, pos.getY() + 0.92, pos.getZ() + 0.5);
   }

   private Vec3d center(BlockPos pos) {
      return new Vec3d(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);
   }

   private Vec3d topFace(BlockPos pos) {
      return new Vec3d(pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5);
   }

   private Vec3d faceCenter(BlockPos pos, Direction face) {
      return new Vec3d(
         pos.getX() + 0.5 + face.getOffsetX() * 0.5,
         pos.getY() + 0.5 + face.getOffsetY() * 0.5,
         pos.getZ() + 0.5 + face.getOffsetZ() * 0.5
      );
   }

   private void finish(String activity, String detail, ModuleStatusReporter.StatusLevel level) {
      this.phase = AnchorAuraPlus.Phase.DONE;
      this.aimTarget = null;
      this.pendingDisable = true;
      SilentAimSystem.get().clearOwner("anchor-aura-plus");
      this.report(activity, detail, level, level == ModuleStatusReporter.StatusLevel.Warning ? 85 : 35);
   }

   private void report(String activity, String detail, ModuleStatusReporter.StatusLevel level, int priority) {
      ModuleStatusReporter.update(this, activity, detail, level, priority);
   }

   private void resetState() {
      this.phase = AnchorAuraPlus.Phase.IDLE;
      this.anchorPos = null;
      this.coverPos = null;
      this.anchorPlacementHit = null;
      this.coverPlacementHit = null;
      this.aimTarget = null;
      this.aimTicks = 0;
      this.waitTicks = 0;
      this.pendingDisable = false;
   }

   private record CoverPlacement(BlockPos pos, BlockHitResult hit) {
   }

   private static enum Phase {
      IDLE,
      AIMING_ANCHOR,
      WAITING_ANCHOR,
      AIMING_COVER,
      WAITING_COVER,
      AIMING_CHARGE,
      WAITING_CHARGE,
      AIMING_DETONATE,
      WAITING_DETONATION,
      DONE;
   }
}

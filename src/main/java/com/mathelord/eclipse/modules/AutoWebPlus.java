package com.mathelord.eclipse.modules;

import com.mathelord.eclipse.combat.Access;
import com.mathelord.eclipse.EclipseAddon;
import com.mathelord.eclipse.aim.AimAngles;
import com.mathelord.eclipse.aim.AimMath;
import com.mathelord.eclipse.aim.AimSmoothingProfile;
import com.mathelord.eclipse.aim.SilentAimRequest;
import com.mathelord.eclipse.aim.SilentAimSystem;
import com.mathelord.eclipse.aim.SmoothingMode;
import com.mathelord.eclipse.input.RealClickSimulator;
import com.mathelord.eclipse.util.InventorySlots;
import meteordevelopment.meteorclient.events.render.Render3DEvent;
import meteordevelopment.meteorclient.events.world.TickEvent.Pre;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.settings.DoubleSetting.Builder;
import meteordevelopment.meteorclient.systems.friends.Friends;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Items;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.block.BlockState;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.Direction.Type;

public class AutoWebPlus extends Module {
   private static final String AIM_OWNER = "auto-web-plus";
   private static final int AIM_PRIORITY = 108;
   private static final int AIM_TIMEOUT = 10;
   private static final double REACH = 4.5;
   private static final float AIM_THRESHOLD = 20.0F;
   private final SettingGroup sgGeneral = this.settings.getDefaultGroup();
   private final Setting<Double> range = this.sgGeneral
      .add(
         ((Builder)((Builder)new Builder().name("range")).description("Maximum distance to scan for a target to web."))
            .defaultValue(6.0)
            .range(2.0, 12.0)
            .sliderRange(3.0, 8.0)
            .build()
      );
   private final Setting<Integer> predictTicks = this.sgGeneral
      .add(
         ((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)new meteordevelopment.meteorclient.settings.IntSetting.Builder()
                     .name("predict-ticks"))
                  .description("Ticks of enemy movement to predict when choosing the web block."))
               .defaultValue(3))
            .range(0, 10)
            .sliderRange(0, 8)
            .build()
      );
   private final Setting<Boolean> swapBack = this.sgGeneral
      .add(
         ((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)new meteordevelopment.meteorclient.settings.BoolSetting.Builder()
                     .name("swap-back"))
                  .description("Switch back to the previous hotbar slot after placing a web."))
               .defaultValue(true))
            .build()
      );
   private final Setting<Boolean> ignoreFriends = this.sgGeneral
      .add(
         ((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)new meteordevelopment.meteorclient.settings.BoolSetting.Builder()
                     .name("ignore-friends"))
                  .description("Skip players on the Meteor friends list."))
               .defaultValue(true))
            .build()
      );
   private AutoWebPlus.Phase phase = AutoWebPlus.Phase.IDLE;
   private Vec3d aimTarget;
   private BlockHitResult placementHit;
   private int webSlot = -1;
   private int savedSlot = -1;
   private int aimWaitTicks;

   public AutoWebPlus() {
      super(EclipseAddon.ECLIPSE_CATEGORY, "auto-web+", "Predicts enemy movement and silently places a cobweb in their path.");
   }

   public void onActivate() {
      this.reset();
   }

   public void onDeactivate() {
      this.reset();
      SilentAimSystem.get().clearOwner("auto-web-plus");
   }

   @EventHandler
   private void onTick(Pre event) {
      if (!Access.allowed()) { if (this.isActive()) { this.warning("Blocked: only your own world, as OP, or a server without other players."); this.toggle(); } return; }
      if (this.mc.player != null && this.mc.world != null && this.mc.currentScreen == null) {
         switch (this.phase) {
            case IDLE:
               this.tickIdle();
               break;
            case SWITCH:
               this.tickSwitch();
               break;
            case AIM:
               this.tickAim();
               break;
            case PLACE:
               this.tickPlace();
               break;
            case RESTORE:
               this.tickRestore();
         }
      } else {
         this.reset();
      }
   }

   @EventHandler
   private void onRender3d(Render3DEvent event) {
      if (!Access.allowed()) { return; }
      if (this.mc.player != null && this.phase != AutoWebPlus.Phase.IDLE && this.aimTarget != null) {
         AimAngles angles = AimMath.anglesTo(this.mc.player, this.aimTarget);
         SilentAimSystem.get()
            .apply(
               event,
               SilentAimRequest.builder("auto-web-plus", angles)
                  .priority(108)
                  .targetPoint(this.aimTarget)
                  .smoothingProfile(new AimSmoothingProfile(SmoothingMode.Humanized, 1.0, 180.0, 90.0, 0.3, 0.03))
                  .targetResponse(32.0)
                  .rotationMultiplier(2.2)
                  .shortestYawPath(true)
                  .build()
            );
      } else {
         SilentAimSystem.get().clearOwner("auto-web-plus");
      }
   }

   private void tickIdle() {
      PlayerEntity target = this.findTarget();
      if (target == null) {
         this.finish();
      } else {
         BlockHitResult hit = this.findPlacementHit(target);
         if (hit == null) {
            this.finish();
         } else {
            int slot = this.findHotbarCobweb();
            if (slot < 0) {
               this.finish();
            } else {
               this.webSlot = slot;
               this.savedSlot = InventorySlots.selected(this.mc.player.getInventory());
               this.placementHit = hit;
               this.aimTarget = this.faceCenterVec(hit.getBlockPos(), hit.getSide());
               this.aimWaitTicks = 0;
               this.phase = AutoWebPlus.Phase.SWITCH;
            }
         }
      }
   }

   private void tickSwitch() {
      if (!this.selectSlot(this.webSlot)) {
         this.finish();
      } else {
         this.aimWaitTicks = 0;
         this.phase = AutoWebPlus.Phase.AIM;
      }
   }

   private void tickAim() {
      if (InventorySlots.selected(this.mc.player.getInventory()) != this.webSlot) {
         this.finish();
      } else {
         this.aimWaitTicks++;
         if (this.isAimed(this.aimTarget) || this.aimWaitTicks >= 10) {
            this.phase = AutoWebPlus.Phase.PLACE;
            this.aimWaitTicks = 0;
         }
      }
   }

   private void tickPlace() {
      if (InventorySlots.selected(this.mc.player.getInventory()) != this.webSlot) {
         this.finish();
      } else {
         this.placeBlock(this.placementHit);
         if ((Boolean)this.swapBack.get()) {
            this.phase = AutoWebPlus.Phase.RESTORE;
         } else {
            this.finish();
         }
      }
   }

   private void tickRestore() {
      if (this.savedSlot >= 0) {
         this.selectSlot(this.savedSlot);
      }

      this.finish();
   }

   private PlayerEntity findTarget() {
      if (this.mc.world != null && this.mc.player != null) {
         double rangeSq = (Double)this.range.get() * (Double)this.range.get();
         PlayerEntity closest = null;
         double closestSq = rangeSq;

         for (PlayerEntity p : this.mc.world.getPlayers()) {
            if (p != this.mc.player
               && !p.isRemoved()
               && p.isAlive()
               && !p.isSpectator()
               && (!(Boolean)this.ignoreFriends.get() || !Friends.get().isFriend(p))) {
               double d = this.mc.player.squaredDistanceTo(p);
               if (!(d >= closestSq)) {
                  closest = p;
                  closestSq = d;
               }
            }
         }

         return closest;
      } else {
         return null;
      }
   }

   private BlockHitResult findPlacementHit(PlayerEntity target) {
      Vec3d vel = target.getVelocity();
      int ticks = Math.max(0, (Integer)this.predictTicks.get());
      Vec3d predictedPos = target.getLerpedPos(1.0F).add(vel.x * ticks, 0.0, vel.z * ticks);
      BlockPos webPos = BlockPos.ofFloored(predictedPos);
      if (!this.isReplaceable(webPos)) {
         return null;
      } else {
         BlockPos support = webPos.down();
         BlockHitResult hit = this.tryPlacement(support, Direction.UP, webPos);
         if (hit != null) {
            return hit;
         } else {
            for (Direction dir : Type.HORIZONTAL) {
               BlockPos neighbor = webPos.offset(dir.getOpposite());
               hit = this.tryPlacement(neighbor, dir, webPos);
               if (hit != null) {
                  return hit;
               }
            }

            return null;
         }
      }
   }

   private BlockHitResult tryPlacement(BlockPos support, Direction face, BlockPos webPos) {
      if (!this.isSolidFace(support, face)) {
         return null;
      } else {
         Vec3d faceVec = this.faceCenterVec(support, face);
         return this.mc.player.getEyePos().distanceTo(faceVec) > 4.5 ? null : new BlockHitResult(faceVec, face, support, false);
      }
   }

   private boolean isReplaceable(BlockPos pos) {
      if (this.mc.world == null) {
         return false;
      } else {
         BlockState state = this.mc.world.getBlockState(pos);
         return state.isAir() || state.isReplaceable();
      }
   }

   private boolean isSolidFace(BlockPos pos, Direction face) {
      if (this.mc.world == null) {
         return false;
      } else {
         BlockState state = this.mc.world.getBlockState(pos);
         return !state.isAir() && !state.isReplaceable() ? state.isSideSolidFullSquare(this.mc.world, pos, face) : false;
      }
   }

   private boolean placeBlock(BlockHitResult hit) {
      if (hit == null) {
         return false;
      } else {
         HitResult prev = this.mc.crosshairTarget;
         this.mc.crosshairTarget = hit;

         boolean var3;
         try {
            var3 = RealClickSimulator.rightClick();
         } finally {
            this.mc.crosshairTarget = prev;
         }

         return var3;
      }
   }

   private boolean selectSlot(int slot) {
      if (this.mc.player != null && slot >= 0 && slot <= 8) {
         if (InventorySlots.selected(this.mc.player.getInventory()) == slot) {
            return true;
         } else if (this.mc.currentScreen == null && RealClickSimulator.hotbarSlot(slot) && InventorySlots.selected(this.mc.player.getInventory()) == slot) {
            return true;
         } else {
            InventorySlots.select(this.mc.player.getInventory(), slot);
            return InventorySlots.selected(this.mc.player.getInventory()) == slot;
         }
      } else {
         return false;
      }
   }

   private int findHotbarCobweb() {
      if (this.mc.player == null) {
         return -1;
      } else {
         for (int i = 0; i < 9; i++) {
            if (this.mc.player.getInventory().getStack(i).isOf(Items.COBWEB)) {
               return i;
            }
         }

         return -1;
      }
   }

   private boolean isAimed(Vec3d target) {
      if (this.mc.player != null && target != null) {
         AimAngles t = AimMath.anglesTo(this.mc.player, target);
         AimAngles c = AimMath.currentAngles(this.mc.player);
         return Math.abs(MathHelper.wrapDegrees(c.yaw() - t.yaw())) <= 20.0F && Math.abs(c.pitch() - t.pitch()) <= 20.0F;
      } else {
         return false;
      }
   }

   private Vec3d faceCenterVec(BlockPos pos, Direction face) {
      return new Vec3d(
         pos.getX() + 0.5 + face.getOffsetX() * 0.5,
         pos.getY() + 0.5 + face.getOffsetY() * 0.5,
         pos.getZ() + 0.5 + face.getOffsetZ() * 0.5
      );
   }

   private void finish() {
      this.reset();
      this.toggle();
   }

   private void reset() {
      this.phase = AutoWebPlus.Phase.IDLE;
      this.aimTarget = null;
      this.placementHit = null;
      this.webSlot = -1;
      this.savedSlot = -1;
      this.aimWaitTicks = 0;
      SilentAimSystem.get().clearOwner("auto-web-plus");
   }

   private static enum Phase {
      IDLE,
      SWITCH,
      AIM,
      PLACE,
      RESTORE;
   }
}

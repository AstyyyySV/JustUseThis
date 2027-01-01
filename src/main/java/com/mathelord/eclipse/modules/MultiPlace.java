package com.mathelord.eclipse.modules;

import com.mathelord.eclipse.combat.Access;
import com.mathelord.eclipse.EclipseAddon;
import com.mathelord.eclipse.aim.AimAngles;
import com.mathelord.eclipse.aim.AimMath;
import com.mathelord.eclipse.aim.AimSmoothingProfile;
import com.mathelord.eclipse.aim.DecoupledAimState;
import com.mathelord.eclipse.aim.SilentAimRequest;
import com.mathelord.eclipse.aim.SilentAimSystem;
import com.mathelord.eclipse.input.RealClickSimulator;
import java.util.ArrayList;
import java.util.List;
import meteordevelopment.meteorclient.events.render.Render3DEvent;
import meteordevelopment.meteorclient.events.world.TickEvent.Pre;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.settings.IntSetting.Builder;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.item.BlockItem;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.block.BlockState;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult.Type;
import org.lwjgl.glfw.GLFW;

public class MultiPlace extends Module {
   private static final String AIM_OWNER = "multi-place";
   private static final int AIM_PRIORITY = 125;
   private static final double REACH = 4.5;
   private final SettingGroup sgGeneral = this.settings.getDefaultGroup();
   private final Setting<Integer> count = this.sgGeneral
      .add(
         ((Builder)((Builder)((Builder)new Builder().name("count")).description("Number of blocks to place in a line.")).defaultValue(5))
            .range(2, 10)
            .sliderRange(2, 8)
            .build()
      );
   private boolean wasRmbDown = false;
   private AimAngles maintainAngles = null;
   private float savedVisualYaw = 0.0F;
   private float savedVisualPitch = 0.0F;
   private int maintainTicks = 0;
   private boolean needsDecoupledSeed = false;

   public MultiPlace() {
      super(
         EclipseAddon.ECLIPSE_CATEGORY,
         "multi-place",
         "Right-click to instantly place multiple blocks in a line using silent aim. Camera stays still via decoupled aim."
      );
   }

   public void onActivate() {
      this.reset();
   }

   public void onDeactivate() {
      this.reset();
   }

   @EventHandler
   private void onTick(Pre event) {
      if (!Access.allowed()) { if (this.isActive()) { this.warning("Blocked: only your own world, as OP, or a server without other players."); this.toggle(); } return; }
      if (this.mc.player == null || this.mc.world == null || this.mc.currentScreen != null) {
         this.reset();
      } else if (this.maintainTicks > 0) {
         this.maintainTicks--;
         if (this.maintainTicks == 0) {
            this.reset();
         }
      } else if (this.mc.getWindow() != null) {
         boolean rmbNow = GLFW.glfwGetMouseButton(this.mc.getWindow().getHandle(), 1) == 1;
         boolean justPressed = rmbNow && !this.wasRmbDown;
         this.wasRmbDown = rmbNow;
         if (justPressed) {
            if (this.mc.player.getMainHandStack().getItem() instanceof BlockItem) {
               if (this.mc.crosshairTarget instanceof BlockHitResult initialHit) {
                  if (initialHit.getType() == Type.BLOCK) {
                     DecoupledAimState dState = DecoupledAimState.get();
                     this.savedVisualYaw = dState.isActive() ? dState.getVisualYaw() : this.mc.player.getYaw();
                     this.savedVisualPitch = dState.isActive() ? dState.getVisualPitch() : this.mc.player.getPitch();
                     List<BlockHitResult> targets = this.calculateInlineTargets(initialHit);
                     if (!targets.isEmpty()) {
                        this.mc.options.useKey.setPressed(false);
                        AimAngles lastAngles = null;

                        for (BlockHitResult hit : targets) {
                           Vec3d aimPoint = this.faceCenterVec(hit.getBlockPos(), hit.getSide());
                           AimAngles angles = AimMath.anglesTo(this.mc.player, aimPoint);
                           this.mc.player.setYaw(angles.yaw());
                           this.mc.player.setPitch(angles.pitch());
                           this.placeBlock(hit);
                           lastAngles = angles;
                        }

                        if (lastAngles != null) {
                           this.maintainAngles = lastAngles;
                           this.maintainTicks = 6;
                           this.needsDecoupledSeed = true;
                        }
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
      if (this.mc.player != null && this.maintainAngles != null) {
         if (this.needsDecoupledSeed) {
            this.mc.player.setYaw(this.savedVisualYaw);
            this.mc.player.setPitch(this.savedVisualPitch);
            this.needsDecoupledSeed = false;
         }

         SilentAimSystem.get()
            .apply(
               event,
               SilentAimRequest.builder("multi-place", this.maintainAngles)
                  .priority(125)
                  .smoothingProfile(AimSmoothingProfile.instant())
                  .decoupled(true)
                  .globalDecoupledAllowed(false)
                  .shortestYawPath(true)
                  .build()
            );
      }
   }

   private List<BlockHitResult> calculateInlineTargets(BlockHitResult initialHit) {
      BlockPos basePos = initialHit.getBlockPos();
      Direction face = initialHit.getSide();
      double rad = Math.toRadians(this.savedVisualYaw);
      double sinYaw = Math.sin(rad);
      double cosYaw = Math.cos(rad);
      int stepX;
      int stepZ;
      if (Math.abs(sinYaw) >= Math.abs(cosYaw)) {
         stepX = sinYaw > 0.0 ? -1 : 1;
         stepZ = 0;
      } else {
         stepX = 0;
         stepZ = cosYaw > 0.0 ? 1 : -1;
      }

      List<BlockHitResult> results = new ArrayList<>();
      int n = (Integer)this.count.get();

      for (int i = 0; i < n; i++) {
         BlockPos supportPos = basePos.add(stepX * i, 0, stepZ * i);
         if (this.isValidPlacement(supportPos, face)) {
            Vec3d hitPoint = this.faceCenterVec(supportPos, face);
            if (!(this.mc.player.getEyePos().distanceTo(hitPoint) > 4.5)) {
               results.add(new BlockHitResult(hitPoint, face, supportPos, false));
            }
         }
      }

      return results;
   }

   private boolean isValidPlacement(BlockPos supportPos, Direction face) {
      if (this.mc.world == null) {
         return false;
      } else {
         BlockState supportState = this.mc.world.getBlockState(supportPos);
         if (!supportState.isAir() && !supportState.isReplaceable()) {
            BlockPos placePos = supportPos.offset(face);
            BlockState placeState = this.mc.world.getBlockState(placePos);
            return placeState.isAir() || placeState.isReplaceable();
         } else {
            return false;
         }
      }
   }

   private void placeBlock(BlockHitResult hit) {
      HitResult prev = this.mc.crosshairTarget;
      this.mc.crosshairTarget = hit;

      try {
         RealClickSimulator.rightClick();
      } finally {
         this.mc.crosshairTarget = prev;
      }
   }

   private Vec3d faceCenterVec(BlockPos pos, Direction face) {
      return new Vec3d(
         pos.getX() + 0.5 + face.getOffsetX() * 0.5,
         pos.getY() + 0.5 + face.getOffsetY() * 0.5,
         pos.getZ() + 0.5 + face.getOffsetZ() * 0.5
      );
   }

   private void reset() {
      this.maintainAngles = null;
      this.maintainTicks = 0;
      this.needsDecoupledSeed = false;
      SilentAimSystem.get().clearOwner("multi-place");
   }
}

package com.mathelord.eclipse.util;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.world.World;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.client.option.GameOptions;
import net.minecraft.util.math.MathHelper;

public final class EdgeSupportDetector {
   private static final double SUPPORT_SAMPLE_HALF_WIDTH = 0.05;
   private static final double SUPPORT_SAMPLE_HALF_HEIGHT = 0.02;
   private static final double FALL_OFF_MARGIN = 0.05;
   private static final double EDGE_PROBE_Y_OFFSET = -0.1;
   private static final double MIN_DIRECTION_LENGTH_SQ = 9.0E-6;

   private EdgeSupportDetector() {
   }

   public static boolean isCloseToEdge(World world, GameOptions options, PlayerEntity player, double distance, float fallbackYaw) {
      if (world != null && options != null && player != null) {
         Vec3d pos = new Vec3d(player.getX(), player.getY(), player.getZ());
         Vec3d horizontalVelocity = player.getVelocity().multiply(1.0, 0.0, 1.0);
         Vec3d direction;
         if (horizontalVelocity.lengthSquared() > 9.0E-6) {
            direction = horizontalVelocity.normalize();
         } else {
            direction = movementDirection(options, fallbackYaw);
            if (direction.lengthSquared() <= 1.0E-12) {
               return false;
            }
         }

         Vec3d from = pos.add(0.0, -0.1, 0.0);
         Vec3d to = from.add(direction.multiply(Math.max(0.0, distance)));
         if (hasSupportGap(world, player, from, to)) {
            return true;
         } else {
            Vec3d playerPosInTwoTicks = pos.add(horizontalVelocity);
            return wouldBeCloseToFallOff(world, player, pos) || wouldBeCloseToFallOff(world, player, playerPosInTwoTicks);
         }
      } else {
         return false;
      }
   }

   public static Vec3d movementDirection(GameOptions options, float yaw) {
      if (options == null) {
         return Vec3d.ZERO;
      } else {
         boolean forwards = options.forwardKey.isPressed();
         boolean backwards = options.backKey.isPressed();
         boolean left = options.leftKey.isPressed();
         boolean right = options.rightKey.isPressed();
         if (forwards == backwards && left == right) {
            return Vec3d.ZERO;
         } else {
            float forwardMultiplier;
            if (backwards && !forwards) {
               yaw += 180.0F;
               forwardMultiplier = -0.5F;
            } else if (forwards && !backwards) {
               forwardMultiplier = 0.5F;
            } else {
               forwardMultiplier = 1.0F;
            }

            if (left && !right) {
               yaw -= 90.0F * forwardMultiplier;
            }

            if (right && !left) {
               yaw += 90.0F * forwardMultiplier;
            }

            double radians = Math.toRadians(yaw);
            return new Vec3d(-Math.sin(radians), 0.0, Math.cos(radians)).normalize();
         }
      }
   }

   private static boolean hasSupportGap(World world, PlayerEntity player, Vec3d from, Vec3d to) {
      Vec3d delta = to.subtract(from);
      double length = delta.length();
      if (length <= 1.0E-12) {
         return false;
      } else {
         int steps = Math.max(2, MathHelper.ceil(length / 0.05));

         for (int i = 0; i <= steps; i++) {
            double progress = (double)i / steps;
            Vec3d sample = from.add(delta.multiply(progress));
            if (!hasSupportAt(world, player, sample)) {
               return true;
            }
         }

         return false;
      }
   }

   private static boolean hasSupportAt(World world, PlayerEntity player, Vec3d sample) {
      Box probe = new Box(
         sample.x - 0.05,
         sample.y - 0.02,
         sample.z - 0.05,
         sample.x + 0.05,
         sample.y + 0.02,
         sample.z + 0.05
      );
      return world.getBlockCollisions(player, probe).iterator().hasNext();
   }

   private static boolean wouldBeCloseToFallOff(World world, PlayerEntity player, Vec3d position) {
      Box hitbox = player.getDimensions(player.getPose())
         .getBoxAt(position.x, position.y, position.z)
         .contract(0.05, 0.0, 0.05)
         .offset(0.0, player.fallDistance - player.getStepHeight(), 0.0);
      return world.isSpaceEmpty(player, hitbox);
   }
}

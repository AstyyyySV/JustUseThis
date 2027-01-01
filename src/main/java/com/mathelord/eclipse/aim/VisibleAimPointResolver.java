package com.mathelord.eclipse.aim;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.world.World;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.util.hit.HitResult.Type;
import net.minecraft.world.RaycastContext.FluidHandling;
import net.minecraft.world.RaycastContext.ShapeType;

public final class VisibleAimPointResolver {
   private static final double EDGE_HIT_TOLERANCE = 0.03;
   private static final double NEIGHBOR_RADIUS = 0.24;
   private static final int MIN_VISIBLE_NEIGHBORS = 2;

   private VisibleAimPointResolver() {
   }

   public static Vec3d bestVisiblePoint(ClientPlayerEntity player, World world, Entity target, double range, double reachBonus) {
      if (player != null && world != null && target != null) {
         Vec3d eye = player.getEyePos();
         double maxDistanceSquared = Math.pow(range + reachBonus, 2.0);
         List<Vec3d> visiblePoints = candidatePoints(target)
            .stream()
            .filter(point -> point.squaredDistanceTo(eye) <= maxDistanceSquared)
            .filter(point -> hasLineOfSight(player, world, eye, point))
            .toList();
         return visiblePoints.stream()
            .filter(point -> visibleNeighborCount(point, visiblePoints) >= 2)
            .min(Comparator.comparingDouble(point -> pointScore(point, target, visiblePoints)))
            .orElse(null);
      } else {
         return null;
      }
   }

   public static boolean hasLineOfSight(ClientPlayerEntity player, World world, Vec3d from, Vec3d to) {
      if (player != null && world != null && from != null && to != null) {
         HitResult hit = world.raycast(new RaycastContext(from, to, ShapeType.COLLIDER, FluidHandling.NONE, player));
         return hit == null || hit.getType() == Type.MISS || hit.getPos().squaredDistanceTo(to) <= 9.0E-4;
      } else {
         return false;
      }
   }

   private static List<Vec3d> candidatePoints(Entity target) {
      List<Vec3d> points = new ArrayList<>();
      double height = target.getHeight();
      double width = target.getWidth();
      double eyeHeight = Math.min(height, Math.max(0.0, target instanceof LivingEntity living ? living.getStandingEyeHeight() : height * 0.85));
      double bodyY = Math.min(height * 0.5, eyeHeight * 0.5 + height * 0.15);
      double[] heights = normalizedHeights(height, eyeHeight, bodyY);
      double side = Math.max(0.04, width * 0.3);
      double[][] offsets = new double[][]{
         {0.0, 0.0},
         {-side * 0.45, 0.0},
         {side * 0.45, 0.0},
         {0.0, -side * 0.45},
         {0.0, side * 0.45},
         {-side, 0.0},
         {side, 0.0},
         {0.0, -side},
         {0.0, side},
         {-side * 0.7, -side * 0.7},
         {-side * 0.7, side * 0.7},
         {side * 0.7, -side * 0.7},
         {side * 0.7, side * 0.7}
      };
      double yaw = Math.toRadians(target.getYaw());
      Vec3d right = new Vec3d(Math.cos(yaw), 0.0, Math.sin(yaw));
      Vec3d forward = new Vec3d(-Math.sin(yaw), 0.0, Math.cos(yaw));
      Vec3d base = target.getLerpedPos(1.0F);

      for (double y : heights) {
         for (double[] offset : offsets) {
            points.add(base.add(right.multiply(offset[0])).add(forward.multiply(offset[1])).add(0.0, y, 0.0));
         }
      }

      return points;
   }

   private static double[] normalizedHeights(double height, double eyeHeight, double bodyY) {
      return new double[]{
         bodyY,
         height * 0.42,
         height * 0.34,
         height * 0.26,
         height * 0.18,
         Math.max(0.08, height * 0.11),
         Math.max(0.08, height * 0.07),
         Math.max(0.08, eyeHeight - 0.06)
      };
   }

   private static int visibleNeighborCount(Vec3d point, List<Vec3d> visiblePoints) {
      int count = 0;
      double radiusSquared = 0.0576;

      for (Vec3d visiblePoint : visiblePoints) {
         if (point != visiblePoint && point.squaredDistanceTo(visiblePoint) <= radiusSquared) {
            count++;
         }
      }

      return count;
   }

   private static double pointScore(Vec3d point, Entity target, List<Vec3d> visiblePoints) {
      double height = Math.max((double)target.getHeight(), 1.0E-6);
      double relativeY = AimMath.clamp((point.y - target.getY()) / height, 0.0, 1.0);
      double preferredBodyY = 0.48;
      double bodyScore = Math.abs(relativeY - preferredBodyY);
      double centerScore = horizontalCenterDistance(point, target) / Math.max((double)target.getWidth(), 1.0E-6);
      double clusterBonus = Math.min(visibleNeighborCount(point, visiblePoints), 8) * 0.08;
      return bodyScore + centerScore * 0.35 - clusterBonus;
   }

   private static double horizontalCenterDistance(Vec3d point, Entity target) {
      return Math.hypot(point.x - target.getX(), point.z - target.getZ());
   }
}

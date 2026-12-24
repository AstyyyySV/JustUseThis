package cc.mochi;

import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

public record RailPlacementCandidate(BlockPos rail, BlockPos support, Vec3d aimPoint, float yaw, float pitch, int[] intercepts) {
   public static int[] getIntercepts(RailPlacementCandidate railPlacementCandidate) {
      return railPlacementCandidate.intercepts;
   }

   public BlockPos getSupport2() {
      return getSupport(this);
   }

   public float getYaw2() {
      return getYaw(this);
   }

   public Vec3d computeVec3d() {
      return ProjectileAimPlanner.computeVec3dForBlockPos(this.rail);
   }

   public BlockPos getRail2() {
      return getRail(this);
   }

   public static BlockPos getRail(RailPlacementCandidate railPlacementCandidate) {
      return railPlacementCandidate.rail;
   }

   public int computeInt() {
      int maxValue = Integer.MAX_VALUE;
      int[] intercepts2 = this.intercepts;
      int length = intercepts2.length;
      int intValue = 0;

      while (intValue < length) {
         int intValue2 = intercepts2[intValue];
         if (intValue2 > 0) {
            maxValue = Math.min(maxValue, intValue2);
         }

         intValue++;
      }

      return maxValue == Integer.MAX_VALUE ? -1 : maxValue;
   }

   public static Vec3d getAimPoint(RailPlacementCandidate railPlacementCandidate) {
      return railPlacementCandidate.aimPoint;
   }

   public static float getYaw(RailPlacementCandidate railPlacementCandidate) {
      return railPlacementCandidate.yaw;
   }

   public int computeInt2(int intValue, int intValue2) {
      int intValue3 = 0;
      int[] intercepts2 = getIntercepts(this);
      int length = intercepts2.length;

      for (int intValue4 = 0; intValue4 < length; intValue4++) {
         int intValue5 = intercepts2[intValue4];
         if (ColorInterpolation.checkCondition(intValue, intValue5, intValue2)) {
            intValue3++;
         }
      }

      return intValue3;
   }

   public static BlockPos getSupport(RailPlacementCandidate railPlacementCandidate) {
      return railPlacementCandidate.support;
   }

   public int[] getIntercepts32() {
      return getIntercepts(this);
   }

   public Vec3d getAimPoint2() {
      return getAimPoint(this);
   }

   public float getPitch2() {
      return getPitch(this);
   }

   public int computeInt3() {
      return getIntercepts(this)[0];
   }

   public static float getPitch(RailPlacementCandidate railPlacementCandidate) {
      return railPlacementCandidate.pitch;
   }
}

package cc.mochi;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.block.BlockState;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.LivingEntity;
import net.minecraft.fluid.FluidState;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.Direction.Type;
import net.minecraft.world.RaycastContext;
import net.minecraft.world.RaycastContext.FluidHandling;
import net.minecraft.world.RaycastContext.ShapeType;

public final class WorldTargetUtils {
   private static final MinecraftClient minecraftClient = MinecraftClient.getInstance();

   public static Vec3d createVec3d(BlockPos blockPos) {
      return new Vec3d((double)blockPos.getX() + 0.5, (double)blockPos.getY(), (double)blockPos.getZ() + 0.5);
   }

   public static MinecraftClient getMinecraftClient() {
      return minecraftClient;
   }

   private static List computeListForLivingEntity(LivingEntity livingEntity, double doubleValue) {
      ArrayList arrayList = new ArrayList();
      LinkedHashSet linkedHashSet = new LinkedHashSet();
      Iterator iterator = computeListForLivingEntity2(livingEntity, doubleValue).iterator();

      while (iterator.hasNext()) {
         BlockPos blockPos = (BlockPos)iterator.next();
         updateStateForList(arrayList, linkedHashSet, blockPos);
         updateStateForList(arrayList, linkedHashSet, blockPos.down());
         Iterator iterator2 = Type.HORIZONTAL.iterator();

         while (iterator2.hasNext()) {
            Direction direction = (Direction)iterator2.next();
            updateStateForList(arrayList, linkedHashSet, blockPos.offset(direction));
            updateStateForList(arrayList, linkedHashSet, blockPos.offset(direction).down());
         }
      }

      return arrayList;
   }

   public static boolean testBlockPos(BlockPos blockPos, double doubleValue, double doubleValue2) {
      if (getMinecraftClient().world != null) {
         if (MinecraftClientAccess34.getPlayer(getMinecraftClient()) != null) {
            if (blockPos != null) {
               BlockState blockState = MinecraftClientAccess34.getWorld(minecraftClient).getBlockState(blockPos);
               if (!blockState.isAir()) {
                  return false;
               }

               BlockPos blockPos2 = blockPos.down();
               if (!testBlockPos3(blockPos2)) {
                  return false;
               }

               if ((double)blockPos.getY() >= MinecraftClientAccess34.getPlayer(getMinecraftClient()).getEyeY()) {
                  return false;
               }

               double doubleValue3 = MinecraftClientAccess34.getPlayer(getMinecraftClient()).getEyePos().distanceTo(createVec3d(blockPos));
               if (doubleValue3 >= doubleValue) {
                  if (doubleValue3 <= doubleValue2) {
                     return true;
                  }
               }

               return false;
            }
         }
      }

      return false;
   }

   public static ObstacleTarget computeObstacleTargetForLivingEntity(LivingEntity livingEntity, double doubleValue, double doubleValue2, double doubleValue3) {
      if (minecraftClient.player != null && minecraftClient.world != null && livingEntity != null) {
         Vec3d eyePos = getMinecraftClient().player.getEyePos();
         double doubleValue4 = max(doubleValue);
         double doubleValue5 = max(Math.max(doubleValue, doubleValue2));
         List list = computeListForLivingEntity2(livingEntity, doubleValue3);

         int intValue = 0;

         while (intValue < list.size()) {
            BlockPos blockPos = (BlockPos)list.get(intValue);
            if ((testBlockPos(blockPos, doubleValue4, doubleValue5))) {
               Vec3d vec3d = createVec3d(blockPos);
               if (testVec3d(eyePos, vec3d)) {
                  return new ObstacleTarget(ObstacleKind.COBWEB, blockPos, vec3d, eyePos.distanceTo(vec3d), intValue);
               }
            }

            intValue++;
         }

         return null;
      } else {
         return null;
      }
   }

   private static double max(double doubleValue) {
      return Math.max((0.0), Math.min(4.5, doubleValue));
   }

   public static boolean testBlockPos2(BlockPos blockPos) {
      if (getMinecraftClient().world != null) {
         if (blockPos != null) {
            FluidState fluidState = getMinecraftClient().world.getFluidState(blockPos);
            if (!fluidState.isEmpty() && fluidState.isStill()) {
               if (!fluidState.isIn(FluidTags.WATER)) {
                  if (!fluidState.isIn(MinecraftClientAccess34.getLAVA())) {
                     return false;
                  }
               }

               return true;
            }

            return false;
         }
      }

      return false;
   }

   public static ObstacleTarget computeObstacleTargetForLivingEntity2(LivingEntity livingEntity, double doubleValue, double doubleValue2, double doubleValue3) {
      if (getMinecraftClient().player != null) {
         if (MinecraftClientAccess34.getWorld(minecraftClient) != null && livingEntity != null) {
            Vec3d eyePos = MinecraftClientAccess34.getPlayer(getMinecraftClient()).getEyePos();
            double doubleValue4 = max(doubleValue);
            double doubleValue5 = max(Math.max(doubleValue, doubleValue2));
            ObstacleTarget obstacleTarget = null;

            for (BlockPos blockPos : (java.lang.Iterable<BlockPos>)(java.lang.Iterable<?>)(computeListForLivingEntity(livingEntity, doubleValue3))) {
               if (testBlockPos2(blockPos)) {
                  Vec3d vec3d = Vec3d.ofCenter(blockPos);
                  double doubleValue6 = eyePos.distanceTo(vec3d);
                  if (!(doubleValue6 < doubleValue4)) {
                     if (doubleValue6 > doubleValue5) {
                     } else if (testVec3d(eyePos, vec3d)) {
                        if (obstacleTarget != null) {
                           if (!(doubleValue6 < obstacleTarget.getDistance2())) {
                              continue;
                           }
                        }

                        ThreadLocalRandom.current().nextInt(14);
                        obstacleTarget = new ObstacleTarget(ObstacleKind.FLUID, blockPos, vec3d, doubleValue6, 0);
                     }
                  }
               }
            }

            return obstacleTarget;
         }
      }

      return null;
   }

   private static void updateStateForList(List list, Set set, BlockPos blockPos) {
      BlockPos blockPos2 = blockPos.toImmutable();
      if (set.add(blockPos2)) {
         list.add(blockPos2);
      }
   }

   private static boolean testVec3d(Vec3d vec3d, Vec3d vec3d2) {
      if (MinecraftClientAccess34.getWorld(minecraftClient) != null) {
         if (MinecraftClientAccess34.getPlayer(minecraftClient) != null) {
            BlockHitResult blockHitResult = MinecraftClientAccess34.getWorld(minecraftClient).raycast(new RaycastContext(vec3d, vec3d2, ShapeType.OUTLINE, FluidHandling.NONE, MinecraftClientAccess34.getPlayer(getMinecraftClient())));
            if (blockHitResult != null) {
               if (blockHitResult.getType() == net.minecraft.util.hit.HitResult.Type.BLOCK) {
                  double doubleValue = blockHitResult.getPos().squaredDistanceTo(vec3d);
                  double doubleValue2 = vec3d2.squaredDistanceTo(vec3d);

                  return ((doubleValue >= doubleValue2 - (1.0E-4) ? 1 : 0) != 0);
               }
            }

            return true;
         }
      }

      return false;
   }

   private static boolean testBlockPos3(BlockPos blockPos) {
      if (MinecraftClientAccess34.getWorld(getMinecraftClient()) == null) {
         return false;
      } else {
         BlockState blockState = getMinecraftClient().world.getBlockState(blockPos);
         if (!blockState.isAir()) {
            if (blockState.getFluidState().isEmpty()) {
               if (blockState.getCollisionShape(MinecraftClientAccess34.getWorld(minecraftClient), blockPos).isEmpty()) {
                  if (!blockState.isOf(MinecraftClientAccess34.getCOBWEB())) {
                     return false;
                  }
               }

               return true;
            }
         }

         return false;
      }
   }

   private WorldTargetUtils() {
   }

   public static List computeListForLivingEntity2(LivingEntity livingEntity, double doubleValue) {
      ArrayList arrayList = new ArrayList();
      LinkedHashSet linkedHashSet = new LinkedHashSet();
      if (livingEntity == null) {
         return arrayList;
      } else {
         Vec3d entityPos = livingEntity.getEntityPos();
         updateStateForList2(arrayList, linkedHashSet, entityPos);
         double doubleValue2 = Math.min(Math.max(0.0, doubleValue), 0.6);
         double doubleValue3 = 0.05;

         while (true) {
            if (!(doubleValue3 <= doubleValue2 + (1.0E-6))) {
               return arrayList;
            }

            Vec3d vec3d = EntityMotionTracker.computeVec3dForLivingEntity2(livingEntity, doubleValue3);
            updateStateForList2(arrayList, linkedHashSet, entityPos.add(vec3d));
            doubleValue3 += 0.05;
         }
      }
   }

   private static void updateStateForList2(List list, Set set, Vec3d vec3d) {
      updateStateForList(list, set, BlockPos.ofFloored(vec3d.x, vec3d.y, vec3d.z));
   }

}

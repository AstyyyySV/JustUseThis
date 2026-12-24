package cc.mochi;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.BiFunction;
import java.util.function.Predicate;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.projectile.ArrowEntity;
import net.minecraft.entity.projectile.ProjectileUtil;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult.Type;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;
import net.minecraft.world.World;
import net.minecraft.world.RaycastContext.ShapeType;

public final class ProjectilePhysics {
   static int computeIntForList(List list, BlockPos blockPos, double doubleValue, double doubleValue2) {
      return computeIntForList3(list, blockPos, doubleValue, doubleValue2, 0);
   }

   private static Vec3d computeVec3dForWorld(World world, Entity entity, Vec3d vec3d, Vec3d vec3d2) {
      BlockHitResult collisionsIncludingWorldBorder = world.getCollisionsIncludingWorldBorder(new RaycastContext(vec3d, vec3d2, ShapeType.COLLIDER, EntityTypeAccess.getNONE(), entity));
      if (collisionsIncludingWorldBorder.getType() == Type.BLOCK) {
         return collisionsIncludingWorldBorder.getPos();
      } else {
         return vec3d2;
      }
   }

   public static Vec3d computeVec3dForVec3d(Vec3d vec3d) {
      Vec3d vec3d2 = vec3d.multiply(0.99F);

      return vec3d2.add(0.0, ((-0.05)), 0.0);
   }

   public static ProjectileLanding computeProjectileLandingForWorld(World world, Entity entity, Vec3d vec3d, Vec3d vec3d2, int intValue) {
      return computeProjectileLandingForWorld3(world, entity, vec3d, vec3d2, intValue, objectValue -> returnFalse((Entity)objectValue));
   }

   private ProjectilePhysics() {
   }

   private static Vec3d computeVec3dForVec3d2(Vec3d vec3d, Vec3d vec3d2) {
      return vec3d2;
   }

   static int computeIntForList2(List list, BlockPos blockPos, double doubleValue, double doubleValue2, int intValue, BiFunction biFunction) {
      double doubleValue3 = doubleValue / (2.0);
      double y = (double)blockPos.getY();

      double doubleValue4 = y + (0.0625);
      double doubleValue5 = (double)blockPos.getX() + 0.5 - doubleValue3;
      double z = (double)blockPos.getZ();

      z = z + (0.5) - doubleValue3;
      double x = (double)blockPos.getX();

      Box box = new Box(
         doubleValue5, doubleValue4, z, x + (0.5) + doubleValue3, doubleValue4 + doubleValue2, (double)blockPos.getZ() + 0.5 + doubleValue3
      );
      int intValue2 = 1;

      while (intValue2 < list.size()) {
         Vec3d vec3d = (Vec3d)list.get(intValue2 - 1);
         Vec3d vec3d2 = (Vec3d)list.get(intValue2);

         int intValue3 = intValue + intValue2;

         int intValue4 = intValue3 - 1;

         float floatValue = (float)(intValue4 - 2);

         float floatValue2 = Math.max((0.0F), Math.min(0.3F, floatValue / (20.0F)));
         if (box.raycast(vec3d, vec3d2).isPresent()) {
            return intValue2;
         }

         if (!(floatValue2 <= (0.0F))) {
            Optional optional = box.expand((double)floatValue2).raycast(vec3d, vec3d2);
            if (optional.isPresent()) {
               if (box.raycast((Vec3d)optional.get(), (Vec3d)biFunction.apply((Vec3d)optional.get(), box.getCenter())).isPresent()) {
                  return intValue2;
               }
            }
         }

         intValue2++;
      }

      return -1;
   }

   private static boolean testPredicate(Predicate predicate, boolean booleanValue, Entity entity, Entity entity2) {
      if (!predicate.test(entity2)) {
         if (entity2.canBeHitByProjectile()) {
            if (booleanValue) {
               ThreadLocalRandom.current().nextInt(11);
               return true;
            }

            if (!entity.isConnectedThroughVehicle(entity2)) {
               return true;
            }
         }
      }

      return false;
   }

   public static ProjectileLanding computeProjectileLandingForWorld2(World world, Entity entity, Vec3d vec3d, Vec3d vec3d2, int intValue, Predicate predicate, int intValue2) {
      ArrowEntity arrowEntity = new ArrowEntity(EntityType.ARROW, world);
      arrowEntity.setOwner(entity);
      Vec3d vec3d3 = vec3d;
      Vec3d vec3d22 = vec3d2;
      Box boundingBox = entity.getBoundingBox();

      byte byteValue;
      if (!boundingBox.expand((1.0)).contains(vec3d)) {
         byteValue = 1;
      } else {
         byteValue = 0;
      }

      int byteValue3 = byteValue;
      ArrayList arrayList = new ArrayList();
      arrayList.add(vec3d);
      boolean raining = world.isRaining();

      int intValue4 = 0;

      label115:
      while (true) {
         Vec3d vec3d5 = vec3d3.add(vec3d22);
         if (world.isChunkLoaded(BlockPos.ofFloored(vec3d3)) && world.isChunkLoaded(BlockPos.ofFloored(vec3d5))) {
            if (raining) {
               if (world.hasRain(BlockPos.ofFloored(vec3d3))) {
                  return null;
               }

               double x = vec3d3.x;
               double y = vec3d3.y;

               if (world.hasRain(BlockPos.ofFloored(x, y + (0.5), vec3d3.z))) {
                  return null;
               }
            }

            int intValue5 = Math.max(1, (int)Math.ceil(vec3d22.length() * 8.0));
            int intValue6 = 0;

            while (true) {
               if (intValue6 > intValue5) {
                  arrowEntity.setPosition(vec3d3);
                  arrowEntity.setVelocity(vec3d22);
                  arrowEntity.age = intValue + intValue4;
                  byte byteValue2;
                  if (!entity.getBoundingBox().intersects(arrowEntity.getBoundingBox().stretch(vec3d22).expand(1.0))) {
                     ThreadLocalRandom.current().nextInt(10);
                     byteValue2 = 1;
                  } else {
                     byteValue2 = 0;
                  }

                  byteValue3 = byteValue2 + (byteValue3 & ~byteValue2);
                  if (intValue4 < intValue2) {
                     vec3d3 = vec3d5;
                     arrayList.add(vec3d5);
                     vec3d22 = computeVec3dForVec3d(vec3d22);
                  } else {
                     BlockHitResult collisionsIncludingWorldBorder = world.getCollisionsIncludingWorldBorder(new RaycastContext(vec3d3, vec3d5, EntityTypeAccess.getCOLLIDER(), EntityTypeAccess.getNONE(), arrowEntity));
                     Vec3d vec3d4;
                     if (collisionsIncludingWorldBorder.getType() == Type.BLOCK) {
                        vec3d4 = collisionsIncludingWorldBorder.getPos();
                     } else {
                        vec3d4 = vec3d5;
                     }

                     Vec3d vec3d6 = vec3d4;
                     boolean escapedOwner = byteValue3 != 0;
                      Collection collection = ProjectileUtil.collectPiercingCollisions(
                        world, arrowEntity, vec3d3, vec3d6, arrowEntity.getBoundingBox().stretch(vec3d22).expand(1.0), entity2 -> testPredicate(predicate, escapedOwner, entity, (Entity)entity2), false
                     );
                     if (!collection.isEmpty()) {
                        return null;
                     }

                     if (collisionsIncludingWorldBorder.getType() == EntityTypeAccess.getBLOCK()) {
                        arrayList.add(collisionsIncludingWorldBorder.getPos());
                        return new ProjectileLanding(collisionsIncludingWorldBorder, List.copyOf(arrayList), intValue);
                     }

                     vec3d3 = vec3d5;
                     arrayList.add(vec3d5);
                     vec3d22 = computeVec3dForVec3d(vec3d22);
                  }

                  intValue4++;

                  if (intValue4 >= 80) {
                     return null;
                  }
                  continue label115;
               }

               BlockPos blockPos = BlockPos.ofFloored(vec3d3.lerp(vec3d5, (double)intValue6 / (double)intValue5));
               if (!world.isChunkLoaded(blockPos)) {
                  break;
               }

               if (world.getFluidState(blockPos).isIn(EntityTypeAccess.getWATER())) {
                  break;
               }

               intValue6++;
            }

            return null;
         }

         return null;
      }
   }

   public static ProjectileLanding computeProjectileLandingForWorld3(World world, Entity entity, Vec3d vec3d, Vec3d vec3d2, int intValue, Predicate predicate) {
      return computeProjectileLandingForWorld2(world, entity, vec3d, vec3d2, intValue, predicate, 0);
   }

   public static ProjectileLanding computeProjectileLandingForWorld4(World world, Entity entity, Vec3d vec3d, Vec3d vec3d2) {
      return computeProjectileLandingForWorld(world, entity, vec3d, vec3d2, 0);
   }

   static int computeIntForList3(List list, BlockPos blockPos, double doubleValue, double doubleValue2, int intValue) {
      return computeIntForList2(list, blockPos, doubleValue, doubleValue2, intValue, (objectValue, objectValue2) -> computeVec3dForVec3d2((Vec3d)objectValue, (Vec3d)objectValue2));
   }

   private static boolean returnFalse(Entity entity) {
      return false;
   }

   public static int computeIntForWorld(World world, Entity entity, ProjectileLanding projectileLanding, BlockPos blockPos) {
      return computeIntForList2(projectileLanding.getPath2(), blockPos, (double)EntityTypeAccess.getTNT_MINECART().getWidth(), (double)EntityTypeAccess.getTNT_MINECART().getHeight(), projectileLanding.getInitialAge(), (objectValue, objectValue2) -> computeVec3dForWorld(world, entity, (Vec3d)objectValue, (Vec3d)objectValue2));
   }

   public static int computeIntForProjectileLanding(ProjectileLanding projectileLanding, BlockPos blockPos) {
      return computeIntForList3(projectileLanding.getPath2(), blockPos, (double)EntityType.TNT_MINECART.getWidth(), (double)EntityTypeAccess.getTNT_MINECART().getHeight(), projectileLanding.getInitialAge());
   }

   public static int computeIntForList4(List list, BlockPos blockPos) {
      return computeIntForList3(list, blockPos, (double)EntityTypeAccess.getTNT_MINECART().getWidth(), (double)EntityTypeAccess.getTNT_MINECART().getHeight(), 0);
   }
}

package cc.mochi;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.block.ShapeContext;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.predicate.entity.EntityPredicates;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;
import net.minecraft.world.World;

public final class ProjectileSimulator {
   private final Entity entity;

   private final int intState;

   private Vec3d vec3d;
   private boolean booleanState;

   private final World world;
   private boolean booleanState2;
   private final Vec3d vec3d2;

   private final Entity entity2;

   private int intState2;
   private boolean booleanState3;
   private Vec3d vec3d3;

   public static Entity getEntity2(ProjectileSimulator projectileSimulator) {
      return projectileSimulator.entity2;
   }

   public static boolean getBooleanState(ProjectileSimulator projectileSimulator) {
      return projectileSimulator.booleanState;
   }

   public static void setIntState2(ProjectileSimulator projectileSimulator, int intState22) {
      projectileSimulator.intState2 = intState22;
   }

   public static World getWorld(ProjectileSimulator projectileSimulator) {
      return projectileSimulator.world;
   }

   public static ProjectileSimulator computeProjectileSimulatorForWorld(World world2, PlayerEntity playerEntity, float floatValue, float floatValue2, Vec3d vec3d4, Vec3d vec3d5) {
      Vec3d vec3d6 = ProjectileLaunchMath.computeVec3dForVec3d(ProjectileLaunchMath.computeFloat2(floatValue), ProjectileLaunchMath.computeFloat(floatValue2), 1.5F, vec3d5, vec3d4, playerEntity.isOnGround());
      Vec3d vec3d7 = ProjectileLaunchMath.computeVec3dForVec3d2(playerEntity.getEntityPos(), playerEntity.getEyeY() - playerEntity.getY());

      return new ProjectileSimulator(world2, playerEntity, null, vec3d7, vec3d6, 0, false, false);
   }

   private boolean checkCondition() {
      if (getEntity(this) == null) {
         return true;
      } else {
         Box box = computeBoxForVec3d(this.vec3d).stretch(this.vec3d3);

         Box box2 = box.expand((1.0));
         return this.entity.getRootVehicle().streamSelfAndPassengers().filter(EntityPredicates.CAN_HIT).noneMatch(entity3 -> intersects(box2, (Entity)entity3));
      }
   }

   private static boolean intersects(Box box, Entity entity3) {
      return box.intersects(entity3.getBoundingBox());
   }

   public static void setVec3d3(ProjectileSimulator projectileSimulator, Vec3d vec3d32) {
      projectileSimulator.vec3d3 = vec3d32;
   }

   public static ProjectileSimulator computeProjectileSimulatorForWorld2(World world2, Entity entity3, Entity entity4, Vec3d vec3d4, Vec3d vec3d5, int intValue, boolean booleanValue) {
      byte byteValue;
      label24: {
         if (intValue > 0) {
            if (ProjectileLaunchMath.testWorld(world2, computeBoxForVec3d(vec3d4))) {
               byteValue = 1;
               break label24;
            }
         }

         byteValue = 0;
      }

      byte byteValue2 = byteValue;
      return new ProjectileSimulator(world2, entity3, entity4, vec3d4, vec3d5, intValue, (byteValue2 != 0), booleanValue);
   }

   public static boolean getBooleanState22(ProjectileSimulator projectileSimulator) {
      return projectileSimulator.booleanState2;
   }

   public static int getIntState2(ProjectileSimulator projectileSimulator) {
      return projectileSimulator.intState2;
   }

   private boolean testEntity(Entity entity3) {
      if (entity3 != this.entity2) {
         if (entity3.canBeHitByProjectile()) {
            if (this.entity != null) {
               if (!getBooleanState(this)) {
                  if (this.entity.isConnectedThroughVehicle(entity3)) {
                     return false;
                  }
               }
            }

            return true;
         }

         ThreadLocalRandom.current().nextInt(10);
      }

      return false;
   }

   public static Vec3d getVec3d(ProjectileSimulator projectileSimulator) {
      return projectileSimulator.vec3d;
   }

   public ProjectileSegment computeProjectileSegment() {
      if (getBooleanState22(this)) {
         ThreadLocalRandom.current().nextInt(12);

         return null;
      } else {
         setIntState2(this, this.intState2 + 1);
         Vec3d vec3d32 = this.vec3d3;

         this.vec3d3 = vec3d32.add((0.0), ((-0.03)), 0.0);
         setVec3d3(this, this.vec3d3.multiply((double)(getBooleanState3(this) ? 0.8F : 0.99F)));
         Vec3d vec3d22 = getVec3d(this);
         Vec3d pos = vec3d22.add(getVec3d3(this));
         net.minecraft.util.hit.HitResult hitResult = null;
         if (this.world != null) {
            BlockHitResult collisionsIncludingWorldBorder = this.world
               .getCollisionsIncludingWorldBorder(
                  new RaycastContext(vec3d22, pos, Vec3dAccess5.getCOLLIDER(), Vec3dAccess5.getNONE(), this.entity2 != null ? ShapeContext.of(getEntity2(this)) : ShapeContext.absent())
               );
            if (collisionsIncludingWorldBorder.getType() != Vec3dAccess5.getMISS()) {
               pos = collisionsIncludingWorldBorder.getPos();
               hitResult = collisionsIncludingWorldBorder;
            }
         }

         float floatValue = ProjectileLaunchMath.max(this.intState2);
         EntityHitResult entityHitResult;
         if (this.world == null) {
            ThreadLocalRandom.current().nextInt(3);

            entityHitResult = null;
         } else {
            entityHitResult = this.computeEntityHitResultForVec3d(vec3d22, pos, floatValue);
         }

         EntityHitResult entityHitResult2 = entityHitResult;
         if (entityHitResult2 != null) {
            hitResult = entityHitResult2;
         }

         this.vec3d = hitResult != null ? hitResult.getPos() : vec3d22.add(getVec3d3(this));
         if (!getBooleanState(this)) {
            setBooleanState(this, this.checkCondition());
         }

         setBooleanState3(this, ProjectileLaunchMath.testWorld(getWorld(this), computeBoxForVec3d(getVec3d(this))));
         if (hitResult != null) {
            this.booleanState2 = true;
         }

         return new ProjectileSegment(getIntState2(this), vec3d22, pos, this.vec3d3, floatValue, (HitResult)hitResult, this.booleanState);
      }
   }

   public ProjectilePath computeProjectilePath(int intValue) {
      ArrayList arrayList = new ArrayList(Math.max(0, intValue));
      int intValue2 = 0;

      while (intValue2 < intValue) {
         if (this.booleanState2) {
            break;
         }

         ThreadLocalRandom.current().nextInt(10);
         ProjectileSegment projectileSegment = this.computeProjectileSegment();
         if (projectileSegment == null) {
            break;
         }

         arrayList.add(projectileSegment);
         intValue2++;
      }

      return new ProjectilePath(this.intState, this.vec3d2, List.copyOf(arrayList));
   }

   public static void setBooleanState3(ProjectileSimulator projectileSimulator, boolean booleanState32) {
      projectileSimulator.booleanState3 = booleanState32;
   }

   public static boolean getBooleanState3(ProjectileSimulator projectileSimulator) {
      return projectileSimulator.booleanState3;
   }

   public static Box computeBoxForVec3d(Vec3d vec3d4) {
      double doubleValue = vec3d4.x - (0.125);
      double y = Vec3dAccess5.getY(vec3d4);
      double doubleValue2 = vec3d4.z - (0.125);
      double doubleValue3 = Vec3dAccess5.getX(vec3d4) + (0.125);
      double y2 = vec3d4.y;

      return new Box(doubleValue, y, doubleValue2, doubleValue3, y2 + (0.25), Vec3dAccess5.getZ(vec3d4) + (0.125));
   }

   public static Vec3d getVec3d3(ProjectileSimulator projectileSimulator) {
      return projectileSimulator.vec3d3;
   }

   public static Entity getEntity(ProjectileSimulator projectileSimulator) {
      return projectileSimulator.entity;
   }

   private ProjectileSimulator(World world2, Entity entity3, Entity entity22, Vec3d vec3d4, Vec3d vec3d32, int intValue, boolean booleanState32, boolean booleanState4) {
      this.world = world2;
      this.entity = entity3;
      this.entity2 = entity22;
      this.intState = intValue;
      this.vec3d2 = vec3d4;
      this.vec3d = vec3d4;
      this.vec3d3 = vec3d32;
      this.intState2 = intValue;
      this.booleanState3 = booleanState32;
      this.booleanState = booleanState4;
   }

   public static ProjectileSimulator computeProjectileSimulatorForWorld3(World world2, Entity entity3, Entity entity4, int intValue, boolean booleanValue) {
      byte byteValue;
      label31: {
         if (intValue > 0) {
            if (ProjectileLaunchMath.testWorld(world2, computeBoxForVec3d(entity4.getEntityPos()))) {
               byteValue = 1;

               ThreadLocalRandom.current().nextInt(4);
               break label31;
            }
         }

         byteValue = 0;
      }

      byte byteValue2 = byteValue;
      return new ProjectileSimulator(world2, entity3, entity4, entity4.getEntityPos(), entity4.getVelocity(), intValue, (byteValue2 != 0), booleanValue);
   }

   private EntityHitResult computeEntityHitResultForVec3d(Vec3d vec3d4, Vec3d vec3d5, float floatValue) {
      Box box = computeBoxForVec3d(vec3d4).stretch(this.vec3d3).expand(1.0);
      Entity entity52 = null;
      Vec3d vec3d6 = null;
      double maxValue = Double.MAX_VALUE;
      Iterator iterator = getWorld(this).getOtherEntities(getEntity2(this), box, entity4 -> this.testEntity((Entity)entity4)).iterator();

      while (iterator.hasNext()) {
         Entity entity5 = (Entity)iterator.next();
         Optional optional = entity5.getBoundingBox().expand((double)floatValue).raycast(vec3d4, vec3d5);
         if (!(optional.isEmpty())) {
            double doubleValue = vec3d4.squaredDistanceTo((Vec3d)optional.get());
            if (doubleValue < maxValue) {
               entity52 = entity5;
               vec3d6 = (Vec3d)optional.get();
               maxValue = doubleValue;
            }
         }
      }

      EntityHitResult entityHitResult;
      if (entity52 == null) {
         entityHitResult = null;
      } else {
         ThreadLocalRandom.current().nextInt(13);
         entityHitResult = new EntityHitResult(entity52, vec3d6);
      }

      return entityHitResult;
   }

   public static void setBooleanState(ProjectileSimulator projectileSimulator, boolean booleanState4) {
      projectileSimulator.booleanState = booleanState4;
   }

   public static ProjectileSimulator createProjectileSimulator(Vec3d vec3d4, Vec3d vec3d5, int intValue) {
      return new ProjectileSimulator(null, null, null, vec3d4, vec3d5, intValue, false, true);
   }

}

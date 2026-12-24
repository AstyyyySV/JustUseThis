package cc.mochi;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.block.ShapeContext;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.projectile.AbstractWindChargeEntity;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;
import net.minecraft.world.World;
import net.minecraft.world.RaycastContext.ShapeType;

public final class WindChargeSimulator {
   private int counter;

   private final Entity entity;
   private boolean booleanState;

   private boolean booleanState2;
   private Vec3d vec3d;

   private Vec3d vec3d2;

   private final World world;

   public WindChargeSegment computeWindChargeSegment() {
      if (this.booleanState) {
         return null;
      } else {
         this.counter++;
         if (getWorld(this) != null) {
            double y = getVec3d(this).y;
            int topYInclusive = getWorld(this).getTopYInclusive();

            if (y >= (double)(topYInclusive + 31)) {
               setBooleanState(this, true);
               return new WindChargeSegment(getCounter(this), this.vec3d, getVec3d(this), null, true);
            }

            ThreadLocalRandom.current().nextInt(7);
         }

         Vec3d vec3d22 = getVec3d2(this);
         Vec3d vec3d3 = getVec3d2(this).normalize();

         vec3d22 = vec3d22.add(vec3d3.multiply((0.0)));

         setVec3d2(this, vec3d22.multiply((1.0)));
         Vec3d vec3d4 = getVec3d(this);
         Vec3d pos = vec3d4.add(this.vec3d2);
         net.minecraft.util.hit.HitResult hitResult = null;
         if (this.world != null) {
            BlockHitResult collisionsIncludingWorldBorder = getWorld(this)
               .getCollisionsIncludingWorldBorder(new RaycastContext(vec3d4, pos, ShapeType.COLLIDER, ProjectileCollisionAccess.getNONE(), ShapeContext.absent()));
            if (collisionsIncludingWorldBorder.getType() != ProjectileCollisionAccess.getMISS()) {
               pos = collisionsIncludingWorldBorder.getPos();
               hitResult = collisionsIncludingWorldBorder;
            }

            EntityHitResult entityHitResult = this.computeEntityHitResultForVec3d(vec3d4, pos, ProjectileLaunchMath.max(getCounter(this)));
            if (entityHitResult != null) {
               hitResult = entityHitResult;
            }
         }

         this.vec3d = hitResult != null ? hitResult.getPos() : vec3d4.add(this.vec3d2);
         if (!this.booleanState2) {
            this.booleanState2 = this.checkCondition();
         }

         if (hitResult != null) {
            setBooleanState(this, true);
         }

         return new WindChargeSegment(getCounter(this), vec3d4, pos, (HitResult)hitResult, false);
      }
   }

   public static int getCounter(WindChargeSimulator windChargeSimulator) {
      return windChargeSimulator.counter;
   }

   public static World getWorld(WindChargeSimulator windChargeSimulator) {
      return windChargeSimulator.world;
   }

   public List computeList(int intValue) {
      ArrayList arrayList = new ArrayList(Math.max(0, intValue));

      int intValue2 = 0;

      while (intValue2 < intValue && !getBooleanState3(this)) {
         WindChargeSegment windChargeSegment = this.computeWindChargeSegment();
         if (windChargeSegment == null) {
            break;
         }

         arrayList.add(windChargeSegment);
         intValue2++;
      }

      return arrayList;
   }

   public static Vec3d getVec3d(WindChargeSimulator windChargeSimulator) {
      return windChargeSimulator.vec3d;
   }

   public WindChargeSimulator(World world2, Entity entity2, Vec3d vec3d3, Vec3d vec3d22) {
      this.world = world2;
      this.entity = entity2;
      this.vec3d = vec3d3;
      this.vec3d2 = vec3d22;
   }

   public int getCounter42() {
      return getCounter(this);
   }

   public static Entity getEntity(WindChargeSimulator windChargeSimulator) {
      return windChargeSimulator.entity;
   }

   private EntityHitResult computeEntityHitResultForVec3d(Vec3d vec3d3, Vec3d vec3d4, float floatValue) {
      Box box = computeBoxForVec3d(vec3d3).stretch(getVec3d2(this)).expand(1.0);
      Entity entity42 = null;
      Vec3d vec3d5 = null;

      double doubleValue22 = (1.7976931348623157E308);
      Iterator iterator = this.world.getOtherEntities(null, box, entity3 -> this.testEntity((Entity)entity3)).iterator();

      while (iterator.hasNext()) {
         Entity entity4 = (Entity)iterator.next();
         Optional optional = entity4.getBoundingBox().expand((double)floatValue).raycast(vec3d3, vec3d4);
         if (!(optional.isEmpty())) {
            double doubleValue2 = vec3d3.squaredDistanceTo((Vec3d)optional.get());
            if (doubleValue2 < doubleValue22) {
               entity42 = entity4;
               vec3d5 = (Vec3d)optional.get();
               doubleValue22 = doubleValue2;
            }
         }
      }

      if (entity42 == null) {
         return null;
      } else {
         return new EntityHitResult(entity42, vec3d5);
      }
   }

   private static boolean intersects(Box box, Entity entity2) {
      return box.intersects(entity2.getBoundingBox());
   }

   private boolean checkCondition() {
      if (this.entity == null) {
         return true;
      } else {
         Box box = computeBoxForVec3d(this.vec3d).stretch(this.vec3d2).expand(1.0);
         return this.entity.getRootVehicle().streamSelfAndPassengers().filter(ProjectileCollisionAccess.getCAN_HIT()).noneMatch(entity2 -> intersects(box, entity2));
      }
   }

   public static Vec3d createVec3d() {
      return new Vec3d(0.0, 0.006249994F, 0.0);
   }

   public boolean getBooleanState() {
      return this.booleanState;
   }

   public static Vec3d getVec3d2(WindChargeSimulator windChargeSimulator) {
      return windChargeSimulator.vec3d2;
   }

   public static boolean getBooleanState2(WindChargeSimulator windChargeSimulator) {
      return windChargeSimulator.booleanState2;
   }

   public Vec3d getVec3d52() {
      return getVec3d(this);
   }

   public static Box computeBoxForVec3d(Vec3d vec3d3) {
      double doubleValue = ProjectileCollisionAccess.getY(vec3d3) - 0.15F;
      return new Box(vec3d3.x - 0.15625, doubleValue, vec3d3.z - 0.15625, ProjectileCollisionAccess.getX(vec3d3) + 0.15625, doubleValue + 0.3125, ProjectileCollisionAccess.getZ(vec3d3) + 0.15625);
   }

   public static void setBooleanState(WindChargeSimulator windChargeSimulator, boolean booleanState3) {
      windChargeSimulator.booleanState = booleanState3;
   }

   private boolean testEntity(Entity entity2) {
      if (!(entity2 instanceof AbstractWindChargeEntity)) {
         if (entity2.getType() != EntityType.END_CRYSTAL) {
            if (entity2.canBeHitByProjectile()) {
               if (!ProjectileCollisionAccess.getNoClip(entity2)) {
                  if (getEntity(this) != null) {
                     if (!getBooleanState2(this)) {
                        if (getEntity(this).isConnectedThroughVehicle(entity2)) {
                           return false;
                        }
                     }
                  }

                  return true;
               }
            }

            return false;
         }
      }

      return false;
   }

   public Vec3d getVec3d23() {
      return this.vec3d2;
   }

   public static boolean getBooleanState3(WindChargeSimulator windChargeSimulator) {
      return windChargeSimulator.booleanState;
   }

   public static void setVec3d2(WindChargeSimulator windChargeSimulator, Vec3d vec3d22) {
      windChargeSimulator.vec3d2 = vec3d22;
   }

}

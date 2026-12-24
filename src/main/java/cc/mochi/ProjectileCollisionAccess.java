package cc.mochi;

import java.util.function.Predicate;
import net.minecraft.entity.Entity;
import net.minecraft.predicate.entity.EntityPredicates;
import net.minecraft.util.hit.HitResult.Type;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext.FluidHandling;

public class ProjectileCollisionAccess {
   public static Predicate<Entity> getCAN_HIT() {
      return EntityPredicates.CAN_HIT;
   }

   public static double getX(Vec3d vec3d) {
      return vec3d.x;
   }

   public static double getY(Vec3d vec3d) {
      return vec3d.y;
   }

   public static boolean getNoClip(Entity entity) {
      return entity.noClip;
   }

   public static Type getMISS() {
      return Type.MISS;
   }

   public static double getZ(Vec3d vec3d) {
      return vec3d.z;
   }

   public static FluidHandling getNONE() {
      return FluidHandling.NONE;
   }
}

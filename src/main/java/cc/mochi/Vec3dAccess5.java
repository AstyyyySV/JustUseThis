package cc.mochi;

import net.minecraft.util.hit.HitResult.Type;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext.FluidHandling;
import net.minecraft.world.RaycastContext.ShapeType;

public class Vec3dAccess5 {
   public static Type getMISS() {
      return Type.MISS;
   }

   public static double getZ(Vec3d vec3d) {
      return vec3d.z;
   }

   public static double getY(Vec3d vec3d) {
      return vec3d.y;
   }

   public static FluidHandling getNONE() {
      return FluidHandling.NONE;
   }

   public static double getX(Vec3d vec3d) {
      return vec3d.x;
   }

   public static ShapeType getCOLLIDER() {
      return ShapeType.COLLIDER;
   }
}

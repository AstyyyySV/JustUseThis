package cc.mochi;

import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

public class Vec3dAccess3 {
   public static double getX(Vec3d vec3d) {
      return vec3d.x;
   }

   public static double getY(Vec3d vec3d) {
      return vec3d.y;
   }

   public static double getMaxX(Box box) {
      return box.maxX;
   }

   public static double getZ(Vec3d vec3d) {
      return vec3d.z;
   }

   public static double getMinY(Box box) {
      return box.minY;
   }

}

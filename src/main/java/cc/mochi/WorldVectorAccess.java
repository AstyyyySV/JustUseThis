package cc.mochi;

import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

public class WorldVectorAccess {
   public static double getMinZ(Box box) {
      return box.minZ;
   }

   public static double getY(Vec3d vec3d) {
      return vec3d.y;
   }

   public static double getZ(Vec3d vec3d) {
      return vec3d.z;
   }

   public static double getMaxZ(Box box) {
      return box.maxZ;
   }

   public static double getMinY(Box box) {
      return box.minY;
   }

   public static double getMaxX(Box box) {
      return box.maxX;
   }

   public static HazardKind getFALL() {
      return HazardKind.FALL;
   }

   public static double getX(Vec3d vec3d) {
      return vec3d.x;
   }

   public static HazardKind getVOID() {
      return HazardKind.VOID;
   }

   public static HazardKind getBERRY_BUSH() {
      return HazardKind.BERRY_BUSH;
   }

   public static double getMinX(Box box) {
      return box.minX;
   }

   public static double getMaxY(Box box) {
      return box.maxY;
   }

   public static HazardKind getCOBWEB() {
      return HazardKind.COBWEB;
   }

   public static HazardKind getPOWDER_SNOW() {
      return HazardKind.POWDER_SNOW;
   }

}

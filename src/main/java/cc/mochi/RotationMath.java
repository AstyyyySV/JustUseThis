package cc.mochi;

import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

public final class RotationMath {
   public static Vec3d computeVec3d(float floatValue, float floatValue2) {
      float floatValue3 = (float)Math.toRadians((double)floatValue);
      float floatValue4 = (float)Math.toRadians((double)floatValue2);
      double doubleValue = -Math.sin((double)floatValue3) * Math.cos((double)floatValue4);
      double doubleValue2 = -Math.sin((double)floatValue4);
      double doubleValue3 = Math.cos((double)floatValue3) * Math.cos((double)floatValue4);
      return new Vec3d(doubleValue, doubleValue2, doubleValue3).normalize();
   }

   public static float computeFloat(float floatValue, float floatValue2) {
      return floatValue2 + MathHelper.wrapDegrees(floatValue - floatValue2);
   }

   public static float computeFloat2(double doubleValue) {
      float floatValue = (float)doubleValue * 0.6F + 0.2F;
      return floatValue * floatValue * floatValue * 1.2F;
   }

   public static float clamp(float floatValue) {
      return MathHelper.clamp(floatValue, ((-90.0F)), 90.0F);
   }

   public static float wrapDegrees(float floatValue, float floatValue2) {
      return MathHelper.wrapDegrees(floatValue2 - floatValue);
   }

   public static float[] computeFloatArray(double doubleValue, double doubleValue2, double doubleValue3, double doubleValue4, double doubleValue5, double doubleValue6, float floatValue) {
      double doubleValue7 = doubleValue4 - doubleValue;
      double doubleValue8 = doubleValue5 - doubleValue2;
      double doubleValue9 = doubleValue6 - doubleValue3;
      double doubleValue10 = Math.sqrt(doubleValue7 * doubleValue7 + doubleValue9 * doubleValue9);
      float floatValue2 = (float)Math.toDegrees(Math.atan2(doubleValue9, doubleValue7)) - 90.0F;
      float floatValue3 = (float)(-Math.toDegrees(Math.atan2(doubleValue8, doubleValue10)));
      return new float[]{computeFloat(floatValue2, floatValue), clamp(floatValue3)};
   }

   private RotationMath() {
   }

   public static double computeDouble(double doubleValue, double doubleValue2, boolean booleanValue) {
      return booleanValue ? (double)MathHelper.wrapDegrees((float)(doubleValue2 - doubleValue)) : doubleValue2 - doubleValue;
   }

   public static float[] computeFloatArrayForVec3d(Vec3d vec3d, Vec3d vec3d2, float floatValue) {
      return computeFloatArray(vec3d.x, vec3d.y, vec3d.z, vec3d2.x, vec3d2.y, vec3d2.z, floatValue);
   }
}

package cc.mochi;

import net.minecraft.util.math.MathHelper;

public record RotationLimit(float yaw, float pitch, float maxTurn) {
   public float[] computeFloatArray(float floatValue, float floatValue2) {
      float floatValue3 = MathHelper.wrapDegrees(floatValue - this.yaw);
      float floatValue4 = MathHelper.clamp(floatValue2, ((-90.0F)), 90.0F) - getPitch(this);
      float floatValue5 = (float)Math.sqrt((double)(floatValue3 * floatValue3 + floatValue4 * floatValue4));
      float floatValue6;
      if (floatValue5 > this.maxTurn) {
         floatValue6 = this.maxTurn / floatValue5;
      } else {
         floatValue6 = (1.0F);
      }

      float floatValue62 = floatValue6;
      float[] floatArray = new float[2];

      floatArray[0] = getYaw2(this) + floatValue3 * floatValue62;
      floatArray[1] = MathHelper.clamp(getPitch(this) + floatValue4 * floatValue62, ((-90.0F)), 90.0F);
      return floatArray;
   }

   public float getPitch5() {
      return getPitch(this);
   }

   public static RotationLimit createRotationLimit(float floatValue, float floatValue2) {
      return new RotationLimit(floatValue, floatValue2, Float.POSITIVE_INFINITY);
   }

   public float computeFloat(float floatValue, float floatValue2) {
      float floatValue3 = MathHelper.wrapDegrees(floatValue - this.yaw);

      float floatValue4 = MathHelper.clamp(floatValue2, ((-90.0F)), 90.0F) - getPitch(this);
      return (float)Math.sqrt((double)(floatValue3 * floatValue3 + floatValue4 * floatValue4));
   }

   public static float getPitch(RotationLimit rotationLimit) {
      return rotationLimit.pitch;
   }

   public float getMaxTurn() {
      return this.maxTurn;
   }

   public float getYaw() {
      return this.yaw;
   }

   public static float getYaw2(RotationLimit rotationLimit) {
      return rotationLimit.yaw;
   }

}

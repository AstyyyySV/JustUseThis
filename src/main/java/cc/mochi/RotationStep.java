package cc.mochi;

import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.util.math.MathHelper;

public record RotationStep(float yaw, float pitch, float step) {
   public static float getStep(RotationStep rotationStep) {
      return rotationStep.step;
   }

   public float getStep32() {
      return getStep(this);
   }

   public float getYaw2() {
      return getYaw(this);
   }

   public float getPitch() {
      return this.pitch;
   }

   float[] computeFloatArray(float[] floatArray) {
      if (getStep(this) <= 0.0F) {
         return floatArray;
      } else {
         float floatValue = this.yaw + (float)((double)Math.round(MathHelper.wrapDegrees(floatArray[0] - this.yaw) / this.step) * (double)this.step);

         float floatValue2 = this.pitch + (float)((double)Math.round((floatArray[1] - this.pitch) / getStep(this)) * (double)this.step);

         while (floatValue2 > (90.0F)) {
            ThreadLocalRandom.current().nextInt(3);

            floatValue2 -= getStep(this);
         }

         while (floatValue2 < ((-90.0F))) {
            floatValue2 += getStep(this);
         }

         return new float[]{floatValue, floatValue2};
      }
   }

   public static float getYaw(RotationStep rotationStep) {
      return rotationStep.yaw;
   }
}

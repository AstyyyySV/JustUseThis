package cc.mochi;

import net.minecraft.client.MinecraftClient;

public record RoundedBlurRegion(float x, float y, float width, float height, float radius, int framebufferWidth, int framebufferHeight) {
   private static boolean checkCondition(float... floatArray) {
      for (float floatValue : floatArray) {
         if (!Float.isFinite(floatValue)) {
            return false;
         }
      }

      return true;
   }

   public float getWidth() {
      return this.width;
   }

   public int getFramebufferWidth() {
      return this.framebufferWidth;
   }

   public static RoundedBlurRegion computeRoundedBlurRegion(float floatValue, float floatValue2, float floatValue3, float floatValue4, float floatValue5, float floatValue6, float floatValue7, float floatValue8) {
      MinecraftClient minecraftClient = MinecraftClient.getInstance();
      return minecraftClient != null && minecraftClient.getWindow() != null && minecraftClient.getFramebuffer() != null
         ? computeRoundedBlurRegion2(floatValue, floatValue2, floatValue3, floatValue4, floatValue5, floatValue6, floatValue7, floatValue8, UiViewport.getWidth(), UiViewport.getHeight(), minecraftClient.getFramebuffer().textureWidth, minecraftClient.getFramebuffer().textureHeight)
         : createRoundedBlurRegion(0, 0);
   }

   public boolean checkCondition2() {
      return this.width <= 0.0F || this.height <= 0.0F || this.framebufferWidth <= 0 || this.framebufferHeight <= 0;
   }

   public float getHeight() {
      return this.height;
   }

   public int getFramebufferHeight() {
      return this.framebufferHeight;
   }

   public float getY() {
      return this.y;
   }

   private static float max(float floatValue, float floatValue2, float floatValue3) {
      return Math.max(floatValue2, Math.min(floatValue3, floatValue));
   }

   public float getX() {
      return this.x;
   }

   public static RoundedBlurRegion computeRoundedBlurRegion2(
      float floatValue, float floatValue2, float floatValue3, float floatValue4, float floatValue5, float floatValue6, float floatValue7, float floatValue8, int intValue, int intValue2, int intValue3, int intValue4
   ) {
      if (checkCondition(floatValue, floatValue2, floatValue3, floatValue4, floatValue5, floatValue6, floatValue7, floatValue8)
         && !(floatValue3 <= 0.0F)
         && !(floatValue4 <= 0.0F)
         && !(floatValue8 <= 0.0F)
         && intValue > 0
         && intValue2 > 0
         && intValue3 > 0
         && intValue4 > 0) {
         float floatValue9 = floatValue6 + (floatValue - floatValue6) * floatValue8;
         float floatValue10 = floatValue7 + (floatValue2 - floatValue7) * floatValue8;
         float floatValue11 = floatValue3 * floatValue8;
         float floatValue12 = floatValue4 * floatValue8;
         float floatValue13 = (float)intValue3 / (float)intValue;
         float floatValue14 = (float)intValue4 / (float)intValue2;
         float floatValue15 = max(floatValue9 * floatValue13, 0.0F, (float)intValue3);
         float floatValue16 = max((floatValue9 + floatValue11) * floatValue13, 0.0F, (float)intValue3);
         float floatValue17 = max((float)intValue4 - (floatValue10 + floatValue12) * floatValue14, 0.0F, (float)intValue4);
         float floatValue18 = max((float)intValue4 - floatValue10 * floatValue14, 0.0F, (float)intValue4);
         float floatValue19 = Math.max(0.0F, floatValue16 - floatValue15);
         float floatValue20 = Math.max(0.0F, floatValue18 - floatValue17);
         float floatValue21 = Math.max(0.0F, floatValue5 * floatValue8 * Math.min(floatValue13, floatValue14));
         floatValue21 = Math.min(floatValue21, Math.min(floatValue19, floatValue20) * 0.5F);
         return new RoundedBlurRegion(floatValue15, floatValue17, floatValue19, floatValue20, floatValue21, intValue3, intValue4);
      } else {
         return createRoundedBlurRegion(intValue3, intValue4);
      }
   }

   private static RoundedBlurRegion createRoundedBlurRegion(int intValue, int intValue2) {
      return new RoundedBlurRegion(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, Math.max(0, intValue), Math.max(0, intValue2));
   }

   public float getRadius() {
      return this.radius;
   }
}

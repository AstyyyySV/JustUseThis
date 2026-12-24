package cc.mochi.utils.keybinding.simulation;

import net.minecraft.client.MinecraftClient;
import org.lwjgl.glfw.GLFW;

public final class CursorMovementSimulator {
   private long windowHandle;
   private int scaledWidth;

   private static final long PAUSE_RESET_NANOS = 250000000L;

   private final double[] cursorX = new double[1];
   private static final double MAX_FRAME_SECONDS = 0.05;
   private double velocityY;
   private int windowWidth;
   private long lastUpdateNanos;
   private double velocityX;

   private static final double FIRST_FRAME_SECONDS = 0.016666666666666666;
   private int windowHeight;

   private int scaledHeight;

   private final double[] cursorY = new double[1];

   private void setCursor(long longValue, double doubleValue, double doubleValue2) {
      GLFW.glfwSetCursorPos(longValue, doubleValue * (double)this.windowWidth / (double)this.scaledWidth, doubleValue2 * (double)this.windowHeight / (double)this.scaledHeight);
   }

   public boolean moveToScaled(int scaledWidth2, int scaledHeight2, double doubleValue, double doubleValue2, double doubleValue3, String string) {
      MinecraftClient minecraftClient = MinecraftClient.getInstance();
      if (minecraftClient != null && minecraftClient.getWindow() != null && scaledWidth2 > 0 && scaledHeight2 > 0 && Double.isFinite(doubleValue) && Double.isFinite(doubleValue2)) {
         long windowHandle2 = minecraftClient.getWindow().getHandle();
         if (windowHandle2 != 0L && GLFW.glfwGetWindowAttrib(windowHandle2, 131073) != 0) {
            int windowWidth2 = minecraftClient.getWindow().getWidth();
            int windowHeight2 = minecraftClient.getWindow().getHeight();
            if (windowWidth2 > 0 && windowHeight2 > 0) {
               if (this.windowHandle != windowHandle2
                  || this.scaledWidth != scaledWidth2
                  || this.scaledHeight != scaledHeight2
                  || this.windowWidth != windowWidth2
                  || this.windowHeight != windowHeight2) {
                  this.cancel();
                  this.windowHandle = windowHandle2;
                  this.scaledWidth = scaledWidth2;
                  this.scaledHeight = scaledHeight2;
                  this.windowWidth = windowWidth2;
                  this.windowHeight = windowHeight2;
               }

               doubleValue = Math.max(0.0, Math.min((double)scaledWidth2 - 1.0, doubleValue));
               doubleValue2 = Math.max(0.0, Math.min((double)scaledHeight2 - 1.0, doubleValue2));
               GLFW.glfwGetCursorPos(windowHandle2, this.cursorX, this.cursorY);
               double doubleValue4 = this.cursorX[0] * (double)scaledWidth2 / (double)windowWidth2;
               double doubleValue5 = this.cursorY[0] * (double)scaledHeight2 / (double)windowHeight2;
               double doubleValue6 = doubleValue - doubleValue4;
               double doubleValue7 = doubleValue2 - doubleValue5;
               double doubleValue8 = Math.max(0.5, (double)scaledWidth2 / (double)windowWidth2);
               double doubleValue9 = Math.max(0.5, (double)scaledHeight2 / (double)windowHeight2);
               if (Math.abs(doubleValue6) <= doubleValue8 && Math.abs(doubleValue7) <= doubleValue9) {
                  this.velocityX = 0.0;
                  this.velocityY = 0.0;
                  return true;
               } else if ("Instant".equalsIgnoreCase(string)) {
                  this.velocityX = 0.0;
                  this.velocityY = 0.0;
                  this.lastUpdateNanos = 0L;
                  this.setCursor(windowHandle2, doubleValue, doubleValue2);
                  return false;
               } else {
                  long lastUpdateNanos2 = System.nanoTime();
                  double doubleValue10 = this.lastUpdateNanos != 0L && lastUpdateNanos2 - this.lastUpdateNanos <= 250000000L
                     ? Math.min(0.05, (double)Math.max(0L, lastUpdateNanos2 - this.lastUpdateNanos) * 1.0E-9)
                     : 0.016666666666666666;
                  if (this.lastUpdateNanos != 0L && lastUpdateNanos2 - this.lastUpdateNanos > 250000000L) {
                     this.velocityX = 0.0;
                     this.velocityY = 0.0;
                  }

                  if (doubleValue10 < 0.001) {
                     return false;
                  } else {
                     this.lastUpdateNanos = lastUpdateNanos2;
                     double doubleValue11 = Double.isFinite(doubleValue3) ? Math.max(1.0, Math.min(100.0, doubleValue3)) : 18.0;
                     double doubleValue12 = Math.hypot(doubleValue6, doubleValue7);
                     double doubleValue13 = "Heuristic".equalsIgnoreCase(string) ? 1.0 + 0.45 * Math.max(0.0, Math.min(1.0, (doubleValue12 - 40.0) / 160.0)) : 1.0;
                     double doubleValue14 = (14.0 + 0.38 * doubleValue11) * doubleValue13;
                     double doubleValue15 = (1500.0 + 60.0 * doubleValue11) * doubleValue13;
                     double doubleValue16 = (60000.0 + 2000.0 * doubleValue11) * doubleValue13;
                     int intValue = Math.max(1, (int)Math.ceil(doubleValue10 / Math.min(0.008333333333333333, 0.25 / doubleValue14)));
                     double doubleValue17 = doubleValue10 / (double)intValue;
                     double doubleValue18 = doubleValue4;
                     double doubleValue19 = doubleValue5;

                     for (int intValue2 = 0; intValue2 < intValue; intValue2++) {
                        double doubleValue20 = doubleValue - doubleValue18;
                        double doubleValue21 = doubleValue2 - doubleValue19;
                        double doubleValue22 = doubleValue14 * doubleValue14 * doubleValue20 - 2.0 * doubleValue14 * this.velocityX;
                        double doubleValue23 = doubleValue14 * doubleValue14 * doubleValue21 - 2.0 * doubleValue14 * this.velocityY;
                        double doubleValue24 = Math.hypot(doubleValue22, doubleValue23);
                        if (doubleValue24 > doubleValue16) {
                           doubleValue22 *= doubleValue16 / doubleValue24;
                           doubleValue23 *= doubleValue16 / doubleValue24;
                        }

                        this.velocityX += doubleValue22 * doubleValue17;
                        this.velocityY += doubleValue23 * doubleValue17;
                        double doubleValue25 = Math.hypot(this.velocityX, this.velocityY);
                        if (doubleValue25 > doubleValue15) {
                           this.velocityX *= doubleValue15 / doubleValue25;
                           this.velocityY *= doubleValue15 / doubleValue25;
                        }

                        double doubleValue26 = doubleValue18 + this.velocityX * doubleValue17;
                        double doubleValue27 = doubleValue19 + this.velocityY * doubleValue17;
                        if (doubleValue20 > 0.0 && doubleValue26 > doubleValue || doubleValue20 < 0.0 && doubleValue26 < doubleValue) {
                           doubleValue26 = doubleValue;
                           this.velocityX = 0.0;
                        }

                        if (doubleValue21 > 0.0 && doubleValue27 > doubleValue2 || doubleValue21 < 0.0 && doubleValue27 < doubleValue2) {
                           doubleValue27 = doubleValue2;
                           this.velocityY = 0.0;
                        }

                        doubleValue18 = doubleValue26;
                        doubleValue19 = doubleValue27;
                     }

                     this.setCursor(windowHandle2, doubleValue18, doubleValue19);
                     return false;
                  }
               }
            } else {
               this.cancel();
               return false;
            }
         } else {
            this.cancel();
            return false;
         }
      } else {
         this.cancel();
         return false;
      }
   }

   public void cancel() {
      this.windowHandle = 0L;
      this.lastUpdateNanos = 0L;
      this.velocityX = 0.0;
      this.velocityY = 0.0;
   }
}

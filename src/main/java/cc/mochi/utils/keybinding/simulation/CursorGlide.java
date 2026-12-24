package cc.mochi.utils.keybinding.simulation;

import java.util.Random;
import net.minecraft.client.MinecraftClient;
import org.lwjgl.glfw.GLFW;

public final class CursorGlide {
   private static final double SPEED_EXPONENT = 0.6;

   private double startX;
   private final double[] readY;

   private double startY;

   private static final double MAX_BEND = 0.08;

   private static final double TARGET_WIDTH = 16.0;

   private static final double SECONDS_PER_BIT = 0.008;

   private double bendX;

   private int windowHeight;
   private final double[] readX;
   private final Random random = new Random();

   private double commandedY;

   private double endY;
   private int scaledHeight;

   private double endX;

   private double commandedX;

   private double seconds;

   private boolean active;

   private long startNanos;

   private static final double MIN_SECONDS = 0.012;

   private static final double MAX_SECONDS = 0.6;
   private int scaledWidth;
   private long windowHandle;
   private int windowWidth;
   private static final double SAME_TARGET = 0.5;

   private double requestX;

   private double requestY;

   private double bendY;

   public boolean glideTo(int scaledWidth2, int scaledHeight2, double requestX2, double requestY2, double doubleValue, double doubleValue2) {
      MinecraftClient minecraftClient = MinecraftClient.getInstance();
      if (minecraftClient != null && minecraftClient.getWindow() != null && scaledWidth2 > 0 && scaledHeight2 > 0 && Double.isFinite(requestX2) && Double.isFinite(requestY2)) {
         long windowHandle2 = minecraftClient.getWindow().getHandle();
         int windowWidth2 = minecraftClient.getWindow().getWidth();
         int windowHeight2 = minecraftClient.getWindow().getHeight();
         if (windowHandle2 != 0L && windowWidth2 > 0 && windowHeight2 > 0 && GLFW.glfwGetWindowAttrib(windowHandle2, 131073) != 0) {
            if (this.windowHandle != windowHandle2 || this.scaledWidth != scaledWidth2 || this.scaledHeight != scaledHeight2 || this.windowWidth != windowWidth2 || this.windowHeight != windowHeight2) {
               this.active = false;
               this.windowHandle = windowHandle2;
               this.scaledWidth = scaledWidth2;
               this.scaledHeight = scaledHeight2;
               this.windowWidth = windowWidth2;
               this.windowHeight = windowHeight2;
            }

            GLFW.glfwGetCursorPos(windowHandle2, this.readX, this.readY);
            double doubleValue3 = this.readX[0] * (double)scaledWidth2 / (double)windowWidth2;
            double doubleValue4 = this.readY[0] * (double)scaledHeight2 / (double)windowHeight2;
            double doubleValue5 = 2.0 * Math.max((double)scaledWidth2 / (double)windowWidth2, (double)scaledHeight2 / (double)windowHeight2);
            boolean booleanValue = !this.active || Math.abs(requestX2 - this.requestX) > 0.5 || Math.abs(requestY2 - this.requestY) > 0.5;
            boolean booleanValue2 = this.active && Math.hypot(doubleValue3 - this.commandedX, doubleValue4 - this.commandedY) > doubleValue5;
            if (booleanValue || booleanValue2) {
               this.plan(doubleValue3, doubleValue4, requestX2, requestY2, doubleValue, doubleValue2, booleanValue);
            }

            double doubleValue6 = Math.min(1.0, (double)(System.nanoTime() - this.startNanos) * 1.0E-9 / this.seconds);
            double doubleValue7 = minimumJerk(doubleValue6);
            double doubleValue8 = 1.0 - doubleValue7;
            double commandedX2 = doubleValue8 * doubleValue8 * this.startX + 2.0 * doubleValue8 * doubleValue7 * this.bendX + doubleValue7 * doubleValue7 * this.endX;
            double commandedY2 = doubleValue8 * doubleValue8 * this.startY + 2.0 * doubleValue8 * doubleValue7 * this.bendY + doubleValue7 * doubleValue7 * this.endY;
            commandedX2 = Math.max(0.0, Math.min((double)scaledWidth2 - 1.0, commandedX2));
            commandedY2 = Math.max(0.0, Math.min((double)scaledHeight2 - 1.0, commandedY2));
            this.commandedX = commandedX2;
            this.commandedY = commandedY2;
            GLFW.glfwSetCursorPos(windowHandle2, commandedX2 * (double)windowWidth2 / (double)scaledWidth2, commandedY2 * (double)windowHeight2 / (double)scaledHeight2);
            return doubleValue6 >= 1.0;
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
      this.active = false;
      this.windowHandle = 0L;
   }

   static double minimumJerk(double doubleValue) {
      double doubleValue2 = Math.max(0.0, Math.min(1.0, doubleValue));
      return doubleValue2 * doubleValue2 * doubleValue2 * (10.0 + doubleValue2 * (((-15.0)) + 6.0 * doubleValue2));
   }

   private void plan(double doubleValue, double doubleValue2, double requestX2, double requestY2, double doubleValue3, double doubleValue4, boolean booleanValue) {
      if (booleanValue) {
         double doubleValue5 = this.random.nextDouble() * Math.PI * 2.0;
         double doubleValue6 = Math.sqrt(this.random.nextDouble()) * Math.max(0.0, doubleValue4);
         this.endX = requestX2 + Math.cos(doubleValue5) * doubleValue6;
         this.endY = requestY2 + Math.sin(doubleValue5) * doubleValue6;
         this.requestX = requestX2;
         this.requestY = requestY2;
      }

      this.startX = doubleValue;
      this.startY = doubleValue2;
      double doubleValue7 = this.endX - doubleValue;
      double doubleValue8 = this.endY - doubleValue2;
      double doubleValue9 = Math.hypot(doubleValue7, doubleValue8);
      double doubleValue10 = (this.random.nextDouble() * 2.0 - 1.0) * 0.08 * doubleValue9;
      double doubleValue11 = doubleValue9 > 0.0 ? -doubleValue8 / doubleValue9 : 0.0;
      double doubleValue12 = doubleValue9 > 0.0 ? doubleValue7 / doubleValue9 : 0.0;
      this.bendX = (doubleValue + this.endX) / 2.0 + doubleValue11 * doubleValue10;
      this.bendY = (doubleValue2 + this.endY) / 2.0 + doubleValue12 * doubleValue10;
      this.seconds = durationSeconds(doubleValue9, doubleValue3);
      this.startNanos = System.nanoTime();
      this.commandedX = doubleValue;
      this.commandedY = doubleValue2;
      this.active = true;
   }

   public CursorGlide() {
      this.readX = new double[1];
      this.readY = new double[1];
   }

   static double durationSeconds(double doubleValue, double doubleValue2) {
      double doubleValue3 = Double.isFinite(doubleValue2) ? Math.max(1.0, Math.min(100.0, doubleValue2)) : 50.0;
      double doubleValue4 = 0.008 * Math.pow(100.0 / doubleValue3, 0.6);
      double doubleValue5 = 1.0 + Math.log(1.0 + Math.max(0.0, doubleValue) / 16.0) / Math.log(2.0);
      return Math.max(0.012, Math.min(0.6, doubleValue4 * doubleValue5));
   }
}

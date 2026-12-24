package cc.mochi.utils.combat;

import cc.mochi.utils.keybinding.simulation.CursorMovementSimulator;
import net.minecraft.client.MinecraftClient;
import org.lwjgl.glfw.GLFW;

public final class SystemInputSimulator {
   private static final CursorMovementSimulator LEGACY_CURSOR = new CursorMovementSimulator();

   public static boolean moveCursorToScaled(int scaledWidth, int scaledHeight, double doubleValue, double doubleValue2, double doubleValue3, String string) {
      return LEGACY_CURSOR.moveToScaled(scaledWidth, scaledHeight, doubleValue, doubleValue2, doubleValue3, string);
   }

   private static MinecraftClient getClient() {
      return MinecraftClient.getInstance();
   }

   public static double getScaledCursorX(int intValue) {
      MinecraftClient client = getClient();
      if (client != null && client.getWindow() != null && intValue > 0) {
         long handle = client.getWindow().getHandle();
         double[] doubleArray = new double[1];
         double[] doubleArray2 = new double[1];
         GLFW.glfwGetCursorPos(handle, doubleArray, doubleArray2);
         return doubleArray[0] * ((double)intValue / (double)Math.max(1, client.getWindow().getWidth()));
      } else {
         return 0.0;
      }
   }

   public static double getScaledCursorY(int intValue) {
      MinecraftClient client = getClient();
      if (client != null && client.getWindow() != null && intValue > 0) {
         long handle = client.getWindow().getHandle();
         double[] doubleArray = new double[1];
         double[] doubleArray2 = new double[1];
         GLFW.glfwGetCursorPos(handle, doubleArray, doubleArray2);
         return doubleArray2[0] * ((double)intValue / (double)Math.max(1, client.getWindow().getHeight()));
      } else {
         return 0.0;
      }
   }

   private SystemInputSimulator() {
   }
}

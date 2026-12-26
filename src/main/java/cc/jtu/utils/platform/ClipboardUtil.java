package cc.jtu.utils.platform;

import cc.jtu.JtuClient;
import net.minecraft.client.MinecraftClient;
import org.lwjgl.glfw.GLFW;

public final class ClipboardUtil {
   public static String paste() {
      long longValue = windowHandle();
      return longValue == 0L ? null : GLFW.glfwGetClipboardString(longValue);
   }

   private static long windowHandle() {
      MinecraftClient mc = JtuClient.mc;
      return mc != null && mc.getWindow() != null ? mc.getWindow().getHandle() : 0L;
   }

   private ClipboardUtil() {
   }

   public static void copy(String string) {
      long longValue = windowHandle();
      if (longValue != 0L && string != null) {
         GLFW.glfwSetClipboardString(longValue, string);
      }
   }
}

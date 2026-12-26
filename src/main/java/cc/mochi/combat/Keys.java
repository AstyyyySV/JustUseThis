package cc.mochi.combat;

import cc.mochi.mixin.KeyBindingAccessor;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;

/** What your fingers are doing, as opposed to what a module pressed. */
public final class Keys {
   private Keys() {}

   public static boolean held(KeyBinding binding) {
      InputUtil.Key key = ((KeyBindingAccessor) binding).getBoundKey();
      long window = MinecraftClient.getInstance().getWindow().getHandle();
      int code = key.getCode();
      if (code < 0) return false;
      return key.getCategory() == InputUtil.Type.MOUSE
            ? GLFW.glfwGetMouseButton(window, code) == GLFW.GLFW_PRESS
            : GLFW.glfwGetKey(window, code) == GLFW.GLFW_PRESS;
   }

   /** Gives a key back to the player. */
   public static void release(KeyBinding binding) {
      binding.setPressed(held(binding));
   }
}

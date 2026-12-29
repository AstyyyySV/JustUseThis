package cc.jtu;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.input.KeyInput;
import org.lwjgl.glfw.GLFW;

/** Every module and its key. Tap the key, then press the new one; Esc or tapping again clears it. */
public final class BindsScreen extends SheetScreen {
   private static final Scroll list = new Scroll();
   private static boolean boundOnly;
   private Module waiting;

   @Override
   String title() {
      return "Key binds";
   }

   @Override
   void body(float x, float y, float w, float h) {
      field("Search modules", x, y, 220);
      float used = chip("Bound only", x + 228, y, boundOnly, () -> boundOnly = !boundOnly);
      small("Tap a key, then press the new one", x + 240 + used, y + 12, FAINT);
      List<Module> shown = new ArrayList<>();
      String query = search.toLowerCase(Locale.ROOT);
      for (ModuleCategory category : categories()) {
         for (Module module : modules(category)) {
            if (boundOnly && module.getKeyCode() <= 0) continue;
            if (module.getName().toLowerCase(Locale.ROOT).contains(query)) shown.add(module);
         }
      }
      float top = y + 32, view = h - 32, cw = (w - 8) / 2;
      beginScroll(x, top, w, view, list);
      for (int i = 0; i < shown.size(); i++) {
         Module module = shown.get(i);
         float cx = x + i % 2 * (cw + 8), cy = top + i / 2 * 31 - list.offset;
         if (cy + 28 < top || cy > top + view) continue;
         row(cx, cy, cw);
         icon(moduleIcon(module), cx + 15, cy + 14, module.isEnabled() ? WHITE : FAINT);
         text(fit(module.getName(), cw - 130), cx + 29, cy + 14, WHITE);
         String key = waiting == module ? "press.." : name(module.getKeyCode());
         float kw = textWidth(key) + 18;
         round(cx + cw - kw - 6, cy + 4, kw, 20, 10, waiting == module ? accent() : FIELD);
         text(key, cx + cw - kw + 3, cy + 14, waiting == module ? onAccent() : module.getKeyCode() > 0 ? WHITE : FAINT);
         KeybindSetting bind = module.getKeybind();
         if (bind != null && bind.allowsHoldMode()) {
            String mode = bind.isHoldMode() ? "Hold" : "Toggle";
            float mw = textWidth(mode) + 14;
            round(cx + cw - kw - mw - 10, cy + 4, mw, 20, 10, 0xFF0E0E12);
            text(mode, cx + cw - kw - mw - 3, cy + 14, MUTED);
            hit(cx + cw - kw - mw - 10, cy, mw, 28, bind::toggleHoldMode);
         }
         hit(cx + cw - kw - 8, cy, kw + 8, 28, () -> {
            if (waiting == module) {
               module.setKeyCode(-1);
               waiting = null;
            } else {
               waiting = module;
            }
         });
      }
      endScroll();
      list.clamp((shown.size() + 1) / 2 * 31, view);
   }

   static String name(int code) {
      if (code <= 0) return "None";
      if (code == GLFW.GLFW_KEY_RIGHT_SHIFT) return "RShift";
      if (code == GLFW.GLFW_KEY_LEFT_SHIFT) return "LShift";
      String name = GLFW.glfwGetKeyName(code, 0);
      return name != null ? name.toUpperCase(Locale.ROOT) : "Key " + code;
   }

   @Override
   public boolean keyPressed(KeyInput input) {
      if (waiting == null) return super.keyPressed(input);
      int key = input.key();
      boolean clear = key == GLFW.GLFW_KEY_ESCAPE || key == GLFW.GLFW_KEY_BACKSPACE || key == GLFW.GLFW_KEY_DELETE;
      // The menu keeps a key, or there would be no way back in.
      if (!clear || !(waiting instanceof ClickGuiModule)) waiting.setKeyCode(clear ? -1 : key);
      waiting = null;
      return true;
   }
}

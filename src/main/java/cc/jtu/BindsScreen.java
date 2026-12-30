package cc.jtu;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.client.input.KeyInput;
import org.lwjgl.glfw.GLFW;

/** An on-screen keyboard showing what every key does. */
public final class BindsScreen extends RailScreen {
   private static final Scroll list = new Scroll();
   private static boolean full;
   private Module waiting;
   private int looked = -1;
   private boolean clearing;

   private record Key(String cap, int code, float width) {}

   private static Key k(String cap, int code) {
      return new Key(cap, code, 1);
   }

   private static Key k(String cap, int code, float width) {
      return new Key(cap, code, width);
   }

   private static final Key[][] ROWS = {
      {k("Esc", 256), k("1", 49), k("2", 50), k("3", 51), k("4", 52), k("5", 53), k("6", 54), k("7", 55), k("8", 56), k("9", 57),
            k("0", 48), k("-", 45), k("=", 61), k("Back", 259, 1.6F)},
      {k("Tab", 258, 1.4F), k("Q", 81), k("W", 87), k("E", 69), k("R", 82), k("T", 84), k("Y", 89), k("U", 85), k("I", 73),
            k("O", 79), k("P", 80), k("[", 91), k("]", 93), k("\\", 92, 1.2F)},
      {k("Caps", 280, 1.7F), k("A", 65), k("S", 83), k("D", 68), k("F", 70), k("G", 71), k("H", 72), k("J", 74), k("K", 75),
            k("L", 76), k(";", 59), k("'", 39), k("Enter", 257, 2)},
      {k("LShift", 340, 2.2F), k("Z", 90), k("X", 88), k("C", 67), k("V", 86), k("B", 66), k("N", 78), k("M", 77), k(",", 44),
            k(".", 46), k("/", 47), k("RShift", 344, 2.4F)},
      {k("Ctrl", 341, 1.5F), k("Win", 343, 1.2F), k("Alt", 342, 1.2F), k("Space", 32, 6.3F), k("Alt", 346, 1.2F),
            k("Fn", -2, 1.2F), k("Ctrl", 345, 1.5F)}};

   /** The extra row of the full keyboard. */
   private static final Key[] EXTRA = {
      k("F1", 290), k("F2", 291), k("F3", 292), k("F4", 293), k("F5", 294), k("F6", 295), k("F7", 296), k("F8", 297),
      k("F9", 298), k("F10", 299), k("F11", 300), k("F12", 301), k("Ins", 260), k("Del", 261), k("Up", 265), k("Dn", 264),
      k("Left", 263), k("Right", 262)};

   @Override
   String page() {
      return "Binds";
   }

   private static List<Module> all() {
      List<Module> modules = new ArrayList<>();
      for (ModuleCategory category : categories()) modules.addAll(modules(category));
      return modules;
   }

   private static String title(Module module) {
      return module instanceof ClickGuiModule ? "Open menu" : module.getName();
   }

   @Override
   void body() {
      heading("Key binds", waiting != null ? "Press a key for " + title(waiting) + ", or tap it below"
            : "Tap a key to see it, tap an action to bind it");
      input(81, 62, 200, 0xf002, "Find an action");
      button(600, 63, 80, 24, clearing ? "Sure?" : "Clear all", 0xe00b, 0, () -> {
         if (clearing) {
            for (Module module : all()) if (!(module instanceof ClickGuiModule)) module.setKeyCode(-1);
         }
         clearing = !clearing;
      });
      button(686, 63, 88, 24, full ? "Full · 60%" : "60% · Full", 0xf11c, 0, () -> full = !full);

      List<Module> modules = all();
      Map<Integer, List<Module>> bound = new LinkedHashMap<>();
      for (Module module : modules) {
         if (module.getKeyCode() > 0) bound.computeIfAbsent(module.getKeyCode(), code -> new ArrayList<>()).add(module);
      }

      float step = full ? 28 : 34, high = full ? 25 : 30, y = 97;
      if (full) {
         row(EXTRA, y, high, bound);
         y += step;
      }
      for (Key[] keys : ROWS) {
         row(keys, y, high, bound);
         y += step;
      }

      List<Module> shown = new ArrayList<>();
      String query = search.toLowerCase(Locale.ROOT);
      String heading;
      if (!query.isEmpty()) {
         for (Module module : modules) if (title(module).toLowerCase(Locale.ROOT).contains(query)) shown.add(module);
         heading = "F O U N D  ·  " + shown.size();
      } else if (looked > 0) {
         shown.addAll(bound.getOrDefault(looked, List.of()));
         heading = "O N   " + BindsScreen.name(looked).toUpperCase(Locale.ROOT) + "  ·  " + shown.size();
      } else {
         bound.values().forEach(shown::addAll);
         heading = "B O U N D  ·  " + shown.size();
      }
      label(heading, 82, 273, 7, 0xFF6C6C74);

      beginScroll(81, 286, 693, 58, list);
      for (int i = 0; i < shown.size(); i++) {
         Module module = shown.get(i);
         float x = 81 + i % 3 * 233, row = 287 + i / 3 * 28 - list.offset;
         if (row + 23 < 286 || row > 344) continue;
         box(x, row, 225, 23, 8, over(x, row, 225, 23) ? 0xFF1A1A20 : 0xFF131317, waiting == module ? 0xFFF4F4F2 : 0xFF1F1F25);
         label(cut(title(module), 160, 8.5F), x + 10, row + 5.5F, 8.5F, WHITE);
         String key = waiting == module ? "press.." : BindsScreen.name(module.getKeyCode());
         float w = Math.max(46, labelWidth(key, 8) + 12);
         round(x + 219 - w, row + 3, w, 17, 5, waiting == module ? accent() : 0xFF24242C);
         label(key, x + 219 - w / 2 - labelWidth(key, 8) / 2, row + 6, 8, waiting == module ? onAccent() : WHITE);
         hit(x, row, 225, 23, () -> {
            // A second tap clears the key, for touch screens.
            if (waiting == module) {
               if (!(module instanceof ClickGuiModule)) module.setKeyCode(-1);
               waiting = null;
            } else {
               waiting = module;
            }
         });
         KeybindSetting keybind = module.getKeybind();
         if (keybind != null && keybind.allowsHoldMode()) {
            String mode = keybind.isHoldMode() ? "Hold" : "Toggle";
            float mw = labelWidth(mode, 6.5F) + 10;
            label(mode, x + 219 - w - mw + 2, row + 7, 6.5F, FAINT);
            hit(x + 219 - w - mw - 3, row, mw + 3, 23, keybind::toggleHoldMode);
         }
      }
      if (shown.isEmpty()) label("Nothing bound here yet: find an action above", 83, 291, 8, FAINT);
      endScroll();
      list.clamp((shown.size() + 2) / 3 * 28, 56);
   }

   private void row(Key[] keys, float y, float h, Map<Integer, List<Module>> bound) {
      float total = 0;
      for (Key key : keys) total += key.width;
      float unit = (693 - (keys.length - 1) * 4) / total, x = 81;
      for (Key key : keys) {
         float w = unit * key.width;
         List<Module> on = bound.get(key.code);
         boolean lit = on != null;
         round(x, y, w, h, 8, lit ? 0xFFB9B9B4 : 0xFF0A0A0C);
         round(x, y, w, h - 2, 8, lit ? accent() : looked == key.code || over(x, y, w, h) ? 0xFF22222A : 0xFF17171C);
         int ink = lit ? onAccent() : 0xFF90909A;
         float size = keys == EXTRA ? 7.5F : 8.5F;
         label(key.cap, x + w / 2 - labelWidth(key.cap, size) / 2, y + (lit ? 3 : h / 2 - 7), size, ink);
         if (lit) {
            String word = on.size() > 1 ? on.size() + " actions" : title(on.get(0)).replace("Open menu", "Menu")
                  .replace("Trigger Bot", "Trigger").replace("Auto ", "");
            word = cut(word, w - 3, 6.5F);
            label(word, x + w / 2 - labelWidth(word, 6.5F) / 2, y + h - 15, 6.5F, lit ? MenuTheme.tint(ink) : ink);
         }
         if (key.code > 0) {
            hit(x, y, w, h, () -> {
               if (waiting != null) {
                  waiting.setKeyCode(key.code);
                  waiting = null;
               } else {
                  looked = looked == key.code ? -1 : key.code;
                  list.offset = 0;
               }
            });
         }
         x += w + 4;
      }
   }

   static String name(int code) {
      if (code <= 0) return "None";
      if (code == GLFW.GLFW_KEY_RIGHT_SHIFT) return "RShift";
      if (code == GLFW.GLFW_KEY_LEFT_SHIFT) return "LShift";
      for (Key[] keys : ROWS) for (Key key : keys) if (key.code == code) return key.cap;
      for (Key key : EXTRA) if (key.code == code) return key.cap;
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

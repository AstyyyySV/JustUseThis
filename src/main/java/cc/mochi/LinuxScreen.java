package cc.mochi;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.CharInput;
import net.minecraft.client.input.KeyInput;
import net.minecraft.text.Text;

/**
 * A small Linux desktop: a top panel, a dock with one launcher per category, and draggable windows. Module windows list
 * what is in a category; a module opens its own config window. Works with mouse and touch.
 */
public final class LinuxScreen extends Screen {
   private static final MinecraftClient MC = MinecraftClient.getInstance();
   private static final int BAR = 14, DOCK = 24, TITLE = 15, ROW = 14;
   private static final int TEXT = 0xFFE8E8E8, DIM = 0xFF8C8C8C, GREEN = 0xFF8AE234, ORANGE = 0xFFE95420;

   private static final class Window {
      final ModuleCategory category;
      final Module module;
      int x, y, w, h, scroll;

      Window(ModuleCategory category, Module module, int x, int y, int w, int h) {
         this.category = category;
         this.module = module;
         this.x = x;
         this.y = y;
         this.w = w;
         this.h = h;
      }

      String title() {
         return module != null ? "nano ~/.config/" + module.getName().toLowerCase(Locale.ROOT).replace(' ', '-')
               : "~/" + category.getName().toLowerCase(Locale.ROOT);
      }
   }

   private record Row(Module module, Setting setting, int part) {}

   private static final List<Window> windows = new ArrayList<>();
   private static final Set<Setting> openColors = new LinkedHashSet<>();

   private Window dragged;
   private Window pressedWindow;
   private Row pressed;
   private double lastX, lastY, pressX, pressY;
   private boolean moved, sliding;
   private Setting listening;
   private StringSetting editing;
   private boolean canCloseWithKey;

   public LinuxScreen() {
      super(Text.literal("JustUseThis"));
   }

   @Override
   public boolean shouldPause() {
      return false;
   }

   @Override
   public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {
      // The game is the wallpaper.
   }

   private float scale() {
      return Math.min(ClickGuiModule.menuScaleSetting.floatValue(), Math.min(width / 320.0F, height / 200.0F));
   }

   private int screenW() {
      return (int) (width / scale());
   }

   private int screenH() {
      return (int) (height / scale());
   }

   // ---- Content -----------------------------------------------------------------------------

   private List<Row> rows(Window window) {
      List<Row> rows = new ArrayList<>();
      if (window.module == null) {
         for (Object module : MochiClient.INSTANCE.getModuleManager().getModulesByCategory(window.category)) {
            rows.add(new Row((Module) module, null, 0));
         }
         return rows;
      }
      rows.add(new Row(window.module, null, 0));
      for (Object object : window.module.getSettings()) {
         Setting setting = (Setting) object;
         if (setting.getVisibility() != null && !Boolean.TRUE.equals(setting.getVisibility().get())) continue;
         if (setting instanceof DoubleRangeSetting) {
            rows.add(new Row(window.module, setting, 1));
            rows.add(new Row(window.module, setting, 2));
         } else {
            rows.add(new Row(window.module, setting, 0));
            if (setting instanceof ColorSetting && openColors.contains(setting)) {
               for (int i = 1; i <= 3; i++) rows.add(new Row(window.module, setting, i));
            }
         }
      }
      return rows;
   }

   private int height(Window window, int rows) {
      return Math.min(window.h, TITLE + rows * ROW + 4);
   }

   private static boolean slider(Row row) {
      return row.setting instanceof DoubleSetting || row.setting instanceof DecimalSetting
            || row.setting instanceof DoubleRangeSetting || row.setting instanceof ColorSetting && row.part > 0;
   }

   private static double[] limits(Row row) {
      if (row.setting instanceof DoubleSetting s) return new double[] {s.getMinimum(), s.getMaximum(), s.getValue()};
      if (row.setting instanceof DecimalSetting s) return new double[] {s.getMinimum(), s.getMaximum(), s.getValue()};
      if (row.setting instanceof DoubleRangeSetting s) {
         return new double[] {DoubleRangeSetting.getMinimum(s), s.getMaximum(),
               row.part == 1 ? DoubleRangeSetting.getLowerValue(s) : DoubleRangeSetting.getUpperValue(s)};
      }
      ColorSetting color = (ColorSetting) row.setting;
      return new double[] {0, 255, row.part == 1 ? color.getRed() : row.part == 2 ? color.getGreen() : color.getBlue()};
   }

   private void slide(Window window, Row row, double x) {
      double[] range = limits(row);
      double part = Math.max(0.0, Math.min(1.0, (x - window.x - 6) / (window.w - 12)));
      double value = range[0] + (range[1] - range[0]) * part;
      if (row.setting instanceof DoubleSetting s) {
         s.setValue(value);
      } else if (row.setting instanceof DecimalSetting s) {
         s.setValue(value);
      } else if (row.setting instanceof DoubleRangeSetting s) {
         double low = DoubleRangeSetting.getLowerValue(s), high = DoubleRangeSetting.getUpperValue(s);
         if (row.part == 1) s.setRange(Math.min(value, high), high);
         else s.setRange(low, Math.max(value, low));
      } else if (row.setting instanceof ColorSetting c) {
         int[] rgb = {c.getRed(), c.getGreen(), c.getBlue()};
         rgb[row.part - 1] = (int) Math.round(value);
         c.setRgba(rgb[0], rgb[1], rgb[2], c.getAlpha());
      }
   }

   // ---- Drawing -----------------------------------------------------------------------------

   @Override
   public void render(DrawContext context, int mouseX, int mouseY, float delta) {
      float s = scale();
      int sw = screenW(), sh = screenH(), mx = (int) (mouseX / s), my = (int) (mouseY / s);
      if (windows.isEmpty()) toggle(ModuleCategory.COMBAT);
      context.getMatrices().pushMatrix();
      context.getMatrices().scale(s, s);

      context.fill(0, 0, sw, BAR, 0xF0141414);
      context.drawText(textRenderer, "Activities", 5, 3, TEXT, false);
      String clock = java.time.LocalTime.now().format(java.time.format.DateTimeFormatter.ofPattern("HH:mm"));
      context.drawText(textRenderer, clock, (sw - textRenderer.getWidth(clock)) / 2, 3, TEXT, false);
      String user = "user@justusethis  [x]";
      context.drawText(textRenderer, user, sw - textRenderer.getWidth(user) - 5, 3, DIM, false);

      ModuleCategory[] categories = ModuleCategory.values();
      int step = Math.min(DOCK, (sh - BAR - 4) / categories.length);
      context.fill(0, BAR, DOCK, sh, 0xD0202020);
      for (int i = 0; i < categories.length; i++) {
         int top = BAR + 2 + i * step;
         boolean open = window(categories[i]) != null;
         boolean hover = mx < DOCK && my >= top && my < top + step;
         if (hover) context.fill(2, top, DOCK - 2, top + step - 1, 0x40FFFFFF);
         if (open) context.fill(0, top + step / 2 - 2, 2, top + step / 2 + 2, ORANGE);
         context.fill(5, top + 2, DOCK - 5, top + step - 3, open ? 0xFF3A0A2A : 0xFF333333);
         String letters = categories[i].getName().substring(0, 2);
         context.drawText(textRenderer, letters, (DOCK - textRenderer.getWidth(letters)) / 2, top + step / 2 - 4, TEXT, false);
         if (hover) context.drawText(textRenderer, categories[i].getName(), DOCK + 4, top + step / 2 - 4, TEXT, true);
      }

      for (Window window : windows) draw(context, window);
      context.getMatrices().popMatrix();
   }

   private void draw(DrawContext context, Window window) {
      List<Row> rows = rows(window);
      int h = height(window, rows.size());
      window.x = Math.max(DOCK, Math.min(screenW() - window.w, window.x));
      window.y = Math.max(BAR, Math.min(screenH() - TITLE, window.y));
      window.scroll = Math.max(0, Math.min(window.scroll, rows.size() * ROW + TITLE + 4 - h));
      int x = window.x, y = window.y, w = window.w;
      boolean focused = windows.get(windows.size() - 1) == window;
      context.fill(x - 1, y - 1, x + w + 1, y + h + 1, focused ? 0xFF5E5E5E : 0xFF3A3A3A);
      context.fill(x, y, x + w, y + TITLE, focused ? 0xFF303030 : 0xFF242424);
      context.fill(x, y + TITLE, x + w, y + h, 0xF0300A24);
      context.drawText(textRenderer, fit(window.title(), w - 34), x + 5, y + 4, TEXT, false);
      context.fill(x + w - 13, y + 3, x + w - 4, y + 12, ORANGE);
      context.drawText(textRenderer, "x", x + w - 11, y + 3, 0xFFFFFFFF, false);
      context.fill(x + w - 25, y + 3, x + w - 16, y + 12, 0xFF555555);
      context.drawText(textRenderer, "_", x + w - 23, y + 1, 0xFFFFFFFF, false);

      float s = scale();
      context.enableScissor(x, y + TITLE, x + w, y + h);
      int top = y + TITLE + 2 - window.scroll;
      for (Row row : rows) {
         if (top + ROW > y + TITLE && top < y + h) drawRow(context, window, row, x, top, w);
         top += ROW;
      }
      context.disableScissor();
   }

   private void drawRow(DrawContext context, Window window, Row row, int x, int y, int w) {
      int text = y + 3, right = x + w - 6;
      if (row.setting == null) {
         boolean on = row.module.isEnabled();
         context.drawText(textRenderer, on ? "[x]" : "[ ]", x + 5, text, on ? GREEN : DIM, false);
         context.drawText(textRenderer, fit(row.module.getName(), w - 48), x + 26, text, on ? TEXT : 0xFFBBBBBB, false);
         if (window.module == null) context.drawText(textRenderer, ">_", right - 10, text, ORANGE, false);
         return;
      }
      Setting setting = row.setting;
      String name = setting.getName();
      if (slider(row)) {
         double[] range = limits(row);
         double part = range[1] > range[0] ? Math.max(0, Math.min(1, (range[2] - range[0]) / (range[1] - range[0]))) : 0;
         context.fill(x + 6, y + ROW - 2, right, y + ROW - 1, 0xFF5A2A4A);
         context.fill(x + 6, y + ROW - 2, x + 6 + (int) ((w - 12) * part), y + ROW - 1, ORANGE);
         String label = setting instanceof ColorSetting ? new String[] {"  red", "  green", "  blue"}[row.part - 1]
               : setting instanceof DoubleRangeSetting ? name + (row.part == 1 ? " min" : " max") : name;
         String value = range[2] == Math.rint(range[2]) ? String.valueOf((long) range[2]) : String.format(Locale.ROOT, "%.2f", range[2]);
         context.drawText(textRenderer, value, right - textRenderer.getWidth(value), text - 1, GREEN, false);
         context.drawText(textRenderer, fit(label, w - 20 - textRenderer.getWidth(value)), x + 6, text - 1, TEXT, false);
         return;
      }
      String value;
      if (setting instanceof BooleanSetting b) value = b.isOn() ? "yes" : "no";
      else if (setting instanceof ChoiceSetting c) value = c.getSelected();
      else if (setting instanceof KeybindSetting k) value = listening == setting ? "..." : key(k.getKeyCode());
      else if (setting instanceof HotbarSlotSetting slot) value = "slot " + slot.getSlot();
      else if (setting instanceof StringSetting string) value = string.getValue3() + (editing == setting ? "_" : "");
      else if (setting instanceof ColorSetting color) value = String.format("#%06X", color.getRgb() & 0xFFFFFF);
      else value = "compact menu";
      value = fit(value, w / 2);
      int color = setting instanceof ColorSetting c ? 0xFF000000 | c.getRgb() : GREEN;
      context.drawText(textRenderer, value, right - textRenderer.getWidth(value), text, color, false);
      context.drawText(textRenderer, fit(name, w - 18 - textRenderer.getWidth(value)), x + 6, text, TEXT, false);
   }

   private String fit(String text, int width) {
      return textRenderer.getWidth(text) <= width ? text : textRenderer.trimToWidth(text, Math.max(0, width - 6)) + "..";
   }

   private static String key(int code) {
      if (code <= 0) return "none";
      if (code == 344) return "RSHIFT";
      String name = org.lwjgl.glfw.GLFW.glfwGetKeyName(code, 0);
      return name != null ? name.toUpperCase(Locale.ROOT) : "key " + code;
   }

   // ---- Windows -----------------------------------------------------------------------------

   private static Window window(ModuleCategory category) {
      for (Window window : windows) {
         if (window.module == null && window.category == category) return window;
      }
      return null;
   }

   private void toggle(ModuleCategory category) {
      Window open = window(category);
      if (open != null) {
         windows.remove(open);
         return;
      }
      int count = windows.size();
      windows.add(new Window(category, null, DOCK + 8 + count * 14, BAR + 6 + count * 10, 130,
            Math.min(screenH() - BAR - 12, 210)));
   }

   private void configure(Module module, Window from) {
      windows.removeIf(window -> window.module == module);
      int x = from.x + from.w + 6;
      if (x + 170 > screenW()) x = screenW() - 170;
      windows.add(new Window(null, module, x, from.y, 170, Math.min(screenH() - BAR - 12, 220)));
   }

   private Window at(double x, double y) {
      for (int i = windows.size() - 1; i >= 0; i--) {
         Window window = windows.get(i);
         if (x >= window.x && x < window.x + window.w && y >= window.y && y < window.y + height(window, rows(window).size())) {
            return window;
         }
      }
      return null;
   }

   // ---- Input -------------------------------------------------------------------------------

   @Override
   public boolean mouseClicked(Click click, boolean doubled) {
      double x = click.x() / scale(), y = click.y() / scale();
      pressed = null;
      pressedWindow = dragged = null;
      moved = sliding = false;
      editing = null;
      pressX = lastX = x;
      pressY = lastY = y;
      if (y < BAR) {
         if (x > screenW() - 20) close();
         else if (x < 60) windows.clear();
         return true;
      }
      Window window = at(x, y);
      if (window == null) {
         if (x < DOCK) {
            ModuleCategory[] categories = ModuleCategory.values();
            int index = (int) ((y - BAR - 2) / Math.min(DOCK, (screenH() - BAR - 4) / categories.length));
            if (index >= 0 && index < categories.length) toggle(categories[index]);
         }
         return true;
      }
      windows.remove(window);
      windows.add(window);
      if (y < window.y + TITLE) {
         if (x >= window.x + window.w - 26) windows.remove(window);
         else dragged = window;
         return true;
      }
      pressedWindow = window;
      int index = (int) ((y - window.y - TITLE - 2 + window.scroll) / ROW);
      List<Row> rows = rows(window);
      if (index >= 0 && index < rows.size()) pressed = rows.get(index);
      if (pressed != null && click.button() == 1) {
         if (pressed.setting == null) configure(pressed.module, window);
         else if (pressed.setting instanceof KeybindSetting keybind) keybind.toggleHoldMode();
         else pressed.setting.reset();
         pressed = null;
      }
      return true;
   }

   @Override
   public boolean mouseDragged(Click click, double offsetX, double offsetY) {
      double x = click.x() / scale(), y = click.y() / scale();
      if (dragged != null) {
         dragged.x += (int) Math.round(x - lastX);
         dragged.y += (int) Math.round(y - lastY);
      } else if (pressedWindow != null) {
         double dx = Math.abs(x - pressX), dy = Math.abs(y - pressY);
         if (!moved && !sliding) {
            if (pressed != null && slider(pressed) && dx > 3 && dx >= dy) sliding = true;
            else if (dy > 4) moved = true;
         }
         if (sliding) slide(pressedWindow, pressed, x);
         else if (moved) pressedWindow.scroll += (int) Math.round(lastY - y);
      }
      lastX = x;
      lastY = y;
      return true;
   }

   @Override
   public boolean mouseReleased(Click click) {
      Row row = pressed;
      Window window = pressedWindow;
      boolean drag = moved || sliding;
      pressed = null;
      pressedWindow = dragged = null;
      if (row == null || window == null || drag) return true;
      double x = click.x() / scale();
      if (row.setting == null) {
         if (window.module == null && x >= window.x + window.w - 22) configure(row.module, window);
         else row.module.toggle();
      } else if (slider(row)) {
         slide(window, row, x);
      } else if (row.setting instanceof BooleanSetting b) {
         b.toggle();
      } else if (row.setting instanceof ChoiceSetting c) {
         c.cycle();
      } else if (row.setting instanceof HotbarSlotSetting slot) {
         slot.setSlot(slot.getSlot() % 9 + 1);
      } else if (row.setting instanceof ColorSetting) {
         if (!openColors.remove(row.setting)) openColors.add(row.setting);
      } else if (row.setting instanceof KeybindSetting keybind) {
         // A second tap clears the key, for touch screens.
         if (listening == keybind) {
            keybind.setKeyCode(-1);
            listening = null;
         } else {
            listening = keybind;
         }
      } else if (row.setting instanceof StringSetting string) {
         editing = string;
      } else {
         MC.setScreen(new MenuScreen());
      }
      return true;
   }

   @Override
   public boolean mouseScrolled(double mouseX, double mouseY, double horizontal, double vertical) {
      Window window = at(mouseX / scale(), mouseY / scale());
      if (window != null) window.scroll -= (int) (vertical * 18);
      return true;
   }

   @Override
   public boolean keyPressed(KeyInput input) {
      int key = input.key();
      if (listening instanceof KeybindSetting keybind) {
         keybind.setKeyCode(key == 256 || key == 259 || key == 261 ? -1 : key);
         listening = null;
         return true;
      }
      if (editing != null) {
         if (key == 256 || key == 257) editing = null;
         else if (key == 259 && !editing.getValue3().isEmpty()) {
            editing.setValue(editing.getValue3().substring(0, editing.getValue3().length() - 1));
         }
         return true;
      }
      if (key == 256 || key == ClickGuiModule.menuKey() && canCloseWithKey) {
         close();
         return true;
      }
      return false;
   }

   @Override
   public boolean keyReleased(KeyInput input) {
      if (input.key() != ClickGuiModule.menuKey()) return false;
      canCloseWithKey = true;
      return true;
   }

   @Override
   public boolean charTyped(CharInput input) {
      if (editing == null || input.codepoint() < 32) return false;
      editing.setValue(editing.getValue3() + (char) input.codepoint());
      return true;
   }

   @Override
   public void removed() {
      listening = null;
      // The same save the other menu does on close.
      if (MochiClient.INSTANCE != null) MochiClientAccess.getINSTANCE().getProfileManager().updateState3("default", true);
      super.removed();
   }
}

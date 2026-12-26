package cc.jtu;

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
 * The menu as a Linux file manager: categories are folders, modules are files and a module's settings are what is
 * inside it. Back and forward, a path bar, a places sidebar, search, grid or list view. Works with mouse and touch.
 */
public final class FilesScreen extends Screen {
   private static final MinecraftClient MC = MinecraftClient.getInstance();
   private static final int HEAD = 24, SIDE = 84, STATUS = 13, ROW = 18, TILE_W = 74, TILE_H = 62;
   private static final int WINDOW = 0xFF1E1E1E, BAR = 0xFF303030, SIDEBAR = 0xFF282828, HOVER = 0xFF383838,
         TEXT = 0xFFEEEEEE, DIM = 0xFF9A9A9A, BLUE = 0xFF3584E4, ORANGE = 0xFFE95420, GREEN = 0xFF26A269;

   /** Where the window is: home, a category folder, the running modules, or inside a module. */
   private record Place(ModuleCategory category, Module module, boolean running) {
      static final Place HOME = new Place(null, null, false);
   }

   private record Row(Setting setting, int part) {}

   /** Something clickable drawn this frame. */
   private record Hit(int x, int y, int w, int h, Runnable action, Runnable secondary) {}

   private static final List<Place> history = new ArrayList<>(List.of(Place.HOME));
   private static int historyAt;
   private static boolean listView;
   private static final Set<Setting> openColors = new LinkedHashSet<>();

   private final List<Hit> hits = new ArrayList<>();
   private String search = "";
   private boolean searching;
   private int scroll;
   private int maxScroll;
   private Row pressedRow;
   private double pressX, pressY, lastY;
   private boolean dragging, sliding;
   private KeybindSetting listening;
   private StringSetting editing;
   private boolean canCloseWithKey;
   private String hint = "";

   public FilesScreen() {
      super(Text.literal("JustUseThis"));
   }

   @Override
   public boolean shouldPause() {
      return false;
   }

   @Override
   public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {
      context.fill(0, 0, width, height, 0x60000000);
   }

   private float scale() {
      return Math.min(ClickGuiModule.floatValue5(), Math.min(width / 360.0F, height / 210.0F));
   }

   private int winW() {
      return Math.min(520, (int) (width / scale()) - 12);
   }

   private int winH() {
      return Math.min(300, (int) (height / scale()) - 12);
   }

   private int winX() {
      return ((int) (width / scale()) - winW()) / 2;
   }

   private int winY() {
      return ((int) (height / scale()) - winH()) / 2;
   }

   // ---- Navigation --------------------------------------------------------------------------

   private static Place place() {
      return history.get(historyAt);
   }

   private void open(Place next) {
      search = "";
      searching = false;
      if (next.equals(place())) return;
      while (history.size() > historyAt + 1) history.remove(history.size() - 1);
      history.add(next);
      historyAt++;
      scroll = 0;
   }

   private void go(int step) {
      int next = historyAt + step;
      if (next < 0 || next >= history.size()) return;
      historyAt = next;
      search = "";
      scroll = 0;
   }

   private static List<Module> modules(ModuleCategory category) {
      List<Module> list = new ArrayList<>();
      for (Object module : JtuClient.INSTANCE.getModuleManager().getModulesByCategory(category)) list.add((Module) module);
      return list;
   }

   private List<Module> shownModules() {
      String query = search.toLowerCase(Locale.ROOT);
      List<Module> list = new ArrayList<>();
      for (ModuleCategory category : ModuleCategory.values()) {
         if (query.isEmpty() && !place().running() && category != place().category()) continue;
         for (Module module : modules(category)) {
            if (!query.isEmpty() && !module.getName().toLowerCase(Locale.ROOT).contains(query)) continue;
            if (query.isEmpty() && place().running() && !module.isEnabled()) continue;
            list.add(module);
         }
      }
      return list;
   }

   private static String fileName(String name) {
      return name.toLowerCase(Locale.ROOT).replace(' ', '-');
   }

   void demo() {
      open(new Place(ModuleCategory.COMBAT, null, false));
   }

   // ---- Settings rows -----------------------------------------------------------------------

   private List<Row> rows(Module module) {
      List<Row> rows = new ArrayList<>();
      for (Object object : module.getSettings()) {
         Setting setting = (Setting) object;
         if (setting.getVisibility() != null && !Boolean.TRUE.equals(setting.getVisibility().get())) continue;
         if (setting instanceof DoubleRangeSetting) {
            rows.add(new Row(setting, 1));
            rows.add(new Row(setting, 2));
         } else {
            rows.add(new Row(setting, 0));
            if (setting instanceof ColorSetting && openColors.contains(setting)) {
               for (int i = 1; i <= 3; i++) rows.add(new Row(setting, i));
            }
         }
      }
      return rows;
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

   private void slide(Row row, double x, double left, double span) {
      double[] range = limits(row);
      double part = Math.max(0.0, Math.min(1.0, (x - left) / span));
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
      int mx = (int) (mouseX / s), my = (int) (mouseY / s);
      int x = winX(), y = winY(), w = winW(), h = winH();
      hits.clear();
      hint = "";
      context.getMatrices().pushMatrix();
      context.getMatrices().scale(s, s);
      round(context, x - 1, y - 1, w + 2, h + 2, 0xFF4A4A4A);
      round(context, x, y, w, h, WINDOW);
      context.fill(x + 1, y, x + w - 1, y + HEAD, BAR);
      context.fill(x, y + 1, x + w, y + HEAD, BAR);
      header(context, x, y, w, mx, my);
      sidebar(context, x, y + HEAD, h - HEAD, mx, my);

      int cx = x + SIDE, cy = y + HEAD, cw = w - SIDE, ch = h - HEAD - STATUS;
      context.enableScissor(cx, cy, cx + cw, cy + ch);
      int before = hits.size();
      int content;
      if (place().module() != null && search.isEmpty()) content = settings(context, place().module(), cx, cy, cw, mx, my);
      else if (place().equals(Place.HOME) && search.isEmpty()) content = folders(context, cx, cy, cw, mx, my);
      else content = files(context, cx, cy, cw, mx, my);
      context.disableScissor();
      // Parts scrolled out of view cannot be clicked.
      for (int i = hits.size() - 1; i >= before; i--) {
         Hit hit = hits.get(i);
         if (hit.y + hit.h / 2 < cy || hit.y + hit.h / 2 > cy + ch) hits.remove(i);
      }
      maxScroll = Math.max(0, content - ch);
      scroll = Math.max(0, Math.min(scroll, maxScroll));
      if (maxScroll > 0) {
         int bar = Math.max(12, ch * ch / content);
         int top = cy + (ch - bar) * scroll / maxScroll;
         context.fill(x + w - 3, top, x + w - 1, top + bar, 0x80FFFFFF);
      }

      context.fill(cx, y + h - STATUS, x + w, y + h - 1, SIDEBAR);
      int running = 0, total = 0;
      for (ModuleCategory category : ModuleCategory.values()) {
         for (Module module : modules(category)) {
            total++;
            if (module.isEnabled()) running++;
         }
      }
      String status = hint.isEmpty() ? total + " files, " + running + " running" : hint;
      context.drawText(textRenderer, fit(status, cw - 8), cx + 5, y + h - STATUS + 3, DIM, false);
      context.getMatrices().popMatrix();
   }

   private void header(DrawContext context, int x, int y, int w, int mx, int my) {
      button(context, x + 4, y + 4, 16, "<", historyAt > 0, mx, my, () -> go(-1));
      button(context, x + 22, y + 4, 16, ">", historyAt < history.size() - 1, mx, my, () -> go(1));

      int right = x + w - 20;
      boolean overClose = inside(mx, my, right, y + 4, 16, 16);
      round(context, right, y + 4, 16, 16, overClose ? ORANGE : 0xFF454545);
      context.drawText(textRenderer, "x", right + 6, y + 8, TEXT, false);
      hits.add(new Hit(right, y + 4, 16, 16, this::close, null));
      button(context, right - 30, y + 4, 27, listView ? "Grid" : "List", true, mx, my, () -> listView = !listView);
      button(context, right - 72, y + 4, 39, "Search", true, mx, my, () -> searching = !searching);

      int px = x + 42, end = right - 76;
      round(context, px, y + 4, end - px, 16, 0xFF1C1C1C);
      if (searching || !search.isEmpty()) {
         context.drawText(textRenderer, fit("Search: " + search + "_", end - px - 8), px + 5, y + 8, TEXT, false);
         return;
      }
      int at = crumb(context, px + 2, y, "Home", mx, my, Place.HOME);
      Place place = place();
      ModuleCategory category = place.module() != null ? place.module().getCategory() : place.category();
      if (place.running()) crumb(context, at, y, "Running", mx, my, place);
      if (category != null) at = crumb(context, at, y, category.getName(), mx, my, new Place(category, null, false));
      if (place.module() != null && at < end - 30) {
         context.drawText(textRenderer, fit(fileName(place.module().getName()), end - at - 8), at + 4, y + 8, TEXT, false);
      }
   }

   private int crumb(DrawContext context, int x, int y, String label, int mx, int my, Place target) {
      int w = textRenderer.getWidth(label) + 8;
      if (inside(mx, my, x, y + 6, w, 12)) round(context, x, y + 6, w, 12, HOVER);
      context.drawText(textRenderer, label, x + 4, y + 8, TEXT, false);
      context.drawText(textRenderer, "/", x + w + 1, y + 8, DIM, false);
      hits.add(new Hit(x, y + 4, w, 16, () -> open(target), null));
      return x + w + 8;
   }

   private void button(DrawContext context, int x, int y, int w, String label, boolean active, int mx, int my, Runnable action) {
      round(context, x, y, w, 16, active && inside(mx, my, x, y, w, 16) ? 0xFF555555 : 0xFF404040);
      context.drawText(textRenderer, label, x + (w - textRenderer.getWidth(label)) / 2, y + 4, active ? TEXT : 0xFF6A6A6A, false);
      if (active) hits.add(new Hit(x, y, w, 16, action, null));
   }

   private void sidebar(DrawContext context, int x, int y, int h, int mx, int my) {
      context.fill(x, y, x + SIDE, y + h - 1, SIDEBAR);
      context.fill(x + SIDE - 1, y, x + SIDE, y + h, 0xFF141414);
      List<Object[]> items = new ArrayList<>();
      items.add(new Object[] {"Home", Place.HOME});
      items.add(new Object[] {"Running", new Place(null, null, true)});
      for (ModuleCategory category : ModuleCategory.values()) {
         if (!modules(category).isEmpty()) items.add(new Object[] {category.getName(), new Place(category, null, false)});
      }
      items.add(new Object[] {"HUD editor", (Runnable) () -> JtuClient.INSTANCE.getModuleManager()
            .findFirst(HudEditorModule.class).ifPresent(module -> ((HudEditorModule) module).setScreen())});
      items.add(new Object[] {"Configs", (Runnable) () -> ClickGuiScreen.updateStateForClickGuiTab(ClickGuiTab.CONFIGS)});
      int step = Math.max(11, Math.min(17, (h - 8) / items.size()));
      int top = y + 4;
      for (Object[] item : items) {
         String label = (String) item[0];
         boolean current = item[1] instanceof Place target && search.isEmpty() && (target.equals(place())
               || place().module() != null && place().module().getCategory() == target.category());
         if (current || inside(mx, my, x + 3, top, SIDE - 7, step - 1)) {
            round(context, x + 3, top, SIDE - 7, step - 1, current ? 0xFF444444 : HOVER);
         }
         boolean tool = item[1] instanceof Runnable;
         context.fill(x + 8, top + step / 2 - 3, x + 14, top + step / 2 + 3, tool ? DIM : ORANGE);
         context.drawText(textRenderer, label, x + 19, top + step / 2 - 4, TEXT, false);
         Runnable action = item[1] instanceof Place target ? () -> open(target) : (Runnable) item[1];
         hits.add(new Hit(x, top, SIDE, step, action, null));
         top += step;
      }
   }

   private int folders(DrawContext context, int x, int y, int w, int mx, int my) {
      List<ModuleCategory> list = new ArrayList<>();
      for (ModuleCategory category : ModuleCategory.values()) {
         if (!modules(category).isEmpty()) list.add(category);
      }
      int columns = Math.max(1, (w - 8) / TILE_W);
      for (int i = 0; i < list.size(); i++) {
         ModuleCategory category = list.get(i);
         int tx = x + 6 + i % columns * TILE_W, ty = y + 6 + i / columns * TILE_H - scroll;
         if (inside(mx, my, tx, ty, TILE_W - 4, TILE_H - 4)) {
            round(context, tx, ty, TILE_W - 4, TILE_H - 4, HOVER);
            hint = modules(category).size() + " files in " + category.getName();
         }
         folder(context, tx + (TILE_W - 4 - 32) / 2, ty + 7);
         centered(context, category.getName(), tx + (TILE_W - 4) / 2, ty + 39, TEXT);
         hits.add(new Hit(tx, ty, TILE_W - 4, TILE_H - 4, () -> open(new Place(category, null, false)), null));
      }
      return 8 + (list.size() + columns - 1) / columns * TILE_H;
   }

   private int files(DrawContext context, int x, int y, int w, int mx, int my) {
      List<Module> list = shownModules();
      if (list.isEmpty()) {
         centered(context, search.isEmpty() ? "Folder is empty" : "No results", x + w / 2, y + 30, DIM);
         return 0;
      }
      if (listView) {
         for (int i = 0; i < list.size(); i++) {
            Module module = list.get(i);
            int ty = y + 3 + i * ROW - scroll;
            if (inside(mx, my, x + 3, ty, w - 8, ROW - 1)) {
               round(context, x + 3, ty, w - 8, ROW - 1, HOVER);
               hint = module.getDescription();
            }
            context.fill(x + 8, ty + 3, x + 17, ty + 14, 0xFFDDDDDD);
            context.fill(x + 8, ty + 10, x + 17, ty + 14, module.isEnabled() ? GREEN : 0xFF777777);
            context.drawText(textRenderer, fit(module.getName(), w - 70), x + 22, ty + 5, TEXT, false);
            Runnable open = () -> open(new Place(null, module, false));
            hits.add(new Hit(x + 3, ty, w - 42, ROW - 1, open, open));
            toggle(context, x + w - 34, ty + 3, module.isEnabled());
            hits.add(new Hit(x + w - 39, ty, 34, ROW - 1, module::toggle, open));
         }
         return 6 + list.size() * ROW;
      }
      int columns = Math.max(1, (w - 8) / TILE_W);
      for (int i = 0; i < list.size(); i++) {
         Module module = list.get(i);
         int tx = x + 6 + i % columns * TILE_W, ty = y + 5 + i / columns * TILE_H - scroll;
         if (inside(mx, my, tx, ty, TILE_W - 4, TILE_H - 3)) {
            round(context, tx, ty, TILE_W - 4, TILE_H - 3, HOVER);
            hint = module.getDescription();
         }
         int centre = tx + (TILE_W - 4) / 2;
         file(context, centre - 10, ty + 3, module);
         centered(context, fit(module.getName(), TILE_W - 6), centre, ty + 33, TEXT);
         Runnable open = () -> open(new Place(null, module, false));
         hits.add(new Hit(tx, ty, TILE_W - 4, 42, open, open));
         toggle(context, centre - 13, ty + 45, module.isEnabled());
         hits.add(new Hit(tx, ty + 42, TILE_W - 4, TILE_H - 45, module::toggle, open));
      }
      return 8 + (list.size() + columns - 1) / columns * TILE_H;
   }

   private int settings(DrawContext context, Module module, int x, int y, int w, int mx, int my) {
      int top = y + 4 - scroll;
      file(context, x + 8, top, module);
      context.drawText(textRenderer, fit(module.getName(), w - 90), x + 36, top + 3, TEXT, false);
      context.drawText(textRenderer, fit(module.getDescription(), w - 90), x + 36, top + 15, DIM, false);
      toggle(context, x + w - 38, top + 7, module.isEnabled());
      hits.add(new Hit(x + w - 44, top, 40, 26, module::toggle, null));
      top += 32;
      for (Row row : rows(module)) {
         round(context, x + 5, top, w - 12, ROW - 1, inside(mx, my, x + 5, top, w - 12, ROW - 1) ? HOVER : BAR);
         setting(context, row, x + 5, top, w - 12);
         hits.add(new Hit(x + 5, top, w - 12, ROW - 1, () -> activate(row), () -> alternate(row)));
         top += ROW;
      }
      return top + scroll - y + 4;
   }

   private void setting(DrawContext context, Row row, int x, int y, int w) {
      Setting setting = row.setting;
      String name = setting.getName();
      int right = x + w - 6;
      if (slider(row)) {
         double[] range = limits(row);
         double part = range[1] > range[0] ? Math.max(0, Math.min(1, (range[2] - range[0]) / (range[1] - range[0]))) : 0;
         context.fill(x + 6, y + ROW - 4, right, y + ROW - 3, 0xFF555555);
         context.fill(x + 6, y + ROW - 4, x + 6 + (int) ((w - 12) * part), y + ROW - 3, BLUE);
         String label = setting instanceof ColorSetting ? new String[] {"  red", "  green", "  blue"}[row.part - 1]
               : setting instanceof DoubleRangeSetting ? name + (row.part == 1 ? " min" : " max") : name;
         String value = range[2] == Math.rint(range[2]) ? String.valueOf((long) range[2]) : String.format(Locale.ROOT, "%.2f", range[2]);
         context.drawText(textRenderer, value, right - textRenderer.getWidth(value), y + 3, BLUE, false);
         context.drawText(textRenderer, fit(label, w - 20 - textRenderer.getWidth(value)), x + 6, y + 3, TEXT, false);
         return;
      }
      if (setting instanceof BooleanSetting b) {
         toggle(context, right - 24, y + 3, b.isOn());
         context.drawText(textRenderer, fit(name, w - 40), x + 6, y + 5, TEXT, false);
         return;
      }
      String value = "";
      if (setting instanceof ChoiceSetting c) value = c.getSelected() + "  v";
      else if (setting instanceof KeybindSetting k) value = listening == setting ? "press a key" : key(k.getKeyCode());
      else if (setting instanceof HotbarSlotSetting slot) value = "slot " + slot.getSlot();
      else if (setting instanceof StringSetting string) value = string.getValue3() + (editing == setting ? "_" : "");
      else if (setting instanceof ColorSetting color) value = String.format("#%06X", color.getRgb() & 0xFFFFFF);
      value = fit(value, w / 2);
      int color = setting instanceof ColorSetting c ? 0xFF000000 | c.getRgb() : BLUE;
      context.drawText(textRenderer, value, right - textRenderer.getWidth(value), y + 5, color, false);
      context.drawText(textRenderer, fit(name, w - 18 - textRenderer.getWidth(value)), x + 6, y + 5, TEXT, false);
   }

   private void toggle(DrawContext context, int x, int y, boolean on) {
      round(context, x, y, 24, 11, on ? BLUE : 0xFF5A5A5A);
      int knob = on ? x + 14 : x + 1;
      round(context, knob, y + 1, 9, 9, 0xFFF6F6F6);
   }

   private void folder(DrawContext context, int x, int y) {
      round(context, x, y, 14, 7, 0xFFB8431A);
      round(context, x, y + 3, 32, 23, 0xFFB8431A);
      round(context, x, y + 8, 32, 19, ORANGE);
      context.fill(x + 2, y + 9, x + 30, y + 10, 0xFFF4835A);
   }

   private void file(DrawContext context, int x, int y, Module module) {
      context.fill(x, y, x + 15, y + 27, 0xFFE8E8E8);
      context.fill(x + 15, y + 5, x + 20, y + 27, 0xFFE8E8E8);
      context.fill(x + 15, y + 1, x + 19, y + 5, 0xFFAAAAAA);
      context.fill(x, y + 15, x + 20, y + 25, module.isEnabled() ? GREEN : 0xFF5E5C64);
      String[] words = module.getName().split(" ");
      String letters = words.length > 1 ? "" + words[0].charAt(0) + words[1].charAt(0)
            : module.getName().substring(0, Math.min(2, module.getName().length()));
      centered(context, letters, x + 10, y + 16, 0xFFFFFFFF);
   }

   private void centered(DrawContext context, String text, int x, int y, int color) {
      context.drawText(textRenderer, text, x - textRenderer.getWidth(text) / 2, y, color, false);
   }

   private static void round(DrawContext context, int x, int y, int w, int h, int color) {
      context.fill(x + 2, y, x + w - 2, y + 1, color);
      context.fill(x + 1, y + 1, x + w - 1, y + 2, color);
      context.fill(x, y + 2, x + w, y + h - 2, color);
      context.fill(x + 1, y + h - 2, x + w - 1, y + h - 1, color);
      context.fill(x + 2, y + h - 1, x + w - 2, y + h, color);
   }

   private static boolean inside(double mx, double my, int x, int y, int w, int h) {
      return mx >= x && mx < x + w && my >= y && my < y + h;
   }

   private String fit(String text, int width) {
      return textRenderer.getWidth(text) <= width ? text : textRenderer.trimToWidth(text, Math.max(0, width - 8)) + "..";
   }

   private static String key(int code) {
      if (code <= 0) return "none";
      if (code == 344) return "RSHIFT";
      String name = org.lwjgl.glfw.GLFW.glfwGetKeyName(code, 0);
      return name != null ? name.toUpperCase(Locale.ROOT) : "key " + code;
   }

   // ---- Input -------------------------------------------------------------------------------

   private void activate(Row row) {
      Setting setting = row.setting;
      if (setting instanceof BooleanSetting b) {
         b.toggle();
      } else if (setting instanceof ChoiceSetting c) {
         c.cycle();
      } else if (setting instanceof HotbarSlotSetting slot) {
         slot.setSlot(slot.getSlot() % 9 + 1);
      } else if (setting instanceof ColorSetting) {
         if (!openColors.remove(setting)) openColors.add(setting);
      } else if (setting instanceof KeybindSetting keybind) {
         // A second tap clears the key, for touch screens.
         if (listening == keybind) {
            keybind.setKeyCode(-1);
            listening = null;
         } else {
            listening = keybind;
         }
      } else if (setting instanceof StringSetting string) {
         editing = string;
      }
   }

   /** Right click: hold mode for keys, default value for the rest. */
   private void alternate(Row row) {
      if (row.setting instanceof KeybindSetting keybind) keybind.toggleHoldMode();
      else row.setting.reset();
   }

   private Row rowAt(double x, double y) {
      if (place().module() == null || !search.isEmpty()) return null;
      int cx = winX() + SIDE, cy = winY() + HEAD;
      if (x < cx + 5 || x >= winX() + winW() - 7 || y < cy || y >= winY() + winH() - STATUS) return null;
      double offset = y - (cy + 4 - scroll + 32);
      List<Row> rows = rows(place().module());
      int index = (int) Math.floor(offset / ROW);
      return index >= 0 && index < rows.size() ? rows.get(index) : null;
   }

   private void slideTo(Row row, double x) {
      slide(row, x, winX() + SIDE + 11, winW() - SIDE - 24);
   }

   @Override
   public boolean mouseClicked(Click click, boolean doubled) {
      double x = click.x() / scale(), y = click.y() / scale();
      pressX = x;
      pressY = lastY = y;
      dragging = sliding = false;
      editing = null;
      pressedRow = rowAt(x, y);
      if (click.button() == 1) {
         for (Hit hit : hits) {
            if (hit.secondary != null && inside(x, y, hit.x, hit.y, hit.w, hit.h)) {
               hit.secondary.run();
               pressX = -1000;
               break;
            }
         }
      }
      return true;
   }

   @Override
   public boolean mouseDragged(Click click, double offsetX, double offsetY) {
      double x = click.x() / scale(), y = click.y() / scale();
      if (!dragging && !sliding) {
         double dx = Math.abs(x - pressX), dy = Math.abs(y - pressY);
         if (pressedRow != null && slider(pressedRow) && dx > 3 && dx >= dy) sliding = true;
         else if (dy > 4) dragging = true;
      }
      if (sliding) slideTo(pressedRow, x);
      else if (dragging) scroll += (int) Math.round(lastY - y);
      lastY = y;
      return true;
   }

   @Override
   public boolean mouseReleased(Click click) {
      Row row = pressedRow;
      pressedRow = null;
      if (dragging || sliding || click.button() != 0) return true;
      double x = click.x() / scale(), y = click.y() / scale();
      if (row != null && slider(row)) {
         slideTo(row, x);
         return true;
      }
      for (Hit hit : hits) {
         if (inside(x, y, hit.x, hit.y, hit.w, hit.h)) {
            hit.action.run();
            break;
         }
      }
      return true;
   }

   @Override
   public boolean mouseScrolled(double mouseX, double mouseY, double horizontal, double vertical) {
      scroll -= (int) (vertical * 20);
      return true;
   }

   @Override
   public boolean keyPressed(KeyInput input) {
      int key = input.key();
      if (listening != null) {
         listening.setKeyCode(key == 256 || key == 259 || key == 261 ? -1 : key);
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
      if (key == 259) {
         if (!search.isEmpty()) search = search.substring(0, search.length() - 1);
         else go(-1);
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
      if (input.codepoint() < 32) return false;
      if (editing != null) editing.setValue(editing.getValue3() + (char) input.codepoint());
      else {
         search += (char) input.codepoint();
         scroll = 0;
      }
      return true;
   }

   @Override
   public void removed() {
      listening = null;
      if (JtuClient.INSTANCE != null) JtuClientAccess.getINSTANCE().getProfileManager().updateState3("default", true);
      super.removed();
   }
}

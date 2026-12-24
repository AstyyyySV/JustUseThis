package cc.mochi;

import java.awt.Color;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.CharInput;
import net.minecraft.client.input.KeyInput;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;

/**
 * The ClickGUI. Drawn only with vanilla DrawContext so it renders the same on every device: one movable window with
 * categories on the left, modules on the right and settings that open in place. Nothing is drawn behind the window.
 * Works with a mouse and with touch (drag to scroll, "+" to open settings).
 */
public final class MenuScreen extends Screen {
   private static final MinecraftClient MC = MinecraftClient.getInstance();
   private static ModuleCategory category = ModuleCategory.COMBAT;
   private static final Set<String> expanded = new HashSet<>();
   private static final java.util.EnumMap<ModuleCategory, Double> scrolls = new java.util.EnumMap<>(ModuleCategory.class);
   private static int windowX = Integer.MIN_VALUE, windowY;

   private static final int HEADER = 30, SIDEBAR = 92, ROW = 26, SUB = 17, SLIDER = 23;
   private static final int TEXT = 0xFFF2F3FA, MUTED = 0xFF8A8FA8;
   private final java.util.Map<String, Float> hoverAnim = new java.util.HashMap<>();
   private final java.util.Map<String, Float> toggleAnim = new java.util.HashMap<>();
   private float frameStep;
   private long lastFrame;

   private enum Kind { MODULE, BOOL, NUMBER, RANGE_LOW, RANGE_HIGH, CHOICE, COLOR, CHANNEL, KEY, TEXT, SLOT, OTHER }

   private record Row(Kind kind, Module module, Setting setting, int channel, int top, int height) {}

   private final List<Row> rows = new ArrayList<>();
   private final long openedAt = System.currentTimeMillis();
   private boolean loading = ClickGuiModule.loadingScreenSetting.isOn();

   private String search = "";
   private boolean searching;
   private Setting listening;
   private StringSetting editing;
   private final Set<Setting> openColors = new HashSet<>();

   private Row pressed;
   private double pressX, pressY, lastY;
   private boolean draggingWindow, draggingSlider, scrolling;

   private int winW, winH;
   /** False until the menu key is let go: the press that opened the menu also reaches this screen. */
   private boolean canCloseWithKey;

   public MenuScreen() {
      super(Text.literal("JustUseThis"));
   }

   public static void open() {
      if (MC.currentScreen == null) {
         MC.setScreen(new MenuScreen());
      }
   }

   @Override
   public boolean shouldPause() {
      return false;
   }

   @Override
   public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {
      // No background on purpose: the game stays fully visible.
   }

   private float scale() {
      float wanted = ClickGuiModule.menuScaleSetting.floatValue();
      // Never larger than the screen allows.
      return Math.min(wanted, Math.min(this.width / 300.0F, this.height / 196.0F));
   }

   private int accent() {
      return 0xFF000000 | switch (ClickGuiModule.menuThemeSetting.getSelected()) {
         case "Ocean" -> 0x2EA8FF;
         case "Emerald" -> 0x2FD68C;
         case "Sunset" -> 0xFF7A45;
         case "Rose" -> 0xFF5C9A;
         case "Custom" -> ClickGuiModule.menuAccentSetting.getRgb() & 0xFFFFFF;
         default -> 0x8B6CFF;
      };
   }

   private int accent2() {
      return 0xFF000000 | switch (ClickGuiModule.menuThemeSetting.getSelected()) {
         case "Ocean" -> 0x4DF0D0;
         case "Emerald" -> 0xB6F25C;
         case "Sunset" -> 0xFF4D7D;
         case "Rose" -> 0xC86CFF;
         case "Custom" -> mix(ClickGuiModule.menuAccentSetting.getRgb(), 0xFFFFFF, 0.35F) & 0xFFFFFF;
         default -> 0x4FC3FF;
      };
   }

   private int panel(int rgb) {
      int alpha = (int) (ClickGuiModule.panelOpacitySetting.getValue() * 2.55);
      return alpha << 24 | rgb;
   }

   private static int mix(int from, int to, float part) {
      int result = 0;
      for (int shift = 0; shift <= 24; shift += 8) {
         int a = from >>> shift & 255, b = to >>> shift & 255;
         result |= (int) (a + (b - a) * part) << shift;
      }
      return result;
   }

   private static int withAlpha(int color, int alpha) {
      return alpha << 24 | color & 0xFFFFFF;
   }

   /** Rectangle with rounded corners, drawn row by row. */
   private static void round(DrawContext context, int x, int y, int w, int h, int radius, int color) {
      int r = Math.max(0, Math.min(radius, Math.min(w, h) / 2));
      for (int i = 0; i < r; i++) {
         double dy = r - i - 0.5;
         int inset = r - (int) Math.round(Math.sqrt(r * r - dy * dy));
         context.fill(x + inset, y + i, x + w - inset, y + i + 1, color);
         context.fill(x + inset, y + h - i - 1, x + w - inset, y + h - i, color);
      }
      context.fill(x, y + r, x + w, y + h - r, color);
   }

   /** Left to right gradient. */
   private static void gradient(DrawContext context, int x, int y, int w, int h, int from, int to) {
      for (int i = 0; i < w; i += 2) {
         context.fill(x + i, y, x + Math.min(w, i + 2), y + h, mix(from, to, i / (float) Math.max(1, w - 1)));
      }
   }

   /** Pill shaped switch, position between 0 (off) and 1 (on). */
   private void pill(DrawContext context, int x, int y, float position) {
      round(context, x, y, 20, 10, 5, mix(0xFF353949, accent(), position));
      round(context, x + 1 + (int) (10 * position), y + 1, 8, 8, 4, 0xFFFFFFFF);
   }

   private float animate(java.util.Map<String, Float> map, String key, boolean on) {
      float goal = on ? 1.0F : 0.0F;
      float value = map.getOrDefault(key, goal);
      value += Math.max(-this.frameStep, Math.min(this.frameStep, goal - value));
      map.put(key, value);
      return value;
   }

   private static net.minecraft.item.Item icon(ModuleCategory category) {
      return switch (category) {
         case COMBAT -> net.minecraft.item.Items.MACE;
         case KOTH -> net.minecraft.item.Items.GOLDEN_HELMET;
         case MOVEMENT -> net.minecraft.item.Items.FEATHER;
         case PLAYER -> net.minecraft.item.Items.TOTEM_OF_UNDYING;
         case RENDER -> net.minecraft.item.Items.ENDER_EYE;
         case MISC -> net.minecraft.item.Items.CHEST;
         case CLIENT -> net.minecraft.item.Items.COMPARATOR;
         default -> net.minecraft.item.Items.WRITABLE_BOOK;
      };
   }

   private int cardLeft() {
      return windowX + SIDEBAR + 6;
   }

   private int cardRight() {
      return windowX + this.winW - 8;
   }

   private void layout() {
      float s = scale();
      int screenW = (int) (this.width / s), screenH = (int) (this.height / s);
      this.winW = Math.min(screenW - 8, ClickGuiModule.menuWidthSetting.intValue());
      this.winH = Math.min(screenH - 8, ClickGuiModule.menuHeightSetting.intValue());
      if (windowX == Integer.MIN_VALUE) {
         windowX = (screenW - this.winW) / 2;
         windowY = (screenH - this.winH) / 2;
      }
      windowX = Math.max(0, Math.min(screenW - this.winW, windowX));
      windowY = Math.max(0, Math.min(screenH - this.winH, windowY));
   }

   @SuppressWarnings("unchecked")
   private List<Module> visibleModules() {
      if (this.search.isEmpty()) {
         return (List<Module>) MochiClient.INSTANCE.getModuleManager().getModulesByCategory(category);
      }
      String query = this.search.toLowerCase(Locale.ROOT);
      List<Module> result = new ArrayList<>();
      for (Object object : MochiClient.INSTANCE.getModuleManager().getModules()) {
         Module module = (Module) object;
         if (module.getName().toLowerCase(Locale.ROOT).contains(query)) {
            result.add(module);
         }
      }
      return result;
   }

   private void buildRows() {
      this.rows.clear();
      int y = 0;
      for (Module module : visibleModules()) {
         this.rows.add(new Row(Kind.MODULE, module, null, 0, y, ROW));
         y += ROW;
         if (!expanded.contains(module.getName())) {
            continue;
         }
         for (Object object : module.getSettings()) {
            Setting setting = (Setting) object;
            if (setting == null || !setting.isVisible()) {
               continue;
            }
            Kind kind = kindOf(setting);
            if (kind == Kind.RANGE_LOW) {
               this.rows.add(new Row(Kind.RANGE_LOW, module, setting, 0, y, SLIDER));
               y += SLIDER;
               this.rows.add(new Row(Kind.RANGE_HIGH, module, setting, 0, y, SLIDER));
               y += SLIDER;
               continue;
            }
            int height = kind == Kind.NUMBER ? SLIDER : SUB;
            this.rows.add(new Row(kind, module, setting, 0, y, height));
            y += height;
            if (kind == Kind.COLOR && this.openColors.contains(setting)) {
               int channels = ((ColorSetting) setting).allowsAlpha() ? 4 : 3;
               for (int i = 0; i < channels; i++) {
                  this.rows.add(new Row(Kind.CHANNEL, module, setting, i, y, SLIDER));
                  y += SLIDER;
               }
            }
         }
         y += 5;
      }
   }

   private static Kind kindOf(Setting setting) {
      if (setting instanceof BooleanSetting) return Kind.BOOL;
      if (setting instanceof DoubleSetting || setting instanceof DecimalSetting) return Kind.NUMBER;
      if (setting instanceof DoubleRangeSetting) return Kind.RANGE_LOW;
      if (setting instanceof ChoiceSetting) return Kind.CHOICE;
      if (setting instanceof ColorSetting) return Kind.COLOR;
      if (setting instanceof KeybindSetting) return Kind.KEY;
      if (setting instanceof StringSetting) return Kind.TEXT;
      if (setting instanceof HotbarSlotSetting) return Kind.SLOT;
      return Kind.OTHER;
   }

   private double contentHeight() {
      if (this.rows.isEmpty()) return 0;
      Row last = this.rows.get(this.rows.size() - 1);
      return last.top + last.height + 4;
   }

   private double scroll() {
      double max = Math.max(0, contentHeight() - (this.winH - HEADER));
      double value = Math.max(0, Math.min(max, scrolls.getOrDefault(category, 0.0)));
      scrolls.put(category, value);
      return value;
   }

   @Override
   public void render(DrawContext context, int mouseX, int mouseY, float delta) {
      layout();
      long now = System.currentTimeMillis();
      this.frameStep = Math.min(1.0F, (now - this.lastFrame) / 140.0F);
      this.lastFrame = now;
      float s = scale();
      context.getMatrices().pushMatrix();
      context.getMatrices().scale(s, s);
      int mx = (int) (mouseX / s), my = (int) (mouseY / s);
      if (this.loading && renderLoading(context, s)) {
         context.getMatrices().popMatrix();
         return;
      }
      // Small slide up when the window appears.
      long shownFor = now - this.openedAt - (ClickGuiModule.loadingScreenSetting.isOn() ? (long) ClickGuiModule.loadingTimeSetting.getValue() : 0);
      float appear = Math.max(0.0F, Math.min(1.0F, shownFor / 160.0F));
      if (appear < 1.0F) context.getMatrices().translate(0.0F, (1.0F - appear) * (1.0F - appear) * 14.0F);
      buildRows();
      int x = windowX, y = windowY;
      // Soft shadow, border and body.
      for (int i = 4; i >= 1; i--) round(context, x - i, y - i + 2, this.winW + i * 2, this.winH + i * 2, 9 + i, 0x14000000);
      round(context, x - 1, y - 1, this.winW + 2, this.winH + 2, 9, withAlpha(mix(accent(), 0xFF202230, 0.55F), 200));
      round(context, x, y, this.winW, this.winH, 8, panel(0x0E0F17));

      // Header
      gradient(context, x + 8, y, this.winW - 16, 2, accent(), accent2());
      round(context, x + 8, y + 7, 16, 16, 5, accent());
      context.drawText(this.textRenderer, "J", x + 13, y + 11, 0xFFFFFFFF, true);
      context.drawText(this.textRenderer, "JustUseThis", x + 29, y + 7, TEXT, true);
      context.drawText(this.textRenderer, enabledCount() + " ativas", x + 29, y + 17, MUTED, false);
      int searchX = x + SIDEBAR + 6, searchW = this.winW - SIDEBAR - 32;
      round(context, searchX, y + 7, searchW, 16, 7, this.searching ? 0xFF272A3C : 0xFF1A1C28);
      String shown = this.search.isEmpty() && !this.searching ? "Buscar modulo..." : this.search + (this.searching && blink() ? "_" : "");
      context.drawText(this.textRenderer, shown, searchX + 8, y + 11, this.search.isEmpty() ? MUTED : TEXT, false);
      boolean overClose = mx >= x + this.winW - 22 && mx < x + this.winW - 6 && my >= y + 7 && my < y + 23;
      round(context, x + this.winW - 22, y + 7, 16, 16, 5, overClose ? 0xFFE0475B : 0xFF1A1C28);
      context.drawText(this.textRenderer, "x", x + this.winW - 16, y + 10, TEXT, false);

      // Sidebar
      ModuleCategory[] categories = ModuleCategory.values();
      int step = categoryStep(categories.length);
      for (int i = 0; i < categories.length; i++) {
         int top = y + HEADER + 2 + i * step;
         boolean selected = categories[i] == category && this.search.isEmpty();
         boolean over = mx >= x && mx < x + SIDEBAR && my >= top && my < top + step;
         float hover = animate(this.hoverAnim, "c" + i, over || selected);
         if (hover > 0.01F) round(context, x + 5, top, SIDEBAR - 8, step - 2, 5, withAlpha(selected ? accent() : 0xFFFFFF, (int) (hover * (selected ? 70 : 20))));
         if (selected) round(context, x + 5, top + 3, 3, step - 8, 1, accent());
         float iconScale = Math.min(0.8F, (step - 3) / 16.0F);
         context.getMatrices().pushMatrix();
         context.getMatrices().translate(x + 12.0F, top + (step - 2 - 16 * iconScale) / 2.0F);
         context.getMatrices().scale(iconScale, iconScale);
         context.drawItem(new net.minecraft.item.ItemStack(icon(categories[i])), 0, 0);
         context.getMatrices().popMatrix();
         context.drawText(this.textRenderer, categories[i].getName(), x + 29, top + (step - 10) / 2 + 1, selected ? TEXT : MUTED, false);
      }
      gradient(context, x + SIDEBAR - 1, y + HEADER, 1, this.winH - HEADER - 8, 0x30FFFFFF, 0x30FFFFFF);

      // Module list
      int left = cardLeft(), right = cardRight(), top = y + HEADER, bottom = y + this.winH - 4;
      context.enableScissor(left, top, right, bottom);
      int base = top + 2 - (int) scroll();
      for (Row row : this.rows) {
         int ry = base + row.top;
         if (ry + row.height < top || ry > bottom) continue;
         drawRow(context, row, left, ry, right, mx, my);
      }
      if (this.rows.isEmpty()) {
         context.drawText(this.textRenderer, "Nada encontrado", left + 8, top + 8, MUTED, false);
      }
      context.disableScissor();

      // Scrollbar
      double content = contentHeight(), view = this.winH - HEADER - 4;
      if (content > view) {
         int barH = Math.max(14, (int) (view * view / content));
         double max = Math.max(1.0, content - (this.winH - HEADER));
         int barY = top + (int) ((view - barH) * Math.min(1.0, scroll() / max));
         round(context, x + this.winW - 5, barY, 3, barH, 1, withAlpha(accent(), 200));
      }
      context.getMatrices().popMatrix();
   }

   private static int enabledCount() {
      int count = 0;
      for (Object module : MochiClient.INSTANCE.getModuleManager().getModules()) {
         if (((Module) module).isEnabled()) count++;
      }
      return count;
   }

   private boolean renderLoading(DrawContext context, float s) {
      long duration = (long) ClickGuiModule.loadingTimeSetting.getValue();
      float progress = (System.currentTimeMillis() - this.openedAt) / (float) Math.max(1L, duration);
      if (progress >= 1.0F) {
         this.loading = false;
         return false;
      }
      float eased = 1.0F - (1.0F - progress) * (1.0F - progress) * (1.0F - progress);
      int cx = (int) (this.width / s / 2), cy = (int) (this.height / s / 2);
      for (int i = 4; i >= 1; i--) round(context, cx - 78 - i, cy - 44 - i + 2, 156 + i * 2, 88 + i * 2, 10 + i, 0x14000000);
      round(context, cx - 78, cy - 44, 156, 88, 10, panel(0x0E0F17));
      gradient(context, cx - 68, cy - 44, 136, 2, accent(), accent2());
      // Orbiting dots around a mace.
      double turn = System.currentTimeMillis() / 160.0;
      for (int i = 0; i < 8; i++) {
         double angle = turn + i * Math.PI / 4.0;
         int dx = cx + (int) Math.round(Math.cos(angle) * 15), dy = cy - 20 + (int) Math.round(Math.sin(angle) * 15);
         round(context, dx - 1, dy - 1, 3, 3, 1, withAlpha(mix(accent(), accent2(), i / 7.0F), 40 + i * 30));
      }
      context.drawItem(new net.minecraft.item.ItemStack(net.minecraft.item.Items.MACE), cx - 8, cy - 28);
      String title = "JustUseThis";
      context.drawText(this.textRenderer, title, cx - this.textRenderer.getWidth(title) / 2, cy + 3, TEXT, true);
      round(context, cx - 56, cy + 17, 112, 6, 3, 0xFF232636);
      gradient(context, cx - 55, cy + 18, Math.max(1, (int) (110 * eased)), 4, accent(), accent2());
      String text = "Carregando " + (int) (eased * 100) + "%";
      context.drawText(this.textRenderer, text, cx - this.textRenderer.getWidth(text) / 2, cy + 29, MUTED, false);
      return true;
   }

   private static boolean blink() {
      return System.currentTimeMillis() / 500 % 2 == 0;
   }

   private int categoryStep(int count) {
      return Math.max(12, Math.min(22, (this.winH - HEADER - 6) / count));
   }

   private String fit(String text, int width) {
      if (this.textRenderer.getWidth(text) <= width) return text;
      return this.textRenderer.trimToWidth(text, Math.max(0, width - 6)) + "..";
   }

   private void drawRow(DrawContext context, Row row, int left, int y, int right, int mx, int my) {
      boolean hover = mx >= left && mx < right && my >= y && my < y + row.height && my >= windowY + HEADER;
      if (row.kind == Kind.MODULE) {
         Module module = row.module;
         String key = module.getName();
         float on = animate(this.toggleAnim, key, module.isEnabled());
         float over = animate(this.hoverAnim, key, hover);
         int body = mix(mix(0xFF171925, 0xFF202334, over), withAlpha(accent(), 255), on * 0.16F);
         round(context, left, y, right - left, ROW - 3, 6, body);
         if (on > 0.01F) round(context, left + 2, y + 5, 2, ROW - 13, 1, withAlpha(accent(), (int) (on * 255)));
         int textWidth = right - left - 58;
         boolean describe = ClickGuiModule.menuDescriptionsSetting.isOn() && module.getDescription() != null;
         context.drawText(this.textRenderer, fit(module.getName(), textWidth), left + 9, y + (describe ? 3 : 8), mix(0xFFC3C6D8, TEXT, on), false);
         if (describe) context.drawText(this.textRenderer, fit(module.getDescription(), textWidth), left + 9, y + 13, 0xFF6F748D, false);
         pill(context, right - 46, y + 6, on);
         round(context, right - 21, y + 4, 16, 15, 5, expanded.contains(key) ? withAlpha(accent(), 120) : 0xFF262939);
         context.drawText(this.textRenderer, expanded.contains(key) ? "-" : "+", right - 16, y + 8, TEXT, false);
         return;
      }
      Setting setting = row.setting;
      int x = left + 12, end = right - 8;
      context.fill(left + 4, y, right, y + row.height, hover ? 0x30FFFFFF : panel(0x141621));
      context.fill(left + 4, y, left + 6, y + row.height, withAlpha(accent(), 90));
      String name = setting.getName();
      switch (row.kind) {
         case BOOL -> {
            boolean value = ((BooleanSetting) setting).isOn();
            context.drawText(this.textRenderer, fit(name, end - x - 26), x, y + 5, 0xFFD6D9E4, false);
            pill(context, end - 20, y + 3, animate(this.toggleAnim, row.module.getName() + "/" + name, value));
         }
         case NUMBER, RANGE_LOW, RANGE_HIGH, CHANNEL -> {
            double[] range = sliderRange(row);
            double value = sliderValue(row);
            String label = row.kind == Kind.CHANNEL ? new String[] {"Vermelho", "Verde", "Azul", "Alfa"}[row.channel]
                  : row.kind == Kind.RANGE_LOW ? name + " (min)" : row.kind == Kind.RANGE_HIGH ? name + " (max)" : name;
            String number = format(value);
            int numberW = this.textRenderer.getWidth(number);
            context.drawText(this.textRenderer, fit(label, end - x - numberW - 8), x, y + 3, 0xFFD6D9E4, false);
            context.drawText(this.textRenderer, number, end - numberW, y + 3, accent2(), false);
            double part = range[1] > range[0] ? Math.max(0, Math.min(1, (value - range[0]) / (range[1] - range[0]))) : 0;
            int fill = (int) ((end - x) * part);
            round(context, x, y + 15, end - x, 4, 2, 0xFF2E3142);
            if (fill > 0) gradient(context, x, y + 15, fill, 4, accent(), accent2());
            round(context, x + fill - 3, y + 14, 6, 6, 3, 0xFFFFFFFF);
         }
         case CHOICE -> drawValue(context, name, "< " + ((ChoiceSetting) setting).getSelected() + " >", x, y, end);
         case SLOT -> drawValue(context, name, "Slot " + ((HotbarSlotSetting) setting).getSlot(), x, y, end);
         case COLOR -> {
            context.drawText(this.textRenderer, fit(name, end - x - 20), x, y + 5, 0xFFD6D9E4, false);
            round(context, end - 15, y + 2, 15, 12, 4, 0xFFFFFFFF);
            round(context, end - 14, y + 3, 13, 10, 3, 0xFF000000 | ((ColorSetting) setting).getRgb());
         }
         case KEY -> drawValue(context, name, this.listening == setting ? "aperte..." : keyName(((KeybindSetting) setting).getKeyCode()), x, y, end);
         case TEXT -> drawValue(context, name, ((StringSetting) setting).getValue3() + (this.editing == setting && blink() ? "_" : ""), x, y, end);
         default -> drawValue(context, name, "menu classico >", x, y, end);
      }
   }

   private void drawValue(DrawContext context, String name, String value, int x, int y, int end) {
      String shown = fit(value == null ? "" : value, (end - x) / 2 + 20);
      int width = this.textRenderer.getWidth(shown);
      context.drawText(this.textRenderer, fit(name, end - x - width - 14), x, y + 5, 0xFFD6D9E4, false);
      round(context, end - width - 8, y + 2, width + 8, 13, 4, 0xFF272A3C);
      context.drawText(this.textRenderer, shown, end - width - 4, y + 5, accent2(), false);
   }

   private static String format(double value) {
      if (value == Math.rint(value)) return String.valueOf((long) value);
      return String.format(Locale.ROOT, "%.2f", value);
   }

   private static String keyName(int key) {
      if (key <= 0) return "nenhuma";
      if (key == 344) return "RSHIFT";
      if (key == 340) return "LSHIFT";
      String name = org.lwjgl.glfw.GLFW.glfwGetKeyName(key, 0);
      return name != null ? name.toUpperCase(Locale.ROOT) : "tecla " + key;
   }

   private static double[] sliderRange(Row row) {
      if (row.setting instanceof DoubleSetting s) return new double[] {s.getMinimum(), s.getMaximum()};
      if (row.setting instanceof DecimalSetting s) return new double[] {s.getMinimum(), s.getMaximum()};
      if (row.setting instanceof DoubleRangeSetting s) return new double[] {DoubleRangeSetting.getMinimum(s), s.getMaximum()};
      return new double[] {0, 255};
   }

   private static double sliderValue(Row row) {
      if (row.setting instanceof DoubleSetting s) return s.getValue();
      if (row.setting instanceof DecimalSetting s) return s.getValue();
      if (row.setting instanceof DoubleRangeSetting s) {
         return row.kind == Kind.RANGE_LOW ? DoubleRangeSetting.getLowerValue(s) : DoubleRangeSetting.getUpperValue(s);
      }
      ColorSetting color = (ColorSetting) row.setting;
      return new int[] {color.getRed(), color.getGreen(), color.getBlue(), color.getAlpha()}[row.channel];
   }

   private void setSlider(Row row, double mouseX) {
      int x = cardLeft() + 12, end = cardRight() - 8;
      double part = Math.max(0, Math.min(1, (mouseX - x) / (end - x)));
      double[] range = sliderRange(row);
      double value = range[0] + (range[1] - range[0]) * part;
      if (row.setting instanceof DoubleSetting s) {
         s.setValue(value);
      } else if (row.setting instanceof DecimalSetting s) {
         s.setValue(value);
      } else if (row.setting instanceof DoubleRangeSetting s) {
         double low = DoubleRangeSetting.getLowerValue(s), high = DoubleRangeSetting.getUpperValue(s);
         if (row.kind == Kind.RANGE_LOW) s.setRange(Math.min(value, high), high);
         else s.setRange(low, Math.max(value, low));
      } else if (row.setting instanceof ColorSetting c) {
         int[] parts = {c.getRed(), c.getGreen(), c.getBlue(), c.getAlpha()};
         parts[row.channel] = (int) Math.round(value);
         c.setRgba(parts[0], parts[1], parts[2], parts[3]);
      }
   }

   private Row rowAt(double x, double y) {
      int left = cardLeft(), right = cardRight(), top = windowY + HEADER;
      if (x < left || x >= right || y < top || y >= windowY + this.winH) return null;
      double local = y - (top + 2) + scroll();
      for (Row row : this.rows) {
         if (local >= row.top && local < row.top + row.height) return row;
      }
      return null;
   }

   private void sound() {
      if (ClickGuiModule.menuSoundsSetting.isOn()) {
         MC.getSoundManager().play(PositionedSoundInstance.ui(SoundEvents.BLOCK_NOTE_BLOCK_PLING, 1.6F));
      }
   }

   @Override
   public boolean mouseClicked(Click click, boolean doubled) {
      if (this.loading) {
         this.loading = false;
         return true;
      }
      float s = scale();
      double x = click.x() / s, y = click.y() / s;
      this.pressed = null;
      this.scrolling = false;
      this.draggingSlider = false;
      this.draggingWindow = false;
      this.pressX = x;
      this.pressY = this.lastY = y;
      this.searching = false;
      this.editing = null;
      if (x < windowX || x >= windowX + this.winW || y < windowY || y >= windowY + this.winH) return true;
      if (y < windowY + HEADER) {
         if (x >= windowX + this.winW - 22) {
            close();
         } else if (x >= windowX + SIDEBAR + 6) {
            this.searching = true;
         } else {
            this.draggingWindow = true;
         }
         return true;
      }
      if (x < windowX + SIDEBAR) {
         ModuleCategory[] categories = ModuleCategory.values();
         int index = (int) ((y - windowY - HEADER - 2) / categoryStep(categories.length));
         if (index >= 0 && index < categories.length) {
            category = categories[index];
            this.search = "";
            sound();
         }
         return true;
      }
      Row row = rowAt(x, y);
      if (row != null && click.button() == 1) {
         if (row.kind == Kind.MODULE) toggleExpanded(row.module);
         else if (row.setting instanceof KeybindSetting keybind) keybind.toggleHoldMode();
         else row.setting.reset();
         return true;
      }
      this.pressed = row;
      // Empty space also scrolls.
      if (row == null) this.scrolling = true;
      return true;
   }

   @Override
   public boolean mouseDragged(Click click, double offsetX, double offsetY) {
      float s = scale();
      double x = click.x() / s, y = click.y() / s;
      if (this.draggingWindow) {
         windowX += (int) Math.round(x - this.pressX);
         windowY += (int) Math.round(y - this.pressY);
         this.pressX = x;
         this.pressY = y;
         return true;
      }
      double dx = Math.abs(x - this.pressX), dy = Math.abs(y - this.pressY);
      if (!this.scrolling && !this.draggingSlider) {
         if (this.pressed != null && isSlider(this.pressed.kind) && dx > 3 && dx >= dy) {
            this.draggingSlider = true;
         } else if (dy > 4) {
            this.scrolling = true;
         }
      }
      if (this.draggingSlider) {
         setSlider(this.pressed, x);
      } else if (this.scrolling) {
         scrolls.merge(category, this.lastY - y, Double::sum);
      }
      this.lastY = y;
      return true;
   }

   private static boolean isSlider(Kind kind) {
      return kind == Kind.NUMBER || kind == Kind.RANGE_LOW || kind == Kind.RANGE_HIGH || kind == Kind.CHANNEL;
   }

   @Override
   public boolean mouseReleased(Click click) {
      Row row = this.pressed;
      this.pressed = null;
      boolean wasDrag = this.scrolling || this.draggingSlider || this.draggingWindow;
      this.scrolling = this.draggingSlider = this.draggingWindow = false;
      if (row == null || wasDrag) return true;
      double x = click.x() / scale();
      switch (row.kind) {
         case MODULE -> {
            if (x >= cardRight() - 24) toggleExpanded(row.module);
            else row.module.toggle();
         }
         case BOOL -> ((BooleanSetting) row.setting).toggle();
         case NUMBER, RANGE_LOW, RANGE_HIGH, CHANNEL -> setSlider(row, x);
         case CHOICE -> ((ChoiceSetting) row.setting).cycle();
         case SLOT -> {
            HotbarSlotSetting slot = (HotbarSlotSetting) row.setting;
            slot.setSlot(slot.getSlot() % 9 + 1);
         }
         case COLOR -> {
            if (!this.openColors.remove(row.setting)) this.openColors.add(row.setting);
         }
         case KEY -> {
            KeybindSetting keybind = (KeybindSetting) row.setting;
            // A second tap clears the key, for touch screens without a keyboard.
            if (this.listening == keybind) {
               keybind.setKeyCode(-1);
               this.listening = null;
            } else {
               this.listening = keybind;
            }
         }
         case TEXT -> this.editing = (StringSetting) row.setting;
         default -> MC.setScreen(new ClickGuiOverlayScreen());
      }
      sound();
      return true;
   }

   private static void toggleExpanded(Module module) {
      if (!expanded.remove(module.getName())) expanded.add(module.getName());
   }

   @Override
   public boolean mouseScrolled(double mouseX, double mouseY, double horizontal, double vertical) {
      scrolls.merge(category, -vertical * 22.0, Double::sum);
      return true;
   }

   @Override
   public boolean keyPressed(KeyInput input) {
      int key = input.key();
      if (this.listening instanceof KeybindSetting keybind) {
         keybind.setKeyCode(key == 256 || key == 259 || key == 261 ? -1 : key);
         this.listening = null;
         return true;
      }
      if (this.editing != null) {
         if (key == 256 || key == 257) this.editing = null;
         else if (key == 259 && !this.editing.getValue3().isEmpty()) {
            String value = this.editing.getValue3();
            this.editing.setValue(value.substring(0, value.length() - 1));
         }
         return true;
      }
      if (this.searching) {
         if (key == 256 || key == 257) this.searching = false;
         else if (key == 259 && !this.search.isEmpty()) this.search = this.search.substring(0, this.search.length() - 1);
         return true;
      }
      if (key == 256 || key == ClickGuiModule.menuKey() && this.canCloseWithKey) {
         close();
         return true;
      }
      return false;
   }

   @Override
   public boolean keyReleased(KeyInput input) {
      if (input.key() == ClickGuiModule.menuKey()) {
         this.canCloseWithKey = true;
         return true;
      }
      return false;
   }

   @Override
   public boolean charTyped(CharInput input) {
      char typed = (char) input.codepoint();
      if (typed < 32) return false;
      if (this.editing != null) {
         this.editing.setValue(this.editing.getValue3() + typed);
         return true;
      }
      if (this.searching) {
         this.search += typed;
         return true;
      }
      return false;
   }
}

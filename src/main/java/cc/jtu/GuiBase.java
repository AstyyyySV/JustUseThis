package cc.jtu;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.CharInput;
import net.minecraft.client.input.KeyInput;
import net.minecraft.text.Style;
import net.minecraft.text.StyleSpriteSource;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

/**
 * Shared part of the two menu styles: the white and onyx theme, drawing helpers, the setting rows and touch and mouse
 * input. Everything is laid out on a canvas of about 800 by 360 units, whatever the screen size is.
 */
public abstract class GuiBase extends Screen {
   static final int TEXT = 0xFFEDEDED, DIM = 0xFF7C7C7C, BG = 0x0A0A0A, PANEL = 0x101010, CARD = 0x141414,
         CARD_ON = 0x1B1B1B, LINE = 0x242424, HOVER = 0x1F1F1F, TRACK = 0x2A2A2A;
   private static final Style UI = Style.EMPTY.withFont(new StyleSpriteSource.Font(Identifier.of("jtu", "ui")));
   private static final Style ICONS = Style.EMPTY.withFont(new StyleSpriteSource.Font(Identifier.of("jtu", "icons")));
   private static final Identifier LOGO = Identifier.of("jtu", "textures/gui/logo.png");
   private static final long INTRO_MS = 1800L;
   private static boolean introPlayed;
   private static final Set<Setting> openColors = new LinkedHashSet<>();

   interface Drag {
      void to(float x, float y);
   }

   /** A clickable area of the current frame. Later ones lie on top. */
   private static final class Hit {
      float x, y, w, h;
      Runnable tap, alt;
      Drag drag;
      boolean sideways;

      boolean contains(float px, float py) {
         return px >= x && px < x + w && py >= y && py < y + h;
      }
   }

   static final class Scroll {
      float offset;

      void clamp(float content, float view) {
         offset = Math.max(0.0F, Math.min(offset, Math.max(0.0F, content - view)));
      }
   }

   private record Region(float x, float y, float w, float h, Scroll scroll) {}

   private final List<Hit> hits = new ArrayList<>();
   private final List<Region> regions = new ArrayList<>();
   protected DrawContext ctx;
   protected float mx, my;
   private float k = 1.0F;
   private Hit pressed;
   private float pressX, pressY, lastY;
   private boolean dragging, scrolling;
   private float clipX, clipY, clipX2, clipY2;
   private KeybindSetting listening;
   private StringSetting editing;
   protected boolean typingSearch;
   protected String search = "";
   private boolean canCloseWithKey;
   private long introStart;

   GuiBase() {
      super(Text.literal("JustUseThis"));
      String mode = ClickGuiModule.guiIntro.getSelected();
      if (mode.equals("Every Open") || mode.equals("Once") && !introPlayed) introStart = System.currentTimeMillis();
      introPlayed = true;
   }

   /** Draws the whole menu. */
   abstract void draw();

   /** The "Gui" choice this screen shows. */
   abstract String style();

   // ---- Canvas ------------------------------------------------------------------------------

   protected float vw() {
      return width / k;
   }

   protected float vh() {
      return height / k;
   }

   @Override
   public boolean shouldPause() {
      return false;
   }

   @Override
   public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {
      int alpha = (int) (ClickGuiModule.guiDim.getValue() * 2.55);
      context.fill(0, 0, width, height, alpha << 24);
   }

   @Override
   public void render(DrawContext context, int mouseX, int mouseY, float delta) {
      // The size is kept while dragging, so the size slider does not run away from the finger.
      if (!dragging) k = (float) (Math.min(width / 800.0F, height / 360.0F) * ClickGuiModule.guiScale.getValue());
      ctx = context;
      mx = mouseX / k;
      my = mouseY / k;
      hits.clear();
      regions.clear();
      resetClip();
      context.getMatrices().pushMatrix();
      context.getMatrices().scale(k, k);
      long elapsed = System.currentTimeMillis() - introStart;
      if (elapsed < INTRO_MS) intro(elapsed / (float) INTRO_MS);
      else draw();
      context.getMatrices().popMatrix();
   }

   private void intro(float t) {
      float cx = vw() / 2.0F, cy = vh() / 2.0F;
      round(0, 0, vw(), vh(), 0, 0xF2050505);
      float grow = ease(t / 0.4F);
      int size = Math.round(40 + 56 * grow);
      logo(cx - size / 2.0F, cy - 34 - size / 2.0F, size, (int) (255 * grow));
      String name = "JustUseThis";
      float x = cx - textWidth(name) * 1.1F;
      for (int i = 0; i < name.length(); i++) {
         float shown = ease((t - 0.25F - i * 0.025F) / 0.2F);
         String letter = String.valueOf(name.charAt(i));
         if (shown > 0.02F) scaled(letter, x, cy + 34 + (1 - shown) * 10, 2.2F, alpha(i < 7 ? TEXT : DIM, shown));
         x += textWidth(letter) * 2.2F;
      }
      float load = ease((t - 0.35F) / 0.55F);
      round(cx - 100, cy + 56, 200, 3, 1, 0xFF222222);
      round(cx - 100, cy + 56, 200 * load, 3, 1, 0xFFFFFFFF);
      String step = load < 0.35F ? "LOADING MODULES" : load < 0.8F ? "LOADING CONFIG" : "READY";
      small(step, cx - textWidth(step) * 0.4F, cy + 70, DIM);
   }

   private static float ease(float t) {
      t = Math.max(0.0F, Math.min(1.0F, t));
      return t * t * (3.0F - 2.0F * t);
   }

   // ---- Drawing -----------------------------------------------------------------------------

   static int alpha(int color, float amount) {
      int a = (int) ((color >>> 24) * Math.max(0.0F, Math.min(1.0F, amount)));
      return a << 24 | color & 0xFFFFFF;
   }

   /** A theme background colour with the chosen opacity. */
   static int bg(int rgb) {
      return (int) (ClickGuiModule.guiOpacity.getValue() * 2.55) << 24 | rgb;
   }

   static int solid(int rgb) {
      return 0xFF000000 | rgb;
   }

   static int accent() {
      return solid(ClickGuiModule.guiAccent.getRgb() & 0xFFFFFF);
   }

   /** Black or white, whichever reads on the accent colour. */
   static int onAccent() {
      int c = accent();
      return (c >> 16 & 255) * 299 + (c >> 8 & 255) * 587 + (c & 255) * 114 > 140000 ? 0xFF0A0A0A : 0xFFFFFFFF;
   }

   static int corner(int most) {
      return Math.min(most, (int) Math.round(ClickGuiModule.guiCorner.getValue()));
   }

   protected void round(float x, float y, float w, float h, int r, int color) {
      int x1 = Math.round(x), y1 = Math.round(y), x2 = Math.round(x + w), y2 = Math.round(y + h);
      if (x2 <= x1 || y2 <= y1) return;
      r = Math.max(0, Math.min(r, Math.min((x2 - x1) / 2, (y2 - y1) / 2)));
      ctx.fill(x1, y1 + r, x2, y2 - r, color);
      for (int row = 0; row < r; row++) {
         double up = r - row - 0.5;
         int inset = r - (int) Math.round(Math.sqrt(r * r - up * up));
         ctx.fill(x1 + inset, y1 + row, x2 - inset, y1 + row + 1, color);
         ctx.fill(x1 + inset, y2 - row - 1, x2 - inset, y2 - row, color);
      }
   }

   protected void box(float x, float y, float w, float h, int r, int fill, int border) {
      round(x, y, w, h, r, border);
      round(x + 1, y + 1, w - 2, h - 2, Math.max(0, r - 1), fill);
   }

   private static Text ui(String text) {
      return Text.literal(text).setStyle(UI);
   }

   protected float textWidth(String text) {
      return textRenderer.getWidth(ui(text));
   }

   protected void scaled(String text, float x, float centerY, float size, int color) {
      if ((color >>> 24) < 8) return;
      ctx.getMatrices().pushMatrix();
      ctx.getMatrices().translate(x, centerY);
      ctx.getMatrices().scale(size, size);
      ctx.drawText(textRenderer, ui(text), 0, -4, color, false);
      ctx.getMatrices().popMatrix();
   }

   protected void text(String text, float x, float centerY, int color) {
      scaled(text, x, centerY, 1.0F, color);
   }

   protected void small(String text, float x, float centerY, int color) {
      scaled(text, x, centerY, 0.8F, color);
   }

   protected String fit(String text, float width) {
      if (textWidth(text) <= width) return text;
      String cut = text;
      while (!cut.isEmpty() && textWidth(cut + "..") > width) cut = cut.substring(0, cut.length() - 1);
      return cut + "..";
   }

   /** A Font Awesome glyph centred on the point. */
   protected void icon(int glyph, float cx, float cy, int color) {
      Text mark = Text.literal(String.valueOf((char) glyph)).setStyle(ICONS);
      ctx.getMatrices().pushMatrix();
      ctx.getMatrices().translate(cx - textRenderer.getWidth(mark) / 2.0F, cy);
      ctx.drawText(textRenderer, mark, 0, -4, color, false);
      ctx.getMatrices().popMatrix();
   }

   protected void logo(float x, float y, int size, int alpha) {
      ctx.drawTexture(RenderPipelines.GUI_TEXTURED, LOGO, Math.round(x), Math.round(y), 0.0F, 0.0F, size, size, 64, 64, 64, 64,
            alpha << 24 | 0xFFFFFF);
   }

   protected void toggle(float x, float y, boolean on) {
      if (on) {
         round(x, y, 30, 17, 8, accent());
         round(x + 15, y + 2, 13, 13, 6, onAccent());
      } else {
         box(x, y, 30, 17, 8, 0xFF242424, 0xFF3A3A3A);
         round(x + 2, y + 2, 13, 13, 6, 0xFF8A8A8A);
      }
   }

   /** Segmented control. Returns its width. */
   protected float segments(float right, float y, String[] options, String chosen, java.util.function.Consumer<String> pick) {
      float total = 4;
      for (String option : options) total += textWidth(option) * 0.9F + 16;
      float x = right - total;
      round(x, y, total, 20, corner(8), 0xFF080808);
      x += 2;
      for (String option : options) {
         float w = textWidth(option) * 0.9F + 16;
         boolean on = option.equals(chosen);
         if (on) round(x, y + 2, w, 16, corner(6), accent());
         scaled(option, x + 8, y + 10, 0.9F, on ? onAccent() : DIM);
         hit(x, y, w, 20, () -> pick.accept(option));
         x += w;
      }
      return total;
   }

   // ---- Clickable areas ---------------------------------------------------------------------

   private void resetClip() {
      clipX = clipY = -10000;
      clipX2 = clipY2 = 100000;
   }

   /** Cuts drawing and clicking to the area and makes it scroll with a drag. */
   protected void beginScroll(float x, float y, float w, float h, Scroll scroll) {
      regions.add(new Region(x, y, w, h, scroll));
      clipX = x;
      clipY = y;
      clipX2 = x + w;
      clipY2 = y + h;
      ctx.enableScissor((int) x, (int) y, (int) (x + w), (int) (y + h));
   }

   protected void endScroll() {
      ctx.disableScissor();
      resetClip();
   }

   private Hit area(float x, float y, float w, float h) {
      Hit hit = new Hit();
      hit.x = Math.max(x, clipX);
      hit.y = Math.max(y, clipY);
      hit.w = Math.min(x + w, clipX2) - hit.x;
      hit.h = Math.min(y + h, clipY2) - hit.y;
      if (hit.w > 0 && hit.h > 0) hits.add(hit);
      return hit;
   }

   protected void hit(float x, float y, float w, float h, Runnable tap) {
      area(x, y, w, h).tap = tap;
   }

   protected void hit(float x, float y, float w, float h, Runnable tap, Runnable alt) {
      Hit hit = area(x, y, w, h);
      hit.tap = tap;
      hit.alt = alt;
   }

   /** An area that is grabbed and pulled, for moving and resizing. */
   protected void handle(float x, float y, float w, float h, Drag drag) {
      area(x, y, w, h).drag = drag;
   }

   protected boolean over(float x, float y, float w, float h) {
      return mx >= x && mx < x + w && my >= y && my < y + h;
   }

   protected void grip(float right, float bottom) {
      for (int i = 0; i < 3; i++) {
         for (int j = 0; j <= i; j++) round(right - 5 - j * 4, bottom - 5 - (i - j) * 4, 2, 2, 1, DIM);
      }
   }

   // ---- Modules -----------------------------------------------------------------------------

   static List<Module> modules(ModuleCategory category) {
      List<Module> list = new ArrayList<>();
      for (Object module : JtuClient.INSTANCE.getModuleManager().getModulesByCategory(category)) list.add((Module) module);
      return list;
   }

   static List<ModuleCategory> categories() {
      List<ModuleCategory> list = new ArrayList<>();
      for (ModuleCategory category : ModuleCategory.values()) if (!modules(category).isEmpty()) list.add(category);
      return list;
   }

   static int categoryIcon(ModuleCategory category) {
      return switch (category) {
         case COMBAT -> 0xf05b;
         case KOTH -> 0xf521;
         case MOVEMENT -> 0xf70c;
         case PLAYER -> 0xf007;
         case RENDER -> 0xf06e;
         case CLIENT -> 0xf390;
         default -> 0xf013;
      };
   }

   static int moduleIcon(Module module) {
      String name = module.getName();
      if (name.contains("Mace")) return 0xf6e3;
      if (name.contains("Crystal")) return 0xf3a5;
      if (name.contains("AI")) return 0xf544;
      if (name.contains("Shield") || name.contains("Armor") || name.contains("Totem")) return 0xf3ed;
      if (name.contains("Anchor")) return 0xf13d;
      if (name.contains("Aim")) return 0xf140;
      if (name.contains("Gap") || name.contains("Eat")) return 0xf5d1;
      if (name.contains("Crit")) return 0xf0e7;
      if (name.contains("Trigger")) return 0xf245;
      if (name.contains("Strafe") || name.contains("Spacing") || name.contains("Tap")) return 0xf362;
      if (name.contains("Wind") || name.contains("Pearl")) return 0xf72e;
      if (name.contains("Cart")) return 0xf07a;
      if (name.contains("Click Gui")) return 0xf009;
      return categoryIcon(module.getCategory());
   }

   static boolean favorite(Module module) {
      return GuiState.get().favorites.contains(module.getName());
   }

   static void toggleFavorite(Module module) {
      if (!GuiState.get().favorites.remove(module.getName())) GuiState.get().favorites.add(module.getName());
   }

   protected void star(float cx, float cy, boolean filled) {
      icon(0xf005, cx, cy, filled ? solid(ClickGuiModule.guiStar.getRgb() & 0xFFFFFF) : 0xFF3C3C3C);
   }

   // ---- Setting rows ------------------------------------------------------------------------

   private record Row(Setting setting, int part) {}

   private static List<Row> rows(Module module) {
      List<Row> rows = new ArrayList<>();
      for (Object object : module.getSettings()) {
         Setting setting = (Setting) object;
         if (module instanceof ClickGuiModule && !ClickGuiModule.menuSetting(setting)) continue;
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

   /** Draws the settings of a module downwards from y and returns the height used. */
   protected float settingRows(Module module, float x, float y, float w) {
      return settingRows(module, x, y, w, null);
   }

   /** The same, leaving out a setting the screen already shows some other way. */
   protected float settingRows(Module module, float x, float y, float w, Setting skip) {
      float top = y;
      for (Row row : rows(module)) {
         if (row.setting == skip) continue;
         boolean slider = slider(row);
         float h = slider ? 30 : 23;
         round(x, top, w, h, corner(8), over(x, top, w, h) ? solid(HOVER) : bg(CARD));
         Setting setting = row.setting;
         String name = setting.getName();
         float right = x + w - 7;
         if (slider) {
            double[] range = limits(row);
            float part = range[1] > range[0] ? (float) Math.max(0, Math.min(1, (range[2] - range[0]) / (range[1] - range[0]))) : 0;
            String label = setting instanceof ColorSetting ? new String[] {"Red", "Green", "Blue"}[row.part - 1]
                  : setting instanceof DoubleRangeSetting ? name + (row.part == 1 ? " min" : " max") : name;
            String value = range[2] == Math.rint(range[2]) ? String.valueOf((long) range[2]) : String.format(Locale.ROOT, "%.2f", range[2]);
            text(value, right - textWidth(value), top + 10, TEXT);
            text(fit(label, w - 24 - textWidth(value)), x + 8, top + 10, TEXT);
            float left = x + 8, span = w - 16;
            round(left, top + 21, span, 4, 2, solid(TRACK));
            round(left, top + 21, span * part, 4, 2, accent());
            round(left + span * part - 5, top + 18, 10, 10, 5, accent());
            Hit hit = area(x, top, w, h);
            hit.sideways = true;
            hit.drag = (px, py) -> slide(row, px, left, span);
         } else if (setting instanceof BooleanSetting b) {
            text(fit(name, w - 46), x + 8, top + h / 2, TEXT);
            toggle(right - 30, top + 3, b.isOn());
            hit(x, top, w, h, b::toggle, setting::reset);
         } else if (setting instanceof KeybindSetting keybind) {
            keybindRow(keybind, x, top, w, h);
         } else {
            String value = "";
            if (setting instanceof ChoiceSetting c) value = c.getSelected();
            else if (setting instanceof HotbarSlotSetting slot) value = "Slot " + slot.getSlot();
            else if (setting instanceof StringSetting string) value = string.getValue3() + (editing == setting ? "_" : "");
            else if (setting instanceof ColorSetting color) value = String.format("#%06X", color.getRgb() & 0xFFFFFF);
            value = fit(value, w / 2 - 16);
            float chip = textWidth(value) + 14;
            round(right - chip, top + 3, chip, h - 6, corner(6), solid(TRACK));
            text(value, right - chip + 7, top + h / 2, TEXT);
            if (setting instanceof ColorSetting color) round(right - chip - 16, top + 6, 11, 11, 3, solid(color.getRgb() & 0xFFFFFF));
            text(fit(name, w - chip - 34), x + 8, top + h / 2, TEXT);
            hit(x, top, w, h, () -> activate(setting), setting::reset);
         }
         top += h + 3;
      }
      return top - y;
   }

   private void keybindRow(KeybindSetting keybind, float x, float y, float w, float h) {
      float right = x + w - 7;
      hit(x, y, w, h, () -> activate(keybind), keybind::toggleHoldMode);
      if (keybind.allowsHoldMode() && w >= 180) {
         right -= segments(right + 4, y + 1.5F, new String[] {"Toggle", "Hold"}, keybind.isHoldMode() ? "Hold" : "Toggle",
               pick -> keybind.setHoldMode(pick.equals("Hold"))) + 4;
      }
      String value = fit(listening == keybind ? "press.." : key(keybind.getKeyCode()), w / 3);
      float chip = textWidth(value) + 14;
      round(right - chip, y + 3, chip, h - 6, corner(6), solid(TRACK));
      text(value, right - chip + 7, y + h / 2, TEXT);
      text(fit("Keybind", right - chip - x - 12), x + 8, y + h / 2, TEXT);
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

   private static void slide(Row row, float x, float left, float span) {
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

   private void activate(Setting setting) {
      if (setting instanceof ChoiceSetting c) {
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

   private static String key(int code) {
      if (code <= 0) return "None";
      if (code == 344) return "RShift";
      String name = org.lwjgl.glfw.GLFW.glfwGetKeyName(code, 0);
      return name != null ? name.toUpperCase(Locale.ROOT) : "Key " + code;
   }

   // ---- Input -------------------------------------------------------------------------------

   private Hit top(float x, float y) {
      for (int i = hits.size() - 1; i >= 0; i--) {
         if (hits.get(i).contains(x, y)) return hits.get(i);
      }
      return null;
   }

   @Override
   public boolean mouseClicked(Click click, boolean doubled) {
      if (System.currentTimeMillis() - introStart < INTRO_MS) {
         introStart = 0;
         return true;
      }
      float x = (float) click.x() / k, y = (float) click.y() / k;
      pressX = x;
      pressY = lastY = y;
      dragging = scrolling = false;
      editing = null;
      typingSearch = false;
      pressed = top(x, y);
      pressedOn(x, y);
      if (click.button() == 1 && pressed != null && pressed.alt != null) {
         pressed.alt.run();
         pressed = null;
         afterTap();
      }
      return true;
   }

   /** Lets a style bring the clicked window to the front. */
   void pressedOn(float x, float y) {}

   @Override
   public boolean mouseDragged(Click click, double offsetX, double offsetY) {
      float x = (float) click.x() / k, y = (float) click.y() / k;
      if (!dragging && !scrolling) {
         float dx = Math.abs(x - pressX), dy = Math.abs(y - pressY);
         if (pressed != null && pressed.drag != null && (pressed.sideways ? dx > 4 && dx >= dy : dx + dy > 3)) dragging = true;
         else if (dy > 5) scrolling = true;
      }
      if (dragging) {
         pressed.drag.to(x, y);
      } else if (scrolling) {
         for (int i = regions.size() - 1; i >= 0; i--) {
            Region r = regions.get(i);
            if (pressX >= r.x && pressX < r.x + r.w && pressY >= r.y && pressY < r.y + r.h) {
               r.scroll.offset += lastY - y;
               break;
            }
         }
      }
      lastY = y;
      return true;
   }

   @Override
   public boolean mouseReleased(Click click) {
      Hit hit = pressed;
      pressed = null;
      boolean moved = dragging || scrolling;
      dragging = scrolling = false;
      if (moved || hit == null || click.button() != 0) return true;
      if (hit.tap != null) hit.tap.run();
      else if (hit.sideways) hit.drag.to((float) click.x() / k, (float) click.y() / k);
      afterTap();
      return true;
   }

   /** The style can be changed from inside the menu; switch screens when that happens. */
   private void afterTap() {
      if (ClickGuiModule.guiReset.isOn()) {
         ClickGuiModule.guiReset.toggle();
         GuiState.get().resetLayout();
      }
      if (client.currentScreen == this && !ClickGuiModule.guiStyle.getSelected().equals(style())) ClickGuiModule.showMenu();
   }

   @Override
   public boolean mouseScrolled(double mouseX, double mouseY, double horizontal, double vertical) {
      float x = (float) mouseX / k, y = (float) mouseY / k;
      for (int i = regions.size() - 1; i >= 0; i--) {
         Region r = regions.get(i);
         if (x >= r.x && x < r.x + r.w && y >= r.y && y < r.y + r.h) {
            r.scroll.offset -= (float) vertical * 24;
            break;
         }
      }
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
      if (key == 259 && !search.isEmpty()) {
         search = search.substring(0, search.length() - 1);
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
      else search += (char) input.codepoint();
      return true;
   }

   @Override
   public void removed() {
      listening = null;
      GuiState.get().save();
      if (JtuClient.INSTANCE != null) JtuClientAccess.getINSTANCE().getProfileManager().updateState3("default", true);
      super.removed();
   }
}

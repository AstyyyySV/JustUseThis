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
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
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
   /** Font, icon and logo sizes baked into the assets; the closest to the real pixel size is used. */
   private static final float[] OVERSAMPLE = {1.0F, 1.1F, 1.2F, 1.3F, 1.4F, 1.5F, 1.6F, 1.7F, 1.8F, 1.9F, 2.0F, 2.1F, 2.2F, 2.3F, 2.4F, 2.5F, 2.6F, 2.7F, 2.8F, 2.9F, 3.0F, 3.25F, 3.5F, 3.75F, 4.0F, 4.5F, 5.0F};
   private static final int[] ICON_CELLS = {14, 16, 18, 20, 22, 24, 28, 32, 36, 44, 64, 96};
   private static final int[] LOGO_SIZES = {32, 44, 56, 66, 88, 128, 192, 256};
   private static final Style[] FONTS = new Style[OVERSAMPLE.length];
   private static final Style[] BOLD = new Style[OVERSAMPLE.length];
   private static final Style[] MONO = new Style[OVERSAMPLE.length];
   private static final Set<Integer> corners = new java.util.HashSet<>();
   /** The glyphs in the icon sheets, in sheet order. */
   private static final int[] GLYPHS = {0xe001, 0xe002, 0xe003, 0xe004, 0xe005, 0xe006, 0xe007, 0xe008, 0xe009, 0xe00a, 0xe00b, 0xe00c, 0xe00d, 0xe00e, 0xe00f, 0xe010, 0xe011, 0xe012, 0xe013, 0xe014, 0xf002, 0xf005, 0xf007, 0xf009, 0xf00d, 0xf013, 0xf05b, 0xf065, 0xf067, 0xf068, 0xf06e, 0xf07a, 0xf07b, 0xf0c7, 0xf0e7, 0xf11c, 0xf13d, 0xf140, 0xf245, 0xf362, 0xf390, 0xf3a5, 0xf3ed, 0xf521, 0xf544, 0xf5d1, 0xf6e3, 0xf70c, 0xf72e};
   /** Screen pixels per canvas unit. */
   private float pixels = 2.0F;
   private static final long INTRO_MS = 2200L;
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
   /** Where the canvas starts, for screens drawn on a fixed 800 by 360 sheet. */
   protected float ox, oy;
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

   boolean framed() {
      return false;
   }

   final void skipIntro() {
      introStart = 0;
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
      pixels = (float) (k * client.getWindow().getScaleFactor());
      ox = framed() ? Math.round((vw() - 800) / 2 * pixels) / pixels : 0;
      oy = framed() ? Math.round((vh() - 360) / 2 * pixels) / pixels : 0;
      mx = mouseX / k - ox;
      my = mouseY / k - oy;
      hits.clear();
      regions.clear();
      resetClip();
      context.getMatrices().pushMatrix();
      context.getMatrices().scale(k, k);
      context.getMatrices().translate(ox, oy);
      long elapsed = System.currentTimeMillis() - introStart;
      if (elapsed < INTRO_MS) intro(elapsed / (float) INTRO_MS);
      else draw();
      context.getMatrices().popMatrix();
   }

   private void intro(float t) {
      float cx = vw() / 2.0F, cy = vh() / 2.0F;
      // The whole screen lifts away at the end instead of cutting to the menu.
      float leave = ease((t - 0.86F) / 0.14F);
      if (leave > 0.0F) draw();
      float fade = 1.0F - leave;
      round(0, 0, vw(), vh(), 0, alpha(0xF6050506, fade));

      // Stars drifting out of the centre.
      for (int i = 0; i < 46; i++) {
         float seed = i * 0.6180339F % 1.0F, angle = i * 2.399963F;
         float way = (seed + t * (0.25F + seed * 0.35F)) % 1.0F;
         float radius = 34 + way * Math.max(vw(), vh()) * 0.55F;
         float shine = fade * ease(t / 0.25F) * (1.0F - way) * 0.8F;
         float size = 0.8F + seed * 1.4F;
         round(cx + (float) Math.cos(angle) * radius, cy - 30 + (float) Math.sin(angle) * radius * 0.6F, size, size, 1,
               alpha(0xFFFFFFFF, shine));
      }

      // Two arcs of dots turning around the logo while it loads.
      float spin = t * 5.5F, ring = ease((t - 0.08F) / 0.3F);
      for (int arc = 0; arc < 2; arc++) {
         for (int i = 0; i < 22; i++) {
            float a = spin * (arc == 0 ? 1.0F : -0.7F) + i * 0.11F + arc * 3.14159F;
            float radius = (arc == 0 ? 46 : 55) * (0.7F + 0.3F * ring);
            round(cx + (float) Math.cos(a) * radius - 1, cy - 34 + (float) Math.sin(a) * radius - 1, 2, 2, 1,
                  alpha(arc == 0 ? 0xFFFFFFFF : solid(ClickGuiModule.guiStar.getRgb() & 0xFFFFFF), fade * ring * i / 22.0F));
         }
      }

      float grow = ease(t / 0.35F);
      int size = Math.round(30 + 34 * grow + 3 * (float) Math.sin(t * 9.0F));
      logo(cx - size / 2.0F, cy - 34 - size / 2.0F, size, (int) (255 * grow * fade));

      String name = "JustUseThis";
      float x = cx - textWidth(name) * 1.1F;
      for (int i = 0; i < name.length(); i++) {
         float shown = ease((t - 0.2F - i * 0.022F) / 0.18F) * fade;
         String letter = String.valueOf(name.charAt(i));
         if (shown > 0.02F) scaled(letter, x, cy + 40 + (1 - shown) * 12, 2.2F, alpha(i < 7 ? TEXT : DIM, shown));
         x += textWidth(letter) * 2.2F;
      }

      float load = ease((t - 0.15F) / 0.68F);
      round(cx - 90, cy + 62, 180, 2, 1, alpha(0xFF232326, fade));
      round(cx - 90, cy + 62, 180 * load, 2, 1, alpha(0xFFFFFFFF, fade));
      round(cx - 93 + 180 * load, cy + 60, 6, 6, 3, alpha(0xFFFFFFFF, fade * (load < 1.0F ? 1.0F : 0.0F)));
      String step = load < 0.3F ? "LOADING MODULES" : load < 0.65F ? "LOADING SCRIPTS" : load < 1.0F ? "LOADING CONFIG" : "READY";
      String line = step + "  " + Math.round(load * 100) + "%";
      small(line, cx - textWidth(line) * 0.4F, cy + 78, alpha(DIM, fade));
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
      return (int) Math.round(ClickGuiModule.guiOpacity.getValue() * 2.55) << 24 | rgb;
   }

   static int solid(int rgb) {
      return 0xFF000000 | rgb;
   }

   static int accent() {
      return MenuTheme.raw(ClickGuiModule.guiAccent.getRgb());
   }

   /** Black or white, whichever reads on the accent colour. */
   static int onAccent() {
      int c = accent();
      return MenuTheme.raw((c >> 16 & 255) * 299 + (c >> 8 & 255) * 587 + (c & 255) * 114 > 140000 ? 0x0A0A0C : 0xFFFFFF);
   }

   static int corner(int most) {
      return Math.min(most, (int) Math.round(ClickGuiModule.guiCorner.getValue()));
   }

   /** A rounded rectangle drawn on real screen pixels, with smooth corners. */
   protected void round(float x, float y, float w, float h, int r, int color) {
      color = MenuTheme.tint(color);
      int x1 = Math.round(x * pixels), y1 = Math.round(y * pixels), x2 = Math.round((x + w) * pixels), y2 = Math.round((y + h) * pixels);
      if (x2 <= x1 || y2 <= y1) return;
      int radius = Math.max(0, Math.min(Math.round(r * pixels), Math.min((x2 - x1) / 2, (y2 - y1) / 2)));
      ctx.getMatrices().pushMatrix();
      ctx.getMatrices().scale(1.0F / pixels, 1.0F / pixels);
      if (radius == 0) {
         ctx.fill(x1, y1, x2, y2, color);
      } else {
         ctx.fill(x1, y1 + radius, x2, y2 - radius, color);
         ctx.fill(x1 + radius, y1, x2 - radius, y1 + radius, color);
         ctx.fill(x1 + radius, y2 - radius, x2 - radius, y2, color);
         Identifier circle = circle(radius);
         int size = radius * 2;
         ctx.drawTexture(RenderPipelines.GUI_TEXTURED, circle, x1, y1, 0, 0, radius, radius, size, size, color);
         ctx.drawTexture(RenderPipelines.GUI_TEXTURED, circle, x2 - radius, y1, radius, 0, radius, radius, size, size, color);
         ctx.drawTexture(RenderPipelines.GUI_TEXTURED, circle, x1, y2 - radius, 0, radius, radius, radius, size, size, color);
         ctx.drawTexture(RenderPipelines.GUI_TEXTURED, circle, x2 - radius, y2 - radius, radius, radius, radius, radius, size, size, color);
      }
      ctx.getMatrices().popMatrix();
   }

   /** An anti-aliased white circle of this radius in pixels, made once and kept. */
   private Identifier circle(int radius) {
      Identifier id = Identifier.of("jtu", "gui/circle" + radius);
      if (corners.add(radius)) {
         int size = radius * 2;
         NativeImage image = new NativeImage(size, size, false);
         for (int px = 0; px < size; px++) {
            for (int py = 0; py < size; py++) {
               double distance = Math.hypot(px + 0.5 - radius, py + 0.5 - radius);
               int cover = (int) Math.round(255 * Math.max(0.0, Math.min(1.0, radius - distance + 0.5)));
               image.setColorArgb(px, py, cover << 24 | 0xFFFFFF);
            }
         }
         client.getTextureManager().registerTexture(id, new NativeImageBackedTexture(() -> id.toString(), image));
      }
      return id;
   }

   protected void box(float x, float y, float w, float h, int r, int fill, int border) {
      round(x, y, w, h, r, border);
      round(x + 1, y + 1, w - 2, h - 2, Math.max(0, r - 1), fill);
   }

   private static int nearest(float[] values, float wanted) {
      int best = 0;
      for (int i = 1; i < values.length; i++) if (Math.abs(values[i] - wanted) < Math.abs(values[best] - wanted)) best = i;
      return best;
   }

   private static int nearest(int[] values, float wanted) {
      int best = 0;
      for (int i = 1; i < values.length; i++) if (Math.abs(values[i] - wanted) < Math.abs(values[best] - wanted)) best = i;
      return values[best];
   }

   /** The size nearest to the wanted one at which a font pixel is a screen pixel, so glyphs stay even. */
   private float fitted(float size) {
      float exact = OVERSAMPLE[nearest(OVERSAMPLE, pixels * size)] / pixels;
      return Math.abs(exact - size) < size * 0.09F ? exact : size;
   }

   /** Text in the font rendered for the pixel size it will have. */
   private Text ui(String text, float size) {
      int i = nearest(OVERSAMPLE, pixels * size);
      if (FONTS[i] == null) FONTS[i] = Style.EMPTY.withFont(new StyleSpriteSource.Font(Identifier.of("jtu", "ui" + i)));
      return Text.literal(text).setStyle(FONTS[i]);
   }

   protected float textWidth(String text) {
      return textRenderer.getWidth(ui(text, 1.0F));
   }

   private float snap(float value) {
      return Math.round(value * pixels) / pixels;
   }

   protected void scaled(String text, float x, float centerY, float size, int color) {
      draw(ui(text, size), x, centerY, size, color);
   }

   private void draw(Text text, float x, float centerY, float size, int color) {
      size = fitted(size);
      color = MenuTheme.tint(color);
      if ((color >>> 24) < 8) return;
      ctx.getMatrices().pushMatrix();
      ctx.getMatrices().translate(snap(x), snap(centerY - 4 * size));
      ctx.getMatrices().scale(size, size);
      ctx.drawText(textRenderer, text, 0, 0, color, false);
      ctx.getMatrices().popMatrix();
   }

   private Text face(String prefix, Style[] cache, String text, float size) {
      int i = nearest(OVERSAMPLE, pixels * size);
      if (cache[i] == null) cache[i] = Style.EMPTY.withFont(new StyleSpriteSource.Font(Identifier.of("jtu", prefix + i)));
      return Text.literal(text).setStyle(cache[i]);
   }

   // Mockup units: size in CSS pixels, y is the top of a line of size + 3.

   protected void label(String text, float x, float top, float px, int color) {
      draw(ui(text, px / 11), x, top + (px + 3) / 2, px / 11, color);
   }

   protected void bold(String text, float x, float top, float px, int color) {
      draw(face("ub", BOLD, text, px / 11), x, top + (px + 3) / 2, px / 11, color);
   }

   protected void mono(String text, float x, float top, float px, int color) {
      draw(face("um", MONO, text, px / 11), x, top + (px + 3) / 2, px / 11, color);
   }

   protected float labelWidth(String text, float px) {
      return textRenderer.getWidth(ui(text, px / 11)) * fitted(px / 11);
   }

   protected float boldWidth(String text, float px) {
      return textRenderer.getWidth(face("ub", BOLD, text, px / 11)) * fitted(px / 11);
   }

   protected float monoWidth(String text, float px) {
      return textRenderer.getWidth(face("um", MONO, text, px / 11)) * fitted(px / 11);
   }

   protected String cut(String text, float width, float px) {
      if (labelWidth(text, px) <= width) return text;
      String cut = text;
      while (!cut.isEmpty() && labelWidth(cut + "..", px) > width) cut = cut.substring(0, cut.length() - 1);
      return cut + "..";
   }

   /** A Lucide glyph of the mockup size, top left at (x, y). */
   protected void glyph(int glyph, float x, float y, float size, int color) {
      icon(glyph, x + size / 2, y + size / 2, size / 0.9F, color);
   }

   /** A pill button. Kind 1 is filled with the accent, 2 is the red outline, 0 the grey outline. */
   protected void button(float x, float y, float w, float h, String name, int glyph, int kind, Runnable tap) {
      boolean over = over(x, y, w, h);
      int under = over ? 0xFF1C1C22 : 0xFF0F0F13;
      if (kind == 1) round(x, y, w, h, 99, accent());
      else box(x, y, w, h, 99, under, kind == 2 ? 0xFF4A1C27 : 0xFF2A2A32);
      int ink = kind == 1 ? onAccent() : kind == 2 ? 0xFFFF5C76 : 0xFFC4C4CA;
      float wide = labelWidth(name, 8.5F) + (glyph != 0 ? 15 : 0), at = x + (w - wide) / 2;
      if (glyph != 0) {
         glyph(glyph, at, y + h / 2 - 5, 10, ink);
         at += 15;
      }
      label(name, at, y + h / 2 - 5.75F, 8.5F, ink);
      hit(x, y, w, h, tap);
   }

   /** The rounded text box of the menu pages. Typing goes into the search text. */
   protected void input(float x, float y, float w, int glyph, String hint) {
      box(x, y, w, 26, 99, 0xFF08080A, typingSearch ? 0xFF4A4A55 : 0xFF26262D);
      glyph(glyph, x + 10, y + 8, 10, 0xFF6F6F78);
      String shown = search.isEmpty() ? (typingSearch ? "_" : hint) : search + (typingSearch ? "_" : "");
      label(cut(shown, w - 36, 8.5F), x + 27, y + 7, 8.5F, search.isEmpty() ? 0xFF6F6F78 : 0xFFF4F4F2);
      hit(x, y, w, 26, () -> typingSearch = true);
   }

   /** The 24 by 13 switch used inside the menu pages. */
   protected void pip(float x, float y, boolean on) {
      round(x, y, 24, 13, 99, on ? accent() : 0xFF222228);
      round(x + (on ? 13.5F : 2.5F), y + 2.5F, 8, 8, 99, on ? onAccent() : 0xFF70707A);
   }

   protected void dashed(float x, float y, float w, float h, int color) {
      for (float at = x + 3; at < x + w - 3; at += 6) {
         round(at, y, Math.min(3, x + w - 3 - at), 0.8F, 0, color);
         round(at, y + h - 0.8F, Math.min(3, x + w - 3 - at), 0.8F, 0, color);
      }
      for (float at = y + 3; at < y + h - 3; at += 6) {
         round(x, at, 0.8F, Math.min(3, y + h - 3 - at), 0, color);
         round(x + w - 0.8F, at, 0.8F, Math.min(3, y + h - 3 - at), 0, color);
      }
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

   /** A Font Awesome glyph centred on the point, copied pixel for pixel from the closest icon sheet. */
   protected void icon(int glyph, float cx, float cy, int color) {
      icon(glyph, cx, cy, 11.0F, color);
   }

   /** The same, at another size in canvas units. */
   protected void icon(int glyph, float cx, float cy, float size, int color) {
      int index = 0;
      while (index < GLYPHS.length && GLYPHS[index] != glyph) index++;
      if (index == GLYPHS.length) return;
      color = MenuTheme.tint(color);
      int cell = nearest(ICON_CELLS, pixels * size);
      int rows = (GLYPHS.length + 7) / 8;
      ctx.getMatrices().pushMatrix();
      ctx.getMatrices().scale(1.0F / pixels, 1.0F / pixels);
      ctx.drawTexture(RenderPipelines.GUI_TEXTURED, Identifier.of("jtu", "textures/gui/icons" + cell + ".png"),
            Math.round(cx * pixels - cell / 2.0F), Math.round(cy * pixels - cell / 2.0F),
            index % 8 * cell, index / 8 * cell, cell, cell, cell * 8, cell * rows, color);
      ctx.getMatrices().popMatrix();
   }

   private static final int[] ART_SIZES = {273, 364, 455, 546};
   private static final java.util.Map<String, Boolean> pictures = new java.util.HashMap<>();

   /** The line art of a module, 182 by 62 units. False if it has none. */
   protected boolean picture(String name, float x, float y, int color) {
      String slug = name.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "_");
      if (!pictures.computeIfAbsent(slug, key -> client.getResourceManager()
            .getResource(Identifier.of("jtu", "textures/gui/art/" + key + "_364.png")).isPresent())) return false;
      int wanted = Math.round(182 * pixels), art = nearest(ART_SIZES, wanted);
      ctx.getMatrices().pushMatrix();
      ctx.getMatrices().scale(1.0F / pixels, 1.0F / pixels);
      ctx.drawTexture(RenderPipelines.GUI_TEXTURED, Identifier.of("jtu", "textures/gui/art/" + slug + "_" + art + ".png"),
            Math.round(x * pixels), Math.round(y * pixels), 0.0F, 0.0F, wanted, Math.round(62 * pixels), art, art * 62 / 182,
            art, art * 62 / 182, MenuTheme.tint(color));
      ctx.getMatrices().popMatrix();
      return true;
   }

   private static final int[] MARK_SIZES = {32, 44, 66, 88};

   /** The plain star, without the badge of the loading screen. */
   protected void mark(float x, float y, float size) {
      int wanted = Math.round(size * pixels), art = nearest(MARK_SIZES, wanted);
      ctx.getMatrices().pushMatrix();
      ctx.getMatrices().scale(1.0F / pixels, 1.0F / pixels);
      ctx.drawTexture(RenderPipelines.GUI_TEXTURED, Identifier.of("jtu", "textures/gui/mark_" + art + ".png"),
            Math.round(x * pixels), Math.round(y * pixels), 0.0F, 0.0F, wanted, wanted, art, art, art, art, MenuTheme.tint(0xFFF4F4F2));
      ctx.getMatrices().popMatrix();
   }

   protected void logo(float x, float y, int size, int alpha) {
      int wanted = Math.round(size * pixels);
      int art = nearest(LOGO_SIZES, wanted);
      ctx.getMatrices().pushMatrix();
      ctx.getMatrices().scale(1.0F / pixels, 1.0F / pixels);
      ctx.drawTexture(RenderPipelines.GUI_TEXTURED, Identifier.of("jtu", "textures/gui/logo" + art + ".png"),
            Math.round(x * pixels), Math.round(y * pixels), 0.0F, 0.0F, wanted, wanted, art, art, art, art,
            MenuTheme.tint(alpha << 24 | 0xF4F4F2));
      ctx.getMatrices().popMatrix();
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
      // Favourites come first; the sort is stable, so the rest keeps its order.
      list.sort(java.util.Comparator.comparing(module -> !favorite(module)));
      return list;
   }

   static List<ModuleCategory> categories() {
      List<ModuleCategory> list = new ArrayList<>();
      for (ModuleCategory category : ModuleCategory.values()) if (!modules(category).isEmpty()) list.add(category);
      return list;
   }

   static int categoryIcon(ModuleCategory category) {
      return switch (category) {
         case COMBAT -> 0xe002;
         case SCRIPTS -> 0xe014;
         case MOVEMENT -> 0xf70c;
         case PLAYER -> 0xf007;
         case RENDER -> 0xf06e;
         case CLIENT -> 0xf390;
         default -> 0xf013;
      };
   }

   static int moduleIcon(Module module) {
      return ModuleArt.icon(module);
   }

   static boolean favorite(Module module) {
      return GuiState.get().favorites.contains(module.getName());
   }

   static void toggleFavorite(Module module) {
      if (!GuiState.get().favorites.remove(module.getName())) GuiState.get().favorites.add(module.getName());
   }

   protected void star(float cx, float cy, boolean filled) {
      icon(0xf005, cx, cy, filled ? MenuTheme.raw(ClickGuiModule.guiStar.getRgb()) : 0xFF3C3C3C);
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
            if (setting instanceof ColorSetting color) round(right - chip - 16, top + 6, 11, 11, 3, MenuTheme.raw(color.getRgb()));
            text(fit(name, w - chip - 34), x + 8, top + h / 2, TEXT);
            hit(x, top, w, h, () -> activate(setting), setting::reset);
         }
         top += h + 3;
      }
      return top - y;
   }

   /** The tight rows of the designs: no boxes, small text, small switches. Returns the height used. */
   protected float compactRows(Module module, float x, float y, float w, Setting skip) {
      float top = y;
      for (Row row : rows(module)) {
         if (row.setting == skip) continue;
         Setting setting = row.setting;
         if (slider(row)) {
            double[] range = limits(row);
            float part = range[1] > range[0] ? (float) Math.max(0, Math.min(1, (range[2] - range[0]) / (range[1] - range[0]))) : 0;
            String name = setting instanceof ColorSetting ? new String[] {"Red", "Green", "Blue"}[row.part - 1]
                  : setting instanceof DoubleRangeSetting ? setting.getName() + (row.part == 1 ? " min" : " max") : setting.getName();
            String value = range[2] == Math.rint(range[2]) ? String.valueOf((long) range[2]) : String.format(Locale.ROOT, "%.2f", range[2]);
            label(cut(name, w - labelWidth(value, 7.5F) - 8, 7.5F), x, top, 7.5F, 0xFFA8A8B0);
            label(value, x + w - labelWidth(value, 7.5F), top, 7.5F, 0xFFF4F4F2);
            round(x, top + 12, w, 2.5F, 99, 0xFF26262D);
            round(x, top + 12, w * part, 2.5F, 99, accent());
            round(x + w * part - 3.5F, top + 9.75F, 7, 7, 99, accent());
            Hit hit = area(x - 4, top, w + 8, 19);
            hit.sideways = true;
            float left = x;
            hit.drag = (px, py) -> slide(row, px, left, w);
            top += 20;
            continue;
         }
         if (setting instanceof BooleanSetting b) {
            label(cut(setting.getName(), w - 30, 7.5F), x, top + 2, 7.5F, 0xFFA8A8B0);
            pip(x + w - 24, top + 1, b.isOn());
            hit(x, top, w, 16, b::toggle, setting::reset);
         } else {
            String value = "";
            if (setting instanceof ChoiceSetting c) value = "‹ " + c.getSelected() + " ›";
            else if (setting instanceof HotbarSlotSetting slot) value = "Slot " + slot.getSlot();
            else if (setting instanceof StringSetting string) value = string.getValue3() + (editing == setting ? "_" : "");
            else if (setting instanceof ColorSetting color) value = String.format("#%06X", color.getRgb() & 0xFFFFFF);
            else if (setting instanceof KeybindSetting keybind) value = listening == keybind ? "press.." : key(keybind.getKeyCode());
            value = cut(value, w / 2, 7.5F);
            float chip = labelWidth(value, 7.5F) + 14;
            round(x + w - chip, top + 1, chip, 13, 5, 0xFF222229);
            label(value, x + w - chip + 7, top + 2, 7.5F, 0xFFF4F4F2);
            if (setting instanceof ColorSetting color) round(x + w - chip - 14, top + 3, 9, 9, 3, MenuTheme.raw(color.getRgb()));
            label(cut(setting.getName(), w - chip - 20, 7.5F), x, top + 2, 7.5F, 0xFFA8A8B0);
            hit(x, top, w, 16, () -> activate(setting), setting::reset);
         }
         top += 16;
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
      float x = (float) click.x() / k - ox, y = (float) click.y() / k - oy;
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
      float x = (float) click.x() / k - ox, y = (float) click.y() / k - oy;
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
      else if (hit.sideways) hit.drag.to((float) click.x() / k - ox, (float) click.y() / k - oy);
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
      float x = (float) mouseX / k - ox, y = (float) mouseY / k - oy;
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

package com.mathelord.eclipse.hud;

import com.mathelord.eclipse.EclipseAddon;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.settings.EnumSetting.Builder;
import meteordevelopment.meteorclient.systems.hud.Alignment;
import meteordevelopment.meteorclient.systems.hud.Hud;
import meteordevelopment.meteorclient.systems.hud.HudElement;
import meteordevelopment.meteorclient.systems.hud.HudElementInfo;
import meteordevelopment.meteorclient.systems.hud.HudRenderer;
import meteordevelopment.meteorclient.systems.hud.XAnchor;
import meteordevelopment.meteorclient.systems.hud.YAnchor;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.systems.modules.Modules;
import meteordevelopment.meteorclient.utils.render.color.Color;
import meteordevelopment.meteorclient.utils.render.color.SettingColor;

public class ArrayListHud extends HudElement {
   public static final HudElementInfo<ArrayListHud> INFO = new HudElementInfo(
      EclipseAddon.HUD_GROUP, "array-list", "Shows active modules as a right-anchored staircase list with accent bar.", ArrayListHud::new
   );
   private static final Color TEXT_SHADOW_COLOR = new Color(0, 0, 0, 170);
   private static final String[] PREVIEW_NAMES = new String[]{"AutoClicker", "CrystalAura", "AutoTotem", "KillAura", "FastPlace"};
   private static final String[] PREVIEW_INFO = new String[]{"17-20cps", null, null, "legit", null};
   private final SettingGroup sgGeneral = this.settings.getDefaultGroup();
   private final SettingGroup sgScale = this.settings.createGroup("Scale");
   private final SettingGroup sgStyle = this.settings.createGroup("Style");
   private final SettingGroup sgPalette = this.settings.createGroup("Palette");
   private final List<ArrayListHud.RowEntry> rows = new ArrayList<>();
   private double layoutScale = 1.0;
   private double infoScale = 1.0;
   private boolean layoutShadow = true;
   private int rowHeight;
   private int textHeight;
   private int infoTextHeight;
   private int padTop;
   private int padLeft;
   private int padRight;
   private int accentWidth;
   private final Setting<ArrayListHud.SortMode> sort = this.sgGeneral
      .add(
         ((Builder)((Builder)((Builder)new Builder().name("sort")).description("Sort order for module rows.")).defaultValue(ArrayListHud.SortMode.WidthDesc))
            .build()
      );
   private final Setting<Boolean> showInfoText = this.sgGeneral
      .add(
         ((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)new meteordevelopment.meteorclient.settings.BoolSetting.Builder()
                     .name("show-info-text"))
                  .description("Show module info text (e.g. '17-20cps') next to the module name."))
               .defaultValue(true))
            .build()
      );
   private final Setting<Boolean> shadow = this.sgGeneral
      .add(
         ((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)new meteordevelopment.meteorclient.settings.BoolSetting.Builder()
                     .name("shadow"))
                  .description("Renders text with a shadow."))
               .defaultValue(true))
            .build()
      );
   private final Setting<Alignment> alignment = this.sgGeneral
      .add(
         ((Builder)((Builder)((Builder)new Builder().name("alignment")).description("Horizontal row alignment. Auto follows the Meteor HUD anchor."))
               .defaultValue(Alignment.Auto))
            .build()
      );
   private final Setting<Boolean> customScale = this.sgScale
      .add(
         ((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)new meteordevelopment.meteorclient.settings.BoolSetting.Builder()
                     .name("custom-scale"))
                  .description("Uses a custom HUD scale for this element."))
               .defaultValue(false))
            .build()
      );
   private final Setting<Double> scale = this.sgScale
      .add(
         ((meteordevelopment.meteorclient.settings.DoubleSetting.Builder)((meteordevelopment.meteorclient.settings.DoubleSetting.Builder)((meteordevelopment.meteorclient.settings.DoubleSetting.Builder)new meteordevelopment.meteorclient.settings.DoubleSetting.Builder()
                     .name("scale"))
                  .description("Custom HUD scale."))
               .defaultValue(1.0)
               .min(0.5)
               .sliderRange(0.5, 2.0)
               .visible(this.customScale::get))
            .build()
      );
   private final Setting<Double> bgOpacity = this.sgStyle
      .add(
         ((meteordevelopment.meteorclient.settings.DoubleSetting.Builder)((meteordevelopment.meteorclient.settings.DoubleSetting.Builder)new meteordevelopment.meteorclient.settings.DoubleSetting.Builder()
                  .name("background-opacity"))
               .description("Alpha of the row background."))
            .defaultValue(0.35)
            .range(0.0, 1.0)
            .sliderRange(0.0, 1.0)
            .build()
      );
   private final Setting<Integer> accentBarWidth = this.sgStyle
      .add(
         ((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)new meteordevelopment.meteorclient.settings.IntSetting.Builder()
                     .name("accent-bar-width"))
                  .description("Pixel width of the right-side colored bar (0 = off)."))
               .defaultValue(3))
            .range(0, 6)
            .sliderRange(0, 6)
            .build()
      );
   private final Setting<Integer> maxCornerRadius = this.sgStyle
      .add(
         ((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)new meteordevelopment.meteorclient.settings.IntSetting.Builder()
                     .name("max-corner-radius"))
                  .description("Cap for left-side corner rounding in pixels."))
               .defaultValue(8))
            .range(0, 16)
            .sliderRange(0, 16)
            .build()
      );
   private final Setting<SettingColor> textColor = this.sgStyle
      .add(
         ((meteordevelopment.meteorclient.settings.ColorSetting.Builder)((meteordevelopment.meteorclient.settings.ColorSetting.Builder)new meteordevelopment.meteorclient.settings.ColorSetting.Builder()
                  .name("text-color"))
               .description("Module name text color."))
            .defaultValue(new SettingColor(255, 255, 255, 255))
            .build()
      );
   private final Setting<SettingColor> infoColor = this.sgStyle
      .add(
         ((meteordevelopment.meteorclient.settings.ColorSetting.Builder)((meteordevelopment.meteorclient.settings.ColorSetting.Builder)new meteordevelopment.meteorclient.settings.ColorSetting.Builder()
                  .name("info-color"))
               .description("Info text color (e.g. '17-20cps')."))
            .defaultValue(new SettingColor(154, 217, 255, 255))
            .build()
      );
   private final Setting<ArrayListHud.ColorMode> colorMode = this.sgPalette
      .add(
         ((Builder)((Builder)((Builder)new Builder().name("color-mode")).description("Static uses the accent palette; Rainbow cycles through hues."))
               .defaultValue(ArrayListHud.ColorMode.Static))
            .build()
      );
   private final Setting<Double> rainbowSpeed = this.sgPalette
      .add(
         ((meteordevelopment.meteorclient.settings.DoubleSetting.Builder)((meteordevelopment.meteorclient.settings.DoubleSetting.Builder)((meteordevelopment.meteorclient.settings.DoubleSetting.Builder)new meteordevelopment.meteorclient.settings.DoubleSetting.Builder()
                     .name("rainbow-speed"))
                  .description("How fast the rainbow cycles (cycles per second)."))
               .defaultValue(0.5)
               .min(0.05)
               .sliderRange(0.05, 3.0)
               .visible(() -> this.colorMode.get() == ArrayListHud.ColorMode.Rainbow))
            .build()
      );
   private final Setting<Double> rainbowSaturation = this.sgPalette
      .add(
         ((meteordevelopment.meteorclient.settings.DoubleSetting.Builder)((meteordevelopment.meteorclient.settings.DoubleSetting.Builder)((meteordevelopment.meteorclient.settings.DoubleSetting.Builder)new meteordevelopment.meteorclient.settings.DoubleSetting.Builder()
                     .name("rainbow-saturation"))
                  .description("Saturation of the rainbow colors."))
               .defaultValue(0.65)
               .range(0.0, 1.0)
               .sliderRange(0.0, 1.0)
               .visible(() -> this.colorMode.get() == ArrayListHud.ColorMode.Rainbow))
            .build()
      );
   private final Setting<SettingColor> accent1 = this.sgPalette
      .add(
         ((meteordevelopment.meteorclient.settings.ColorSetting.Builder)((meteordevelopment.meteorclient.settings.ColorSetting.Builder)new meteordevelopment.meteorclient.settings.ColorSetting.Builder()
                  .name("accent-1"))
               .defaultValue(new SettingColor(85, 204, 255, 255))
               .visible(() -> this.colorMode.get() == ArrayListHud.ColorMode.Static))
            .build()
      );
   private final Setting<SettingColor> accent2 = this.sgPalette
      .add(
         ((meteordevelopment.meteorclient.settings.ColorSetting.Builder)((meteordevelopment.meteorclient.settings.ColorSetting.Builder)new meteordevelopment.meteorclient.settings.ColorSetting.Builder()
                  .name("accent-2"))
               .defaultValue(new SettingColor(119, 170, 255, 255))
               .visible(() -> this.colorMode.get() == ArrayListHud.ColorMode.Static))
            .build()
      );
   private final Setting<SettingColor> accent3 = this.sgPalette
      .add(
         ((meteordevelopment.meteorclient.settings.ColorSetting.Builder)((meteordevelopment.meteorclient.settings.ColorSetting.Builder)new meteordevelopment.meteorclient.settings.ColorSetting.Builder()
                  .name("accent-3"))
               .defaultValue(new SettingColor(153, 170, 255, 255))
               .visible(() -> this.colorMode.get() == ArrayListHud.ColorMode.Static))
            .build()
      );
   private final Setting<SettingColor> accent4 = this.sgPalette
      .add(
         ((meteordevelopment.meteorclient.settings.ColorSetting.Builder)((meteordevelopment.meteorclient.settings.ColorSetting.Builder)new meteordevelopment.meteorclient.settings.ColorSetting.Builder()
                  .name("accent-4"))
               .defaultValue(new SettingColor(187, 187, 255, 255))
               .visible(() -> this.colorMode.get() == ArrayListHud.ColorMode.Static))
            .build()
      );
   private final Setting<SettingColor> accent5 = this.sgPalette
      .add(
         ((meteordevelopment.meteorclient.settings.ColorSetting.Builder)((meteordevelopment.meteorclient.settings.ColorSetting.Builder)new meteordevelopment.meteorclient.settings.ColorSetting.Builder()
                  .name("accent-5"))
               .defaultValue(new SettingColor(204, 204, 255, 255))
               .visible(() -> this.colorMode.get() == ArrayListHud.ColorMode.Static))
            .build()
      );
   private final Setting<SettingColor> accent6 = this.sgPalette
      .add(
         ((meteordevelopment.meteorclient.settings.ColorSetting.Builder)((meteordevelopment.meteorclient.settings.ColorSetting.Builder)new meteordevelopment.meteorclient.settings.ColorSetting.Builder()
                  .name("accent-6"))
               .defaultValue(new SettingColor(221, 221, 255, 255))
               .visible(() -> this.colorMode.get() == ArrayListHud.ColorMode.Static))
            .build()
      );

   public ArrayListHud() {
      super(INFO);
   }

   public void tick(HudRenderer renderer) {
      this.updateLayout(renderer);
   }

   public void render(HudRenderer renderer) {
      this.updateLayout(renderer);
      this.updatePos();
      if (!this.rows.isEmpty()) {
         int bgAlpha = (int)Math.round((Double)this.bgOpacity.get() * 255.0);
         Color bgColor = new Color(0, 0, 0, bgAlpha);
         SettingColor[] palette = new SettingColor[]{
            (SettingColor)this.accent1.get(),
            (SettingColor)this.accent2.get(),
            (SettingColor)this.accent3.get(),
            (SettingColor)this.accent4.get(),
            (SettingColor)this.accent5.get(),
            (SettingColor)this.accent6.get()
         };
         this.updateColors(palette);
         SettingColor moduleTextColor = (SettingColor)this.textColor.get();
         SettingColor moduleInfoColor = (SettingColor)this.infoColor.get();
         int maxR = (Integer)this.maxCornerRadius.get();
         int total = this.rows.size();
         boolean accentOnRight = this.isRightAnchored();
         int rowY = this.y;

         for (int i = 0; i < this.rows.size(); i++) {
            ArrayListHud.RowEntry row = this.rows.get(i);
            int prevW = i > 0 ? this.rows.get(i - 1).width : 0;
            int nextW = i < this.rows.size() - 1 ? this.rows.get(i + 1).width : 0;
            double tlR = this.computeRadius(row.width - prevW, this.layoutScale, maxR);
            double blR = this.computeRadius(row.width - nextW, this.layoutScale, maxR);
            int rowX = this.x + this.snap(this.alignX(row.width, (Alignment)this.alignment.get()));
            int bgWidth = row.width - this.accentWidth;
            Color rowAccent = this.accentColor(i, total, palette);
            int bgX = accentOnRight ? rowX : rowX + this.accentWidth;
            int accentX = accentOnRight ? rowX + bgWidth : rowX;
            if (bgAlpha > 0 && bgWidth > 0) {
               this.drawSideRoundedQuad(renderer, bgX, rowY, bgWidth, this.rowHeight, tlR, blR, accentOnRight, bgColor);
            }

            if (this.accentWidth > 0) {
               renderer.quad(accentX, rowY, this.accentWidth, this.rowHeight, rowAccent);
            }

            int textX = bgX + this.padLeft;
            int textY = rowY + this.padTop;
            this.drawText(renderer, row.name, textX, textY, moduleTextColor, this.layoutScale);
            if (row.info != null) {
               int infoY = rowY + (this.rowHeight - this.infoTextHeight) / 2;
               this.drawText(renderer, row.info, textX + row.nameWidth + row.infoGap, infoY, moduleInfoColor, this.infoScale);
            }

            rowY += this.rowHeight;
         }
      }
   }

   private void updateLayout(HudRenderer renderer) {
      this.layoutScale = this.getScale();
      this.infoScale = this.layoutScale;
      this.layoutShadow = (Boolean)this.shadow.get();
      this.textHeight = this.snapCeil(renderer.textHeight(false, this.layoutScale));
      this.infoTextHeight = this.snapCeil(renderer.textHeight(false, this.infoScale));
      this.padTop = this.snapScaled(2.0, this.layoutScale);
      int padBottom = this.snapScaled(2.0, this.layoutScale);
      this.padLeft = this.snapScaled(10.0, this.layoutScale);
      this.padRight = this.snapScaled(8.0, this.layoutScale);
      this.accentWidth = Math.max(0, this.snap(((Integer)this.accentBarWidth.get()).intValue() * this.layoutScale));
      this.rowHeight = this.padTop + Math.max(this.textHeight, this.infoTextHeight) + padBottom;
      this.rows.clear();
      this.rows.addAll(this.buildRows(renderer));
      if (this.rows.isEmpty()) {
         this.setSize(0.0, 0.0);
      } else {
         this.sortRows(this.rows);
         int maxWidth = 0;

         for (ArrayListHud.RowEntry row : this.rows) {
            maxWidth = Math.max(maxWidth, row.width);
         }

         this.setSize(maxWidth, this.rows.size() * this.rowHeight);
      }
   }

   private Color accentColor(int index, int total, SettingColor[] palette) {
      if (this.colorMode.get() == ArrayListHud.ColorMode.Rainbow) {
         float speed = ((Double)this.rainbowSpeed.get()).floatValue();
         float sat = ((Double)this.rainbowSaturation.get()).floatValue();
         float hue = (float)((System.currentTimeMillis() / 1000.0 * speed + (double)index / Math.max(total, 1)) % 1.0);
         int rgb = java.awt.Color.HSBtoRGB(hue, sat, 1.0F);
         return new Color(rgb >> 16 & 0xFF, rgb >> 8 & 0xFF, rgb & 0xFF, 255);
      } else {
         return palette[index % palette.length];
      }
   }

   private void updateColors(SettingColor[] palette) {
      ((SettingColor)this.textColor.get()).update();
      ((SettingColor)this.infoColor.get()).update();

      for (SettingColor color : palette) {
         color.update();
      }
   }

   private List<ArrayListHud.RowEntry> buildRows(HudRenderer renderer) {
      List<ArrayListHud.RowEntry> entries = new ArrayList<>();

      for (Module module : Modules.get().getActive()) {
         String infoStr = this.showInfoText.get() ? module.getInfoString() : null;
         String info = infoStr != null && !infoStr.isBlank() ? infoStr : null;
         entries.add(this.makeEntry(renderer, module.title, info));
      }

      if (entries.isEmpty() && this.isInEditor()) {
         for (int i = 0; i < PREVIEW_NAMES.length; i++) {
            String info = this.showInfoText.get() ? PREVIEW_INFO[i] : null;
            entries.add(this.makeEntry(renderer, PREVIEW_NAMES[i], info));
         }
      }

      return entries;
   }

   private ArrayListHud.RowEntry makeEntry(HudRenderer renderer, String name, String info) {
      int nameWidth = this.snapCeil(renderer.textWidth(name, false, this.layoutScale));
      int infoWidth = info != null ? this.snapCeil(renderer.textWidth(info, false, this.infoScale)) : 0;
      int infoGap = info != null ? this.snapScaled(4.0, this.layoutScale) : 0;
      int width = this.padLeft + nameWidth + infoGap + infoWidth + this.padRight + this.accentWidth;
      return new ArrayListHud.RowEntry(name, info, nameWidth, infoGap, width);
   }

   private void sortRows(List<ArrayListHud.RowEntry> rows) {
      switch ((ArrayListHud.SortMode)this.sort.get()) {
         case WidthDesc:
            rows.sort(Comparator.<ArrayListHud.RowEntry>comparingDouble(r -> r.width).reversed());
            break;
         case WidthAsc:
            rows.sort(Comparator.comparingDouble(r -> r.width));
            break;
         case Alphabetical:
            rows.sort(Comparator.comparing(r -> r.name, String.CASE_INSENSITIVE_ORDER));
         case None:
      }
   }

   private double computeRadius(double diffPx, double sc, int maxRDesign) {
      return diffPx <= 0.0 ? 0.0 : Math.min(maxRDesign * sc, Math.max(2.0 * sc, diffPx * 0.8));
   }

   private void drawSideRoundedQuad(HudRenderer renderer, double x, double y, double w, double h, double topR, double bottomR, boolean roundLeft, Color color) {
      double maxD = Math.min(w, h) * 0.5;
      topR = Math.min(topR, maxD);
      bottomR = Math.min(bottomR, maxD);
      if (roundLeft) {
         if (topR > 0.0) {
            renderer.quad(x + topR, y, w - topR, topR, color);
         }

         renderer.quad(x, y + topR, w, h - topR - bottomR, color);
         if (bottomR > 0.0) {
            renderer.quad(x + bottomR, y + h - bottomR, w - bottomR, bottomR, color);
         }
      } else {
         if (topR > 0.0) {
            renderer.quad(x, y, w - topR, topR, color);
         }

         renderer.quad(x, y + topR, w, h - topR - bottomR, color);
         if (bottomR > 0.0) {
            renderer.quad(x, y + h - bottomR, w - bottomR, bottomR, color);
         }
      }

      if (topR > 0.5) {
         double cx = roundLeft ? x + topR : x + w - topR;
         double cy = y + topR;
         double start = roundLeft ? Math.PI : Math.PI * 3.0 / 2.0;

         for (int i = 0; i < 6; i++) {
            double a0 = start + (Math.PI / 2) * i / 6.0;
            double a1 = start + (Math.PI / 2) * (i + 1) / 6.0;
            renderer.triangle(cx, cy, cx + Math.cos(a0) * topR, cy + Math.sin(a0) * topR, cx + Math.cos(a1) * topR, cy + Math.sin(a1) * topR, color);
         }
      }

      if (bottomR > 0.5) {
         double cx = roundLeft ? x + bottomR : x + w - bottomR;
         double cy = y + h - bottomR;
         double start = roundLeft ? Math.PI / 2 : 0.0;

         for (int i = 0; i < 6; i++) {
            double a0 = start + (Math.PI / 2) * i / 6.0;
            double a1 = start + (Math.PI / 2) * (i + 1) / 6.0;
            renderer.triangle(cx, cy, cx + Math.cos(a0) * bottomR, cy + Math.sin(a0) * bottomR, cx + Math.cos(a1) * bottomR, cy + Math.sin(a1) * bottomR, color);
         }
      }
   }

   private double getScale() {
      return this.customScale.get() ? (Double)this.scale.get() : Hud.get().getTextScale();
   }

   private void drawText(HudRenderer renderer, String text, int x, int y, Color color, double scale) {
      if (this.layoutShadow) {
         renderer.text(text, x + this.shadowOffsetX(), y + this.shadowOffsetY(), TEXT_SHADOW_COLOR, false, scale);
      }

      renderer.text(text, x, y, color, false, scale);
   }

   private boolean isRightAnchored() {
      return switch ((Alignment)this.alignment.get()) {
         case Left -> false;
         case Right -> true;
         case Center, Auto -> this.box.xAnchor == XAnchor.Right;
         default -> throw new MatchException(null, null);
      };
   }

   private int shadowOffsetX() {
      return this.isRightAnchored() ? -1 : 1;
   }

   private int shadowOffsetY() {
      return this.box.yAnchor == YAnchor.Bottom ? -1 : 1;
   }

   private int snap(double value) {
      return (int)Math.round(value);
   }

   private int snapCeil(double value) {
      return (int)Math.ceil(value);
   }

   private int snapScaled(double value, double scale) {
      return Math.max(1, this.snap(value * scale));
   }

   public static enum ColorMode {
      Static,
      Rainbow;
   }

   private record RowEntry(String name, String info, int nameWidth, int infoGap, int width) {
   }

   public static enum SortMode {
      WidthDesc,
      WidthAsc,
      Alphabetical,
      None;
   }
}

package com.mathelord.eclipse.hud;

import com.mathelord.eclipse.EclipseAddon;
import com.mathelord.eclipse.input.CpsTracker;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.settings.BoolSetting.Builder;
import meteordevelopment.meteorclient.systems.hud.Hud;
import meteordevelopment.meteorclient.systems.hud.HudElement;
import meteordevelopment.meteorclient.systems.hud.HudElementInfo;
import meteordevelopment.meteorclient.systems.hud.HudRenderer;
import meteordevelopment.meteorclient.utils.render.color.Color;
import meteordevelopment.meteorclient.utils.render.color.SettingColor;

public class CpsHud extends HudElement {
   public static final HudElementInfo<CpsHud> INFO = new HudElementInfo(
      EclipseAddon.HUD_GROUP, "cps", "Displays left, right and total clicks per second.", CpsHud::new
   );
   private final SettingGroup sgGeneral = this.settings.getDefaultGroup();
   private final SettingGroup sgScale = this.settings.createGroup("Scale");
   private final SettingGroup sgStyle = this.settings.createGroup("Style");
   private final Setting<Boolean> showSplit = this.sgGeneral
      .add(
         ((Builder)((Builder)((Builder)new Builder().name("show-left-right")).description("Shows separate left and right CPS values.")).defaultValue(true))
            .build()
      );
   private final Setting<Boolean> shadow = this.sgGeneral
      .add(((Builder)((Builder)((Builder)new Builder().name("shadow")).description("Renders text with a shadow.")).defaultValue(true)).build());
   private final Setting<Boolean> customScale = this.sgScale
      .add(
         ((Builder)((Builder)((Builder)new Builder().name("custom-scale")).description("Uses a custom HUD scale for this element.")).defaultValue(false))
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
   private final Setting<SettingColor> backgroundColor = this.sgStyle
      .add(
         ((meteordevelopment.meteorclient.settings.ColorSetting.Builder)((meteordevelopment.meteorclient.settings.ColorSetting.Builder)new meteordevelopment.meteorclient.settings.ColorSetting.Builder()
                  .name("background-color"))
               .description("Panel background color."))
            .defaultValue(new SettingColor(12, 12, 14, 178))
            .build()
      );
   private final Setting<SettingColor> accentColor = this.sgStyle
      .add(
         ((meteordevelopment.meteorclient.settings.ColorSetting.Builder)((meteordevelopment.meteorclient.settings.ColorSetting.Builder)new meteordevelopment.meteorclient.settings.ColorSetting.Builder()
                  .name("accent-color"))
               .description("Thin accent color."))
            .defaultValue(new SettingColor(72, 214, 153, 255))
            .build()
      );
   private final Setting<SettingColor> textColor = this.sgStyle
      .add(
         ((meteordevelopment.meteorclient.settings.ColorSetting.Builder)((meteordevelopment.meteorclient.settings.ColorSetting.Builder)new meteordevelopment.meteorclient.settings.ColorSetting.Builder()
                  .name("text-color"))
               .description("Main text color."))
            .defaultValue(new SettingColor(245, 247, 250, 255))
            .build()
      );
   private final Setting<SettingColor> mutedTextColor = this.sgStyle
      .add(
         ((meteordevelopment.meteorclient.settings.ColorSetting.Builder)((meteordevelopment.meteorclient.settings.ColorSetting.Builder)new meteordevelopment.meteorclient.settings.ColorSetting.Builder()
                  .name("muted-text-color"))
               .description("Secondary text color."))
            .defaultValue(new SettingColor(166, 172, 181, 255))
            .build()
      );

   public CpsHud() {
      super(INFO);
   }

   public void render(HudRenderer renderer) {
      int left = CpsTracker.leftCps();
      int right = CpsTracker.rightCps();
      int total = left + right;
      double scale = this.getScale();
      String valueText = total + " CPS";
      String splitText = "L " + left + "  R " + right;
      double paddingX = 7.0 * scale;
      double paddingY = 5.0 * scale;
      double gap = 2.0 * scale;
      double accentHeight = 2.0 * scale;
      double valueWidth = renderer.textWidth(valueText, (Boolean)this.shadow.get(), scale);
      double splitWidth = this.showSplit.get() ? renderer.textWidth(splitText, (Boolean)this.shadow.get(), scale) : 0.0;
      double textHeight = renderer.textHeight((Boolean)this.shadow.get(), scale);
      double width = Math.max(64.0 * scale, Math.max(valueWidth, splitWidth) + paddingX * 2.0);
      double height = paddingY * 2.0 + accentHeight + textHeight + (this.showSplit.get() ? gap + textHeight : 0.0);
      this.setSize(width, height);
      renderer.quad(this.x, this.y, width, height, (Color)this.backgroundColor.get());
      renderer.quad(this.x, this.y, width, accentHeight, (Color)this.accentColor.get());
      double textX = this.x + paddingX;
      double textY = this.y + paddingY + accentHeight;
      renderer.text(valueText, textX, textY, (Color)this.textColor.get(), (Boolean)this.shadow.get(), scale);
      if ((Boolean)this.showSplit.get()) {
         renderer.text(splitText, textX, textY + textHeight + gap, (Color)this.mutedTextColor.get(), (Boolean)this.shadow.get(), scale);
      }
   }

   private double getScale() {
      return this.customScale.get() ? (Double)this.scale.get() : Hud.get().getTextScale();
   }
}

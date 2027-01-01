package com.mathelord.eclipse.hud;

import com.mathelord.eclipse.EclipseAddon;
import java.util.ArrayList;
import java.util.List;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.settings.IntSetting.Builder;
import meteordevelopment.meteorclient.systems.hud.Hud;
import meteordevelopment.meteorclient.systems.hud.HudElement;
import meteordevelopment.meteorclient.systems.hud.HudElementInfo;
import meteordevelopment.meteorclient.systems.hud.HudRenderer;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.systems.modules.Modules;
import meteordevelopment.meteorclient.utils.render.color.Color;
import meteordevelopment.meteorclient.utils.render.color.SettingColor;

public class ModuleMindHud extends HudElement {
   public static final HudElementInfo<ModuleMindHud> INFO = new HudElementInfo(
      EclipseAddon.HUD_GROUP, "module-mind", "Shows what multiple addon modules are currently doing.", ModuleMindHud::new
   );
   private static final double MIN_WIDTH = 150.0;
   private final SettingGroup sgGeneral = this.settings.getDefaultGroup();
   private final SettingGroup sgScale = this.settings.createGroup("Scale");
   private final SettingGroup sgStyle = this.settings.createGroup("Style");
   private final Setting<Integer> maxRows = this.sgGeneral
      .add(
         ((Builder)((Builder)((Builder)new Builder().name("max-rows")).description("Maximum module status rows to show.")).defaultValue(7))
            .range(1, 16)
            .sliderRange(3, 12)
            .build()
      );
   private final Setting<Integer> staleAfterMs = this.sgGeneral
      .add(
         ((Builder)((Builder)((Builder)new Builder().name("stale-after-ms")).description("How long a module status stays visible without an update."))
               .defaultValue(1600))
            .range(250, 10000)
            .sliderRange(500, 5000)
            .build()
      );
   private final Setting<Boolean> showActiveFallback = this.sgGeneral
      .add(
         ((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)new meteordevelopment.meteorclient.settings.BoolSetting.Builder()
                     .name("show-active-fallback"))
                  .description("Shows active addon modules even when they do not publish detailed status."))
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
   private final Setting<SettingColor> backgroundColor = this.sgStyle
      .add(
         ((meteordevelopment.meteorclient.settings.ColorSetting.Builder)((meteordevelopment.meteorclient.settings.ColorSetting.Builder)new meteordevelopment.meteorclient.settings.ColorSetting.Builder()
                  .name("background-color"))
               .description("Panel background color."))
            .defaultValue(new SettingColor(10, 12, 16, 178))
            .build()
      );
   private final Setting<SettingColor> headerColor = this.sgStyle
      .add(
         ((meteordevelopment.meteorclient.settings.ColorSetting.Builder)((meteordevelopment.meteorclient.settings.ColorSetting.Builder)new meteordevelopment.meteorclient.settings.ColorSetting.Builder()
                  .name("header-color"))
               .description("Header and accent color."))
            .defaultValue(new SettingColor(87, 187, 255, 255))
            .build()
      );
   private final Setting<SettingColor> textColor = this.sgStyle
      .add(
         ((meteordevelopment.meteorclient.settings.ColorSetting.Builder)((meteordevelopment.meteorclient.settings.ColorSetting.Builder)new meteordevelopment.meteorclient.settings.ColorSetting.Builder()
                  .name("text-color"))
               .description("Main text color."))
            .defaultValue(new SettingColor(246, 248, 251, 255))
            .build()
      );
   private final Setting<SettingColor> mutedTextColor = this.sgStyle
      .add(
         ((meteordevelopment.meteorclient.settings.ColorSetting.Builder)((meteordevelopment.meteorclient.settings.ColorSetting.Builder)new meteordevelopment.meteorclient.settings.ColorSetting.Builder()
                  .name("muted-text-color"))
               .description("Secondary text color."))
            .defaultValue(new SettingColor(165, 172, 184, 255))
            .build()
      );

   public ModuleMindHud() {
      super(INFO);
   }

   public void render(HudRenderer renderer) {
      double scale = this.getScale();
      double textHeight = renderer.textHeight((Boolean)this.shadow.get(), scale);
      double paddingX = 7.0 * scale;
      double paddingY = 5.0 * scale;
      double rowGap = 3.0 * scale;
      double headerGap = 5.0 * scale;
      double accentHeight = 2.0 * scale;
      double dotSize = 4.0 * scale;
      double detailIndent = 10.0 * scale;
      List<ModuleStatusReporter.StatusEntry> entries = this.statusEntries();
      String title = "Module Mind";
      double width = renderer.textWidth(title, (Boolean)this.shadow.get(), scale) + paddingX * 2.0;

      for (ModuleStatusReporter.StatusEntry entry : entries) {
         width = Math.max(width, renderer.textWidth(entry.title() + "  " + entry.activity(), (Boolean)this.shadow.get(), scale) + paddingX * 2.0 + detailIndent);
         if (!entry.detail().isBlank()) {
            width = Math.max(width, renderer.textWidth(entry.detail(), (Boolean)this.shadow.get(), scale) + paddingX * 2.0 + detailIndent);
         }
      }

      width = Math.max(150.0 * scale, width);
      double height = paddingY * 2.0 + accentHeight + textHeight;
      if (entries.isEmpty()) {
         height += headerGap + textHeight;
      } else {
         for (ModuleStatusReporter.StatusEntry entryx : entries) {
            height += headerGap + textHeight;
            if (!entryx.detail().isBlank()) {
               height += rowGap + textHeight;
            }
         }
      }

      this.setSize(width, height);
      renderer.quad(this.x, this.y, width, height, (Color)this.backgroundColor.get());
      renderer.quad(this.x, this.y, width, accentHeight, (Color)this.headerColor.get());
      renderer.text(title, this.x + paddingX, this.y + paddingY + accentHeight, (Color)this.headerColor.get(), (Boolean)this.shadow.get(), scale);
      double rowY = this.y + paddingY + accentHeight + textHeight + headerGap;
      if (entries.isEmpty()) {
         renderer.text("No module state", this.x + paddingX, rowY, (Color)this.mutedTextColor.get(), (Boolean)this.shadow.get(), scale);
      } else {
         for (ModuleStatusReporter.StatusEntry entryxx : entries) {
            Color dotColor = this.colorFor(entryxx.level());
            double dotY = rowY + (textHeight - dotSize) * 0.5;
            renderer.quad(this.x + paddingX, dotY, dotSize, dotSize, dotColor);
            renderer.text(entryxx.title(), this.x + paddingX + detailIndent, rowY, (Color)this.textColor.get(), (Boolean)this.shadow.get(), scale);
            renderer.text(
               entryxx.activity(),
               this.x + width - paddingX - renderer.textWidth(entryxx.activity(), (Boolean)this.shadow.get(), scale),
               rowY,
               (Color)this.mutedTextColor.get(),
               (Boolean)this.shadow.get(),
               scale
            );
            rowY += textHeight;
            if (!entryxx.detail().isBlank()) {
               rowY += rowGap;
               renderer.text(entryxx.detail(), this.x + paddingX + detailIndent, rowY, (Color)this.mutedTextColor.get(), (Boolean)this.shadow.get(), scale);
               rowY += textHeight;
            }

            rowY += headerGap;
         }
      }
   }

   private List<ModuleStatusReporter.StatusEntry> statusEntries() {
      int limit = (Integer)this.maxRows.get();
      long maxAge = ((Integer)this.staleAfterMs.get()).intValue();
      List<ModuleStatusReporter.StatusEntry> entries = ModuleStatusReporter.snapshot(maxAge, limit);
      return this.showActiveFallback.get() && entries.size() < limit
         ? ModuleStatusReporter.mergeFallbacks(entries, this.activeFallbacks(maxAge), limit)
         : entries;
   }

   private List<ModuleStatusReporter.StatusEntry> activeFallbacks(long maxAge) {
      List<ModuleStatusReporter.StatusEntry> fallbacks = new ArrayList<>();
      List<Module> activeModules = Modules.get().getActive();
      synchronized (activeModules) {
         for (Module module : activeModules) {
            if (this.isAddonModule(module) && !ModuleStatusReporter.containsModule(module.name, maxAge)) {
               String info = module.getInfoString();
               String detail = info != null && !info.isBlank() ? info : "";
               fallbacks.add(
                  new ModuleStatusReporter.StatusEntry(
                     module.name, module.title, "Active", detail, ModuleStatusReporter.StatusLevel.Info, -100, System.currentTimeMillis()
                  )
               );
            }
         }

         return fallbacks;
      }
   }

   private boolean isAddonModule(Module module) {
      String className = module.getClass().getName();
      return className.startsWith("com.mathelord.eclipse.");
   }

   private Color colorFor(ModuleStatusReporter.StatusLevel level) {
      return switch (level) {
         case Info -> new Color(145, 178, 201, 255);
         case Working -> new Color(87, 187, 255, 255);
         case Waiting -> new Color(238, 194, 94, 255);
         case Warning -> new Color(255, 104, 104, 255);
      };
   }

   private double getScale() {
      return this.customScale.get() ? (Double)this.scale.get() : Hud.get().getTextScale();
   }
}

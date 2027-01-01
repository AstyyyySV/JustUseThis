package com.mathelord.eclipse.hud;

import com.mathelord.eclipse.EclipseAddon;
import com.mathelord.eclipse.input.RealClickSimulator;
import java.util.Locale;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.settings.BoolSetting.Builder;
import meteordevelopment.meteorclient.systems.hud.Hud;
import meteordevelopment.meteorclient.systems.hud.HudElement;
import meteordevelopment.meteorclient.systems.hud.HudElementInfo;
import meteordevelopment.meteorclient.systems.hud.HudRenderer;
import meteordevelopment.meteorclient.utils.render.color.Color;
import meteordevelopment.meteorclient.utils.render.color.SettingColor;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.MinecraftClient;

public class KeystrokesHud extends HudElement {
   public static final HudElementInfo<KeystrokesHud> INFO = new HudElementInfo(
      EclipseAddon.HUD_GROUP, "keystrokes", "Displays movement, mouse and utility key states.", KeystrokesHud::new
   );
   private static final double KEY_SIZE = 24.0;
   private static final double MOUSE_HEIGHT = 18.0;
   private static final double SPACE_HEIGHT = 14.0;
   private static final double UTILITY_HEIGHT = 18.0;
   private static final double GAP = 2.0;
   private static final double PANEL_PADDING = 3.0;
   private static final double BORDER = 1.0;
   private static final double KEY_RADIUS = 4.0;
   private static final double TEXT_PADDING = 4.0;
   private final MinecraftClient mc = MinecraftClient.getInstance();
   private final SettingGroup sgGeneral = this.settings.getDefaultGroup();
   private final SettingGroup sgScale = this.settings.createGroup("Scale");
   private final SettingGroup sgStyle = this.settings.createGroup("Style");
   private final Setting<Boolean> showMouseButtons = this.sgGeneral
      .add(
         ((Builder)((Builder)((Builder)new Builder().name("show-mouse-buttons")).description("Shows left and right mouse button states.")).defaultValue(true))
            .build()
      );
   private final Setting<Boolean> showSpace = this.sgGeneral
      .add(((Builder)((Builder)((Builder)new Builder().name("show-space")).description("Shows the jump key state.")).defaultValue(true)).build());
   private final Setting<Boolean> showSneak = this.sgGeneral
      .add(((Builder)((Builder)((Builder)new Builder().name("show-sneak")).description("Shows the sneak key state.")).defaultValue(false)).build());
   private final Setting<Boolean> useBoundLabels = this.sgGeneral
      .add(
         ((Builder)((Builder)((Builder)new Builder().name("use-bound-labels"))
                  .description("Uses the current Minecraft keybind labels instead of fixed WASD labels."))
               .defaultValue(false))
            .build()
      );
   private final Setting<Boolean> showBackground = this.sgGeneral
      .add(
         ((Builder)((Builder)((Builder)new Builder().name("show-background")).description("Draws a single background panel behind the key boxes."))
               .defaultValue(false))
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
         ((meteordevelopment.meteorclient.settings.ColorSetting.Builder)((meteordevelopment.meteorclient.settings.ColorSetting.Builder)((meteordevelopment.meteorclient.settings.ColorSetting.Builder)new meteordevelopment.meteorclient.settings.ColorSetting.Builder()
                     .name("background-color"))
                  .description("Optional panel background color."))
               .defaultValue(new SettingColor(0, 0, 0, 96))
               .visible(this.showBackground::get))
            .build()
      );
   private final Setting<SettingColor> keyColor = this.sgStyle
      .add(
         ((meteordevelopment.meteorclient.settings.ColorSetting.Builder)((meteordevelopment.meteorclient.settings.ColorSetting.Builder)new meteordevelopment.meteorclient.settings.ColorSetting.Builder()
                  .name("key-color"))
               .description("Inactive key color."))
            .defaultValue(new SettingColor(0, 0, 0, 126))
            .build()
      );
   private final Setting<SettingColor> borderColor = this.sgStyle
      .add(
         ((meteordevelopment.meteorclient.settings.ColorSetting.Builder)((meteordevelopment.meteorclient.settings.ColorSetting.Builder)new meteordevelopment.meteorclient.settings.ColorSetting.Builder()
                  .name("border-color"))
               .description("Key border color."))
            .defaultValue(new SettingColor(0, 0, 0, 184))
            .build()
      );
   private final Setting<SettingColor> pressedKeyColor = this.sgStyle
      .add(
         ((meteordevelopment.meteorclient.settings.ColorSetting.Builder)((meteordevelopment.meteorclient.settings.ColorSetting.Builder)new meteordevelopment.meteorclient.settings.ColorSetting.Builder()
                  .name("pressed-key-color"))
               .description("Pressed key color."))
            .defaultValue(new SettingColor(245, 245, 245, 224))
            .build()
      );
   private final Setting<SettingColor> textColor = this.sgStyle
      .add(
         ((meteordevelopment.meteorclient.settings.ColorSetting.Builder)((meteordevelopment.meteorclient.settings.ColorSetting.Builder)new meteordevelopment.meteorclient.settings.ColorSetting.Builder()
                  .name("text-color"))
               .description("Inactive key text color."))
            .defaultValue(new SettingColor(238, 241, 245, 255))
            .build()
      );
   private final Setting<SettingColor> pressedTextColor = this.sgStyle
      .add(
         ((meteordevelopment.meteorclient.settings.ColorSetting.Builder)((meteordevelopment.meteorclient.settings.ColorSetting.Builder)new meteordevelopment.meteorclient.settings.ColorSetting.Builder()
                  .name("pressed-text-color"))
               .description("Pressed key text color."))
            .defaultValue(new SettingColor(20, 20, 20, 255))
            .build()
      );

   public KeystrokesHud() {
      super(INFO);
   }

   public void render(HudRenderer renderer) {
      double scale = this.getScale();
      double keySize = 24.0 * scale;
      double mouseHeight = 18.0 * scale;
      double spaceHeight = 14.0 * scale;
      double utilityHeight = 18.0 * scale;
      double gap = 2.0 * scale;
      double contentWidth = keySize * 3.0 + gap * 2.0;
      double panelPadding = this.showBackground.get() ? 3.0 * scale : 0.0;
      double width = contentWidth + panelPadding * 2.0;
      double contentHeight = keySize * 2.0 + gap;
      if ((Boolean)this.showMouseButtons.get()) {
         contentHeight += gap + mouseHeight;
      }

      if ((Boolean)this.showSpace.get()) {
         contentHeight += gap + spaceHeight;
      }

      if ((Boolean)this.showSneak.get()) {
         contentHeight += gap + utilityHeight;
      }

      double height = contentHeight + panelPadding * 2.0;
      this.setSize(width, height);
      if ((Boolean)this.showBackground.get()) {
         renderer.quad(this.x, this.y, width, height, (Color)this.backgroundColor.get());
      }

      double left = this.x + panelPadding;
      double top = this.y + panelPadding;
      double centerX = left + keySize + gap;
      this.drawKey(renderer, this.label(this.mc.options.forwardKey, "W"), this.mc.options.forwardKey.isPressed(), centerX, top, keySize, keySize, scale);
      double secondRowY = top + keySize + gap;
      this.drawKey(
         renderer, this.label(this.mc.options.leftKey, "A"), this.mc.options.leftKey.isPressed(), left, secondRowY, keySize, keySize, scale
      );
      this.drawKey(
         renderer, this.label(this.mc.options.backKey, "S"), this.mc.options.backKey.isPressed(), centerX, secondRowY, keySize, keySize, scale
      );
      this.drawKey(
         renderer,
         this.label(this.mc.options.rightKey, "D"),
         this.mc.options.rightKey.isPressed(),
         left + (keySize + gap) * 2.0,
         secondRowY,
         keySize,
         keySize,
         scale
      );
      double rowY = secondRowY + keySize + gap;
      if ((Boolean)this.showMouseButtons.get()) {
         double mouseWidth = (contentWidth - gap) * 0.5;
         this.drawKey(
            renderer,
            "LMB",
            this.mc.options.attackKey.isPressed() || RealClickSimulator.isLeftClickVisiblyPressed(),
            left,
            rowY,
            mouseWidth,
            mouseHeight,
            scale
         );
         this.drawKey(
            renderer,
            "RMB",
            this.mc.options.useKey.isPressed() || RealClickSimulator.isRightClickVisiblyPressed(),
            left + mouseWidth + gap,
            rowY,
            mouseWidth,
            mouseHeight,
            scale
         );
         rowY += mouseHeight + gap;
      }

      if ((Boolean)this.showSpace.get()) {
         this.drawKey(
            renderer,
            this.label(this.mc.options.jumpKey, "SPACE"),
            this.mc.options.jumpKey.isPressed(),
            left,
            rowY,
            contentWidth,
            spaceHeight,
            scale
         );
         rowY += spaceHeight + gap;
      }

      if ((Boolean)this.showSneak.get()) {
         this.drawKey(
            renderer,
            this.label(this.mc.options.sneakKey, "SNEAK"),
            this.mc.options.sneakKey.isPressed(),
            left,
            rowY,
            contentWidth,
            utilityHeight,
            scale
         );
      }
   }

   private void drawKey(HudRenderer renderer, String label, boolean pressed, double keyX, double keyY, double width, double height, double scale) {
      double border = Math.min(1.0 * scale, Math.min(width, height) * 0.5);
      double radius = Math.min(4.0 * scale, Math.min(width, height) * 0.5);
      this.drawRoundedQuad(renderer, keyX, keyY, width, height, radius, (Color)this.borderColor.get());
      this.drawRoundedQuad(
         renderer,
         keyX + border,
         keyY + border,
         width - border * 2.0,
         height - border * 2.0,
         Math.max(0.0, radius - border),
         pressed ? (Color)this.pressedKeyColor.get() : (Color)this.keyColor.get()
      );
      double textScale = this.fitTextScale(renderer, label, width, height, scale);
      double textX = keyX + (width - renderer.textWidth(label, (Boolean)this.shadow.get(), textScale)) * 0.5;
      double textY = keyY + (height - renderer.textHeight((Boolean)this.shadow.get(), textScale)) * 0.5;
      renderer.text(label, textX, textY, pressed ? (Color)this.pressedTextColor.get() : (Color)this.textColor.get(), (Boolean)this.shadow.get(), textScale);
   }

   private void drawRoundedQuad(HudRenderer renderer, double x, double y, double width, double height, double radius, Color color) {
      if (!(width <= 0.0) && !(height <= 0.0)) {
         radius = Math.min(radius, Math.min(width, height) * 0.5);
         if (radius < 0.5) {
            renderer.quad(x, y, width, height, color);
         } else {
            renderer.quad(x + radius, y, width - radius * 2.0, height, color);
            renderer.quad(x, y + radius, radius, height - radius * 2.0, color);
            renderer.quad(x + width - radius, y + radius, radius, height - radius * 2.0, color);
            int steps = 6;
            this.drawCorner(renderer, x + radius, y + radius, radius, Math.PI, steps, color);
            this.drawCorner(renderer, x + width - radius, y + radius, radius, Math.PI * 3.0 / 2.0, steps, color);
            this.drawCorner(renderer, x + width - radius, y + height - radius, radius, 0.0, steps, color);
            this.drawCorner(renderer, x + radius, y + height - radius, radius, Math.PI / 2, steps, color);
         }
      }
   }

   private void drawCorner(HudRenderer renderer, double centerX, double centerY, double radius, double startAngle, int steps, Color color) {
      for (int i = 0; i < steps; i++) {
         double a0 = startAngle + (Math.PI / 2) * i / steps;
         double a1 = startAngle + (Math.PI / 2) * (i + 1) / steps;
         renderer.triangle(
            centerX,
            centerY,
            centerX + Math.cos(a0) * radius,
            centerY + Math.sin(a0) * radius,
            centerX + Math.cos(a1) * radius,
            centerY + Math.sin(a1) * radius,
            color
         );
      }
   }

   private double fitTextScale(HudRenderer renderer, String label, double width, double height, double scale) {
      double maxTextWidth = Math.max(4.0, width - 8.0 * scale);
      double maxTextHeight = Math.max(4.0, height - 2.0 * scale);
      double textWidth = renderer.textWidth(label, (Boolean)this.shadow.get(), scale);
      double textHeight = renderer.textHeight((Boolean)this.shadow.get(), scale);
      if (textWidth <= maxTextWidth && textHeight <= maxTextHeight) {
         return scale;
      } else {
         double widthScale = maxTextWidth / textWidth;
         double heightScale = maxTextHeight / textHeight;
         return Math.max(0.45 * scale, scale * Math.min(widthScale, heightScale));
      }
   }

   private String label(KeyBinding key, String fallback) {
      if (!(Boolean)this.useBoundLabels.get()) {
         return fallback;
      } else if (key != null && !key.isUnbound()) {
         String value = key.getBoundKeyLocalizedText().getString().trim();
         return value.isEmpty() ? fallback : value.toUpperCase(Locale.ROOT);
      } else {
         return fallback;
      }
   }

   private double getScale() {
      return this.customScale.get() ? (Double)this.scale.get() : Hud.get().getTextScale();
   }
}

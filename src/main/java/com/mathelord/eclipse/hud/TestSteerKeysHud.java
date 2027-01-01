package com.mathelord.eclipse.hud;

import com.mathelord.eclipse.EclipseAddon;
import com.mathelord.eclipse.aim.DecoupledAimState;
import com.mathelord.eclipse.aim.DecoupledMovementSteering;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.settings.BoolSetting.Builder;
import meteordevelopment.meteorclient.systems.hud.HudElement;
import meteordevelopment.meteorclient.systems.hud.HudElementInfo;
import meteordevelopment.meteorclient.systems.hud.HudRenderer;
import meteordevelopment.meteorclient.utils.render.color.Color;
import meteordevelopment.meteorclient.utils.render.color.SettingColor;
import net.minecraft.client.MinecraftClient;

public class TestSteerKeysHud extends HudElement {
   public static final HudElementInfo<TestSteerKeysHud> INFO = new HudElementInfo(
      EclipseAddon.HUD_GROUP, "teststeer-keys", "Shows physical WASD input and the TestSteer remapped output.", TestSteerKeysHud::new
   );
   private static final double LABEL_WIDTH = 22.0;
   private static final double KEY_SIZE = 20.0;
   private static final double ROW_HEIGHT = 20.0;
   private static final double STATUS_HEIGHT = 12.0;
   private static final double GAP = 2.0;
   private static final double PANEL_PADDING = 3.0;
   private static final double BORDER = 1.0;
   private static final double TEXT_PADDING = 4.0;
   private final MinecraftClient mc = MinecraftClient.getInstance();
   private final SettingGroup sgGeneral = this.settings.getDefaultGroup();
   private final SettingGroup sgScale = this.settings.createGroup("Scale");
   private final SettingGroup sgStyle = this.settings.createGroup("Style");
   private final Setting<Boolean> showStatus = this.sgGeneral
      .add(
         ((Builder)((Builder)((Builder)new Builder().name("show-status")).description("Shows whether TestSteer is currently remapping input."))
               .defaultValue(true))
            .build()
      );
   private final Setting<Boolean> showBackground = this.sgGeneral
      .add(
         ((Builder)((Builder)((Builder)new Builder().name("show-background")).description("Draws a background panel behind the key boxes."))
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
   private final Setting<Double> scaleSetting = this.sgScale
      .add(
         ((meteordevelopment.meteorclient.settings.DoubleSetting.Builder)((meteordevelopment.meteorclient.settings.DoubleSetting.Builder)((meteordevelopment.meteorclient.settings.DoubleSetting.Builder)new meteordevelopment.meteorclient.settings.DoubleSetting.Builder()
                     .name("scale"))
                  .description("Custom HUD scale."))
               .defaultValue(1.0)
               .min(0.4)
               .sliderRange(0.4, 3.0)
               .visible(this.customScale::get))
            .build()
      );
   private final Setting<SettingColor> textColor = this.sgStyle
      .add(
         ((meteordevelopment.meteorclient.settings.ColorSetting.Builder)((meteordevelopment.meteorclient.settings.ColorSetting.Builder)new meteordevelopment.meteorclient.settings.ColorSetting.Builder()
                  .name("text-color"))
               .description("Text color."))
            .defaultValue(new SettingColor(230, 230, 230))
            .build()
      );
   private final Setting<SettingColor> inputColor = this.sgStyle
      .add(
         ((meteordevelopment.meteorclient.settings.ColorSetting.Builder)((meteordevelopment.meteorclient.settings.ColorSetting.Builder)new meteordevelopment.meteorclient.settings.ColorSetting.Builder()
                  .name("input-color"))
               .description("Physical input key color."))
            .defaultValue(new SettingColor(70, 170, 255, 210))
            .build()
      );
   private final Setting<SettingColor> outputColor = this.sgStyle
      .add(
         ((meteordevelopment.meteorclient.settings.ColorSetting.Builder)((meteordevelopment.meteorclient.settings.ColorSetting.Builder)new meteordevelopment.meteorclient.settings.ColorSetting.Builder()
                  .name("output-color"))
               .description("Steered output key color."))
            .defaultValue(new SettingColor(120, 240, 150, 220))
            .build()
      );
   private final Setting<SettingColor> keyColor = this.sgStyle
      .add(
         ((meteordevelopment.meteorclient.settings.ColorSetting.Builder)((meteordevelopment.meteorclient.settings.ColorSetting.Builder)new meteordevelopment.meteorclient.settings.ColorSetting.Builder()
                  .name("key-color"))
               .description("Inactive key color."))
            .defaultValue(new SettingColor(24, 24, 28, 150))
            .build()
      );
   private final Setting<SettingColor> borderColor = this.sgStyle
      .add(
         ((meteordevelopment.meteorclient.settings.ColorSetting.Builder)((meteordevelopment.meteorclient.settings.ColorSetting.Builder)new meteordevelopment.meteorclient.settings.ColorSetting.Builder()
                  .name("border-color"))
               .description("Key border color."))
            .defaultValue(new SettingColor(255, 255, 255, 45))
            .build()
      );
   private final Setting<SettingColor> backgroundColor = this.sgStyle
      .add(
         ((meteordevelopment.meteorclient.settings.ColorSetting.Builder)((meteordevelopment.meteorclient.settings.ColorSetting.Builder)new meteordevelopment.meteorclient.settings.ColorSetting.Builder()
                  .name("background-color"))
               .description("Panel background color."))
            .defaultValue(new SettingColor(0, 0, 0, 90))
            .build()
      );
   private final Setting<SettingColor> pressedTextColor = this.sgStyle
      .add(
         ((meteordevelopment.meteorclient.settings.ColorSetting.Builder)((meteordevelopment.meteorclient.settings.ColorSetting.Builder)new meteordevelopment.meteorclient.settings.ColorSetting.Builder()
                  .name("pressed-text-color"))
               .description("Text color for pressed keys."))
            .defaultValue(new SettingColor(12, 12, 14))
            .build()
      );

   public TestSteerKeysHud() {
      super(INFO);
   }

   public void render(HudRenderer renderer) {
      double scale = this.getScale();
      double labelWidth = 22.0 * scale;
      double keySize = 20.0 * scale;
      double rowHeight = 20.0 * scale;
      double statusHeight = 12.0 * scale;
      double gap = 2.0 * scale;
      double panelPadding = this.showBackground.get() ? 3.0 * scale : 0.0;
      double contentWidth = labelWidth + gap + keySize * 4.0 + gap * 3.0;
      double contentHeight = rowHeight * 2.0 + gap;
      if ((Boolean)this.showStatus.get()) {
         contentHeight += gap + statusHeight;
      }

      double width = contentWidth + panelPadding * 2.0;
      double height = contentHeight + panelPadding * 2.0;
      this.setSize(width, height);
      if ((Boolean)this.showBackground.get()) {
         renderer.quad(this.x, this.y, width, height, (Color)this.backgroundColor.get());
      }

      DecoupledMovementSteering.KeyState physical = this.physicalInput();
      DecoupledMovementSteering.KeyState output = this.steeredInput(physical);
      boolean changed = output != null && !output.equals(physical);
      double left = this.x + panelPadding;
      double top = this.y + panelPadding;
      this.drawRow(renderer, "IN", physical, (Color)this.inputColor.get(), left, top, labelWidth, keySize, rowHeight, gap, scale);
      top += rowHeight + gap;
      this.drawRow(renderer, "OUT", output, (Color)this.outputColor.get(), left, top, labelWidth, keySize, rowHeight, gap, scale);
      if ((Boolean)this.showStatus.get()) {
         top += rowHeight + gap;
         String status = this.statusText(changed);
         SettingColor color = changed ? (SettingColor)this.outputColor.get() : (SettingColor)this.textColor.get();
         renderer.text(
            status,
            left,
            top + (statusHeight - renderer.textHeight((Boolean)this.shadow.get(), scale * 0.65)) * 0.5,
            color,
            (Boolean)this.shadow.get(),
            scale * 0.65
         );
      }
   }

   private DecoupledMovementSteering.KeyState physicalInput() {
      return this.mc.options == null
         ? new DecoupledMovementSteering.KeyState(false, false, false, false, false, false, false)
         : new DecoupledMovementSteering.KeyState(
            this.mc.options.forwardKey.isPressed(),
            this.mc.options.backKey.isPressed(),
            this.mc.options.leftKey.isPressed(),
            this.mc.options.rightKey.isPressed(),
            this.mc.options.jumpKey.isPressed(),
            this.mc.options.sneakKey.isPressed(),
            this.mc.options.sprintKey.isPressed()
         );
   }

   private DecoupledMovementSteering.KeyState steeredInput(DecoupledMovementSteering.KeyState physical) {
      if (this.mc.player != null && physical != null) {
         DecoupledMovementSteering.KeyState steered = DecoupledMovementSteering.steerKeys(this.mc.player.input, physical);
         return steered == null ? physical : steered;
      } else {
         return physical;
      }
   }

   private String statusText(boolean changed) {
      if (!DecoupledAimState.isTestSteeringEnabled()) {
         return "TESTSTEER OFF";
      } else if (!DecoupledAimState.get().isActive()) {
         return "WAITING FOR DECOUPLED";
      } else {
         return changed ? "REMAPPING" : "PASSTHROUGH";
      }
   }

   private void drawRow(
      HudRenderer renderer,
      String label,
      DecoupledMovementSteering.KeyState input,
      Color activeColor,
      double left,
      double top,
      double labelWidth,
      double keySize,
      double rowHeight,
      double gap,
      double scale
   ) {
      this.drawText(renderer, label, left, top, labelWidth, rowHeight, (Color)this.textColor.get(), scale * 0.62);
      double keyX = left + labelWidth + gap;
      this.drawKey(renderer, "W", input.forward(), keyX, top, keySize, rowHeight, activeColor, scale);
      this.drawKey(renderer, "A", input.left(), keyX + keySize + gap, top, keySize, rowHeight, activeColor, scale);
      this.drawKey(renderer, "S", input.backward(), keyX + (keySize + gap) * 2.0, top, keySize, rowHeight, activeColor, scale);
      this.drawKey(renderer, "D", input.right(), keyX + (keySize + gap) * 3.0, top, keySize, rowHeight, activeColor, scale);
   }

   private void drawKey(
      HudRenderer renderer, String label, boolean pressed, double keyX, double keyY, double width, double height, Color activeColor, double scale
   ) {
      double border = Math.min(1.0 * scale, Math.min(width, height) * 0.5);
      renderer.quad(keyX, keyY, width, height, (Color)this.borderColor.get());
      renderer.quad(keyX + border, keyY + border, width - border * 2.0, height - border * 2.0, pressed ? activeColor : (Color)this.keyColor.get());
      this.drawText(renderer, label, keyX, keyY, width, height, pressed ? (Color)this.pressedTextColor.get() : (Color)this.textColor.get(), scale);
   }

   private void drawText(HudRenderer renderer, String label, double boxX, double boxY, double width, double height, Color color, double scale) {
      double textScale = this.fitTextScale(renderer, label, width, height, scale);
      double textX = boxX + (width - renderer.textWidth(label, (Boolean)this.shadow.get(), textScale)) * 0.5;
      double textY = boxY + (height - renderer.textHeight((Boolean)this.shadow.get(), textScale)) * 0.5;
      renderer.text(label, textX, textY, color, (Boolean)this.shadow.get(), textScale);
   }

   private double fitTextScale(HudRenderer renderer, String label, double width, double height, double scale) {
      double maxTextWidth = Math.max(4.0, width - 8.0 * scale);
      double maxTextHeight = Math.max(4.0, height - 2.0 * scale);
      double textWidth = renderer.textWidth(label, (Boolean)this.shadow.get(), scale);
      double textHeight = renderer.textHeight((Boolean)this.shadow.get(), scale);
      if (textWidth <= maxTextWidth && textHeight <= maxTextHeight) {
         return scale;
      } else {
         double widthScale = maxTextWidth / Math.max(1.0, textWidth);
         double heightScale = maxTextHeight / Math.max(1.0, textHeight);
         return Math.max(0.35, scale * Math.min(widthScale, heightScale));
      }
   }

   private double getScale() {
      return this.customScale.get() ? (Double)this.scaleSetting.get() : 1.0;
   }
}

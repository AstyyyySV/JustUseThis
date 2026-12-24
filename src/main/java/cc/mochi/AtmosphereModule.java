package cc.mochi;

import cc.mochi.event.impl.render.Render2DEvent;
import java.awt.Color;
import meteordevelopment.orbit.EventHandler;

/** Lightweight animated atmosphere overlay for recordings and visual theming. */
public final class AtmosphereModule extends Module {
   private final DoubleSetting intensitySetting;
   private final DoubleSetting speedSetting;
   private final BooleanSetting pulseSetting;

   public AtmosphereModule() {
      super("Atmosphere", "Adds a subtle animated color atmosphere without changing world physics.", ModuleCategory.RENDER);
      this.intensitySetting = new DoubleSetting("Intensity", 0.0, 100.0, 22.0, 1.0);
      this.speedSetting = new DoubleSetting("Speed", 0.0, 3.0, 0.65, 0.05);
      this.pulseSetting = new BooleanSetting("Pulse", true);
      this.addSetting(this.intensitySetting);
      this.addSetting(this.speedSetting);
      this.addSetting(this.pulseSetting);
   }

   @EventHandler
   private void onRender2D(Render2DEvent event) {
      if (this.isWorldUnavailable() || mc.player == null || mc.world == null) return;
      int width = mc.getWindow().getScaledWidth();
      int height = mc.getWindow().getScaledHeight();
      if (width <= 0 || height <= 0) return;

      ThemeSnapshot theme = ClickGuiModule.computeThemeSnapshot();
      float time = (float)(System.currentTimeMillis() * 0.001 * this.speedSetting.getValue());
      float pulse = this.pulseSetting.isOn() ? 0.82F + 0.18F * (float)(Math.sin(time) * 0.5 + 0.5) : 1.0F;
      int alpha = Math.max(0, Math.min(72, Math.round((float)this.intensitySetting.getValue() * 0.72F * pulse)));
      Color top = withAlpha(theme.getGradientStart(), alpha);
      Color bottom = withAlpha(theme.getGradientEnd2(), Math.max(0, alpha / 3));

      try (UiRenderBackend ignored = HudBloomRenderer.computeUiRenderBackendForRender2DEvent(event)) {
         HudBloomRenderer.fillVerticalGradient(0.0F, 0.0F, width, height, 0.0F, top, bottom);
      }
   }

   private static Color withAlpha(Color color, int alpha) {
      return new Color(color.getRed(), color.getGreen(), color.getBlue(), Math.max(0, Math.min(255, alpha)));
   }
}

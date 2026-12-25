package cc.mochi.visual;

import cc.mochi.ColorSetting;
import cc.mochi.DoubleSetting;
import cc.mochi.event.impl.render.Render2DEvent;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.client.gui.DrawContext;

/** A pulsing glow on the screen edges when your health is low. */
public final class VignetteModule extends VisualModule {
   private final ColorSetting color = new ColorSetting("Color", 0xFF3355);
   private final DoubleSetting health = new DoubleSetting("Below Health", 2.0, 20.0, 8.0, 0.5);
   private final DoubleSetting strength = new DoubleSetting("Strength (%)", 10.0, 100.0, 55.0, 5.0);

   public VignetteModule() {
      super("Low Health Glow", "Screen edge glow at low health.");
      addSettings(color, health, strength);
   }

   @EventHandler
   private void onRender(Render2DEvent event) {
      if (mc.player == null || mc.options.hudHidden || mc.player.getHealth() > health.getValue()) return;
      DrawContext context = event.getContext();
      int width = mc.getWindow().getScaledWidth(), height = mc.getWindow().getScaledHeight();
      double pulse = 0.75 + 0.25 * Math.sin(System.currentTimeMillis() / 180.0);
      int alpha = (int) (2.55 * strength.getValue() * pulse);
      int edge = height / 4;
      context.fillGradient(0, 0, width, edge, argb(alpha, color.getRgb()), argb(0, color.getRgb()));
      context.fillGradient(0, height - edge, width, height, argb(0, color.getRgb()), argb(alpha, color.getRgb()));
      for (int i = 0; i < edge; i += 3) {
         int fade = argb(alpha * (edge - i) / edge, color.getRgb());
         context.fill(i, 0, i + 3, height, fade & 0x80FFFFFF);
         context.fill(width - i - 3, 0, width - i, height, fade & 0x80FFFFFF);
      }
   }
}

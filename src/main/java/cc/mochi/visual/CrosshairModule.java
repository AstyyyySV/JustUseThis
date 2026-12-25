package cc.mochi.visual;

import cc.mochi.BooleanSetting;
import cc.mochi.ColorSetting;
import cc.mochi.DoubleSetting;
import cc.mochi.event.impl.render.Render2DEvent;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.hit.EntityHitResult;

/** Extra crosshair marks that spread with attack cooldown and change color on a target. */
public final class CrosshairModule extends VisualModule {
   private final ColorSetting color = new ColorSetting("Color", 0xFFFFFF);
   private final ColorSetting targetColor = new ColorSetting("Target Color", 0xFF4D7D);
   private final DoubleSetting length = new DoubleSetting("Length", 1.0, 12.0, 4.0, 1.0);
   private final DoubleSetting gap = new DoubleSetting("Gap", 3.0, 16.0, 6.0, 1.0);
   private final BooleanSetting dynamic = new BooleanSetting("Spread With Cooldown", true);

   public CrosshairModule() {
      super("Custom Crosshair", "Dynamic marks around the crosshair.");
      addSettings(color, targetColor, length, gap, dynamic);
   }

   @EventHandler
   private void onRender(Render2DEvent event) {
      if (mc.player == null || mc.options.hudHidden || mc.currentScreen != null || !mc.options.getPerspective().isFirstPerson()) return;
      DrawContext context = event.getContext();
      int cx = mc.getWindow().getScaledWidth() / 2, cy = mc.getWindow().getScaledHeight() / 2;
      int spread = gap.intValue() + (dynamic.isOn() ? (int) (6 * (1.0F - mc.player.getAttackCooldownProgress(0.0F))) : 0);
      int rgb = argb(255, mc.crosshairTarget instanceof EntityHitResult ? targetColor.getRgb() : color.getRgb());
      int size = length.intValue();
      context.fill(cx - spread - size, cy, cx - spread, cy + 1, rgb);
      context.fill(cx + spread + 1, cy, cx + spread + size + 1, cy + 1, rgb);
      context.fill(cx, cy - spread - size, cx + 1, cy - spread, rgb);
      context.fill(cx, cy + spread + 1, cx + 1, cy + spread + size + 1, rgb);
   }
}

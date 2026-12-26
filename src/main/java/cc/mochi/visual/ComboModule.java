package cc.mochi.visual;

import cc.mochi.BooleanSetting;
import cc.mochi.ColorSetting;
import cc.mochi.DoubleSetting;
import cc.mochi.event.impl.player.AttackEvent;
import cc.mochi.event.impl.player.TickEvent;
import cc.mochi.event.impl.render.Render2DEvent;
import java.util.Locale;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.client.gui.DrawContext;

/** Hits in a row without being hit back, with the distance of the last one. */
public final class ComboModule extends VisualModule {
   private final ColorSetting color = new ColorSetting("Color", 0xFF4D7D);
   private final DoubleSetting timeout = new DoubleSetting("Reset After (s)", 1.0, 10.0, 3.0, 0.5);
   private final DoubleSetting offset = new DoubleSetting("Offset X", 20.0, 200.0, 42.0, 2.0);
   private final BooleanSetting reach = new BooleanSetting("Show Distance", true);

   private int combo;
   private long lastHit;
   private double distance;
   private boolean crit;
   private int hurt;

   public ComboModule() {
      super("Combo Counter", "Sword combo and hit distance.");
      addSettings(color, timeout, offset, reach);
   }

   @EventHandler
   private void onAttack(AttackEvent event) {
      if (!swordHit(event.getTarget())) return;
      combo++;
      lastHit = System.currentTimeMillis();
      distance = Math.sqrt(event.getTarget().getBoundingBox().squaredMagnitude(mc.player.getEyePos()));
      crit = critical();
   }

   @EventHandler
   private void onTick(TickEvent event) {
      if (mc.player == null) return;
      if (mc.player.hurtTime > hurt || System.currentTimeMillis() - lastHit > timeout.getValue() * 1000.0) combo = 0;
      hurt = mc.player.hurtTime;
   }

   @EventHandler
   private void onRender(Render2DEvent event) {
      if (mc.player == null || combo == 0 || mc.options.hudHidden || mc.currentScreen != null) return;
      DrawContext context = event.getContext();
      float pop = 1.0F + 0.45F * Math.max(0.0F, 1.0F - (System.currentTimeMillis() - lastHit) / 180.0F);
      context.getMatrices().pushMatrix();
      context.getMatrices().translate(mc.getWindow().getScaledWidth() / 2.0F + offset.floatValue(),
            mc.getWindow().getScaledHeight() / 2.0F - 8.0F);
      context.getMatrices().pushMatrix();
      context.getMatrices().scale(pop, pop);
      context.drawText(mc.textRenderer, "x" + combo, 0, 0, argb(255, color.getRgb()), true);
      context.getMatrices().popMatrix();
      context.getMatrices().scale(0.65F, 0.65F);
      context.drawText(mc.textRenderer, crit ? "CRIT" : "COMBO", 0, 18, crit ? 0xFFFFD24D : 0xFFB9BDD1, true);
      if (reach.isOn()) context.drawText(mc.textRenderer, String.format(Locale.ROOT, "%.2f m", distance), 0, 29, 0xFF9A9FB5, true);
      context.getMatrices().popMatrix();
   }

   @Override
   public void onDisable() {
      combo = 0;
   }
}

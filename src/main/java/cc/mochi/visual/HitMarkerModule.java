package cc.mochi.visual;

import cc.mochi.BooleanSetting;
import cc.mochi.ColorSetting;
import cc.mochi.DoubleSetting;
import cc.mochi.event.impl.player.TickEvent;
import cc.mochi.event.impl.render.Render2DEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.WeakHashMap;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;

/** A marker at the crosshair and floating damage numbers when your hit lands. */
public final class HitMarkerModule extends VisualModule {
   private final ColorSetting color = new ColorSetting("Color", 0xFF4D7D);
   private final DoubleSetting size = new DoubleSetting("Marker Size", 2.0, 14.0, 6.0, 1.0);
   private final DoubleSetting duration = new DoubleSetting("Duration (ms)", 200.0, 2000.0, 700.0, 50.0);
   private final BooleanSetting numbers = new BooleanSetting("Damage Numbers", true);

   private record Hit(float damage, long at, int side) {}

   private final Map<LivingEntity, Float> health = new WeakHashMap<>();
   private final List<Hit> hits = new ArrayList<>();
   private int swungTicks;

   public HitMarkerModule() {
      super("Hit Marker", "Marker and damage numbers for your hits.");
      addSettings(color, size, duration, numbers);
   }

   @EventHandler
   private void onTick(TickEvent event) {
      if (mc.player == null || mc.world == null) return;
      swungTicks = mc.player.handSwinging ? 8 : swungTicks - 1;
      for (Entity entity : mc.world.getEntities()) {
         if (!(entity instanceof LivingEntity living) || living == mc.player || mc.player.distanceTo(living) > 8.0F) continue;
         float now = living.getHealth() + living.getAbsorptionAmount();
         Float before = health.put(living, now);
         if (before != null && now < before - 0.01F && swungTicks > 0) {
            hits.add(new Hit(before - now, System.currentTimeMillis(), hits.size() % 2 == 0 ? 1 : -1));
         }
      }
   }

   @EventHandler
   private void onRender(Render2DEvent event) {
      long now = System.currentTimeMillis();
      hits.removeIf(hit -> now - hit.at() > duration.getValue());
      if (mc.player == null || hits.isEmpty() || mc.options.hudHidden) return;
      DrawContext context = event.getContext();
      int cx = mc.getWindow().getScaledWidth() / 2, cy = mc.getWindow().getScaledHeight() / 2;
      for (Hit hit : hits) {
         float age = (float) ((now - hit.at()) / duration.getValue());
         int alpha = (int) (255 * (1.0F - age));
         if (alpha < 8) continue;
         for (int i = 3; i < 3 + size.intValue(); i++) {
            context.fill(cx + i, cy + i, cx + i + 1, cy + i + 1, argb(alpha, color.getRgb()));
            context.fill(cx - i, cy + i, cx - i + 1, cy + i + 1, argb(alpha, color.getRgb()));
            context.fill(cx + i, cy - i, cx + i + 1, cy - i + 1, argb(alpha, color.getRgb()));
            context.fill(cx - i, cy - i, cx - i + 1, cy - i + 1, argb(alpha, color.getRgb()));
         }
         if (numbers.isOn()) {
            String text = String.format(Locale.ROOT, "-%.1f", hit.damage());
            context.drawText(mc.textRenderer, text, cx + hit.side() * (14 + (int) (age * 10)), cy - 8 - (int) (age * 24),
                  argb(alpha, color.getRgb()), true);
         }
      }
   }

   @Override
   public void onDisable() {
      hits.clear();
      health.clear();
   }
}

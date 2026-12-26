package cc.mochi.visual;

import cc.mochi.ColorSetting;
import cc.mochi.DoubleSetting;
import cc.mochi.event.impl.player.TickEvent;
import cc.mochi.event.impl.render.Render3DEvent;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.entity.Entity;
import net.minecraft.entity.decoration.EndCrystalEntity;
import net.minecraft.util.math.Vec3d;

/** A shockwave sphere and rays where an end crystal disappears. */
public final class CrystalBurstModule extends VisualModule {
   private final ColorSetting color = new ColorSetting("Color", 0xFF8AE0);
   private final DoubleSetting size = new DoubleSetting("Size", 1.0, 8.0, 3.0, 0.5);
   private final DoubleSetting duration = new DoubleSetting("Duration (ms)", 200.0, 1500.0, 500.0, 50.0);

   private record Burst(Vec3d at, long start) {}

   private final Map<Integer, Vec3d> crystals = new HashMap<>();
   private final List<Burst> bursts = new ArrayList<>();

   public CrystalBurstModule() {
      super("Crystal Burst", "Shockwave when a crystal explodes.");
      addSettings(color, size, duration);
   }

   @EventHandler
   private void onTick(TickEvent event) {
      if (mc.player == null || mc.world == null) return;
      Map<Integer, Vec3d> seen = new HashMap<>();
      for (Entity entity : mc.world.getEntities()) {
         if (entity instanceof EndCrystalEntity && mc.player.distanceTo(entity) < 32.0F) {
            seen.put(entity.getId(), entity.getEntityPos().add(0.0, 1.0, 0.0));
         }
      }
      crystals.forEach((id, at) -> {
         if (mc.world.getEntityById(id) == null) bursts.add(new Burst(at, System.currentTimeMillis()));
      });
      crystals.clear();
      crystals.putAll(seen);
   }

   @EventHandler
   private void onRender(Render3DEvent event) {
      long now = System.currentTimeMillis();
      bursts.removeIf(burst -> now - burst.start() > duration.getValue());
      for (Burst burst : bursts) {
         double age = (now - burst.start()) / duration.getValue();
         double radius = size.getValue() * (1.0 - Math.pow(1.0 - age, 3.0));
         int alpha = (int) (255 * (1.0 - age));
         if (alpha < 8) continue;
         for (int band = -2; band <= 2; band++) {
            double lift = band * Math.PI / 6.0;
            circle(burst.at().add(0.0, Math.sin(lift) * radius, 0.0), Math.cos(lift) * radius, 2.5F, argb(alpha, color.getRgb()));
         }
         for (int i = 0; i < 12; i++) {
            double angle = i * Math.PI / 6.0, up = (i % 3 - 1) * 0.6;
            Vec3d direction = new Vec3d(Math.cos(angle), up, Math.sin(angle)).normalize();
            line(burst.at().add(direction.multiply(radius * 0.6)), burst.at().add(direction.multiply(radius * 1.25)), 2.0F,
                  argb(alpha, 0xFFFFFF), false);
         }
      }
   }

   @Override
   public void onDisable() {
      crystals.clear();
      bursts.clear();
   }
}

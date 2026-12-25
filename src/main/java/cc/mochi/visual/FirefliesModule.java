package cc.mochi.visual;

import cc.mochi.ColorSetting;
import cc.mochi.DoubleSetting;
import cc.mochi.event.impl.render.Render3DEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.util.math.Vec3d;

/** Soft glowing dots drifting around you. */
public final class FirefliesModule extends VisualModule {
   private final ColorSetting color = new ColorSetting("Color", 0xB6F25C);
   private final DoubleSetting amount = new DoubleSetting("Amount", 5.0, 80.0, 30.0, 1.0);
   private final DoubleSetting radius = new DoubleSetting("Radius", 4.0, 24.0, 10.0, 1.0);

   private record Fly(Vec3d home, double phase, long born, long life) {}

   private final List<Fly> flies = new ArrayList<>();

   public FirefliesModule() {
      super("Fireflies", "Glowing particles around you.");
      addSettings(color, amount, radius);
   }

   @EventHandler
   private void onRender(Render3DEvent event) {
      if (mc.player == null) return;
      long now = System.currentTimeMillis();
      double range = radius.getValue();
      Vec3d player = mc.player.getEntityPos();
      flies.removeIf(fly -> now - fly.born() > fly.life() || fly.home().squaredDistanceTo(player) > range * range * 4.0);
      ThreadLocalRandom random = ThreadLocalRandom.current();
      while (flies.size() < amount.intValue()) {
         flies.add(new Fly(player.add(random.nextDouble(-range, range), random.nextDouble(0.2, 4.0), random.nextDouble(-range, range)),
               random.nextDouble(Math.PI * 2.0), now, random.nextLong(3000L, 8000L)));
      }
      for (Fly fly : flies) {
         double time = now / 1000.0 + fly.phase();
         Vec3d at = fly.home().add(Math.sin(time) * 0.6, Math.sin(time * 1.7) * 0.3, Math.cos(time * 0.8) * 0.6);
         int alpha = (int) (230 * Math.sin(Math.PI * Math.min(1.0, (now - fly.born()) / (double) fly.life())));
         if (alpha < 8) continue;
         line(at.add(-0.03, 0.0, 0.0), at.add(0.03, 0.0, 0.0), 4.0F, argb(alpha, color.getRgb()), false);
         line(at.add(0.0, -0.03, 0.0), at.add(0.0, 0.03, 0.0), 4.0F, argb(alpha, color.getRgb()), false);
      }
   }

   @Override
   public void onDisable() {
      flies.clear();
   }
}

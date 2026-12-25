package cc.mochi.visual;

import cc.mochi.ColorSetting;
import cc.mochi.DoubleSetting;
import cc.mochi.event.impl.player.TickEvent;
import cc.mochi.event.impl.render.Render3DEvent;
import java.util.ArrayList;
import java.util.List;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.util.math.Vec3d;

/** Expanding rings where you land after a fall. */
public final class ShockwaveModule extends VisualModule {
   private final ColorSetting color = new ColorSetting("Color", 0x8B6CFF);
   private final DoubleSetting size = new DoubleSetting("Size", 1.0, 8.0, 3.5, 0.5);
   private final DoubleSetting duration = new DoubleSetting("Duration (ms)", 200.0, 2000.0, 700.0, 50.0);
   private final DoubleSetting minFall = new DoubleSetting("Min Fall Distance", 0.5, 20.0, 2.0, 0.5);

   private record Wave(Vec3d at, long start) {}

   private final List<Wave> waves = new ArrayList<>();
   private double fallen;

   public ShockwaveModule() {
      super("Shockwave", "Rings when you land or smash.");
      addSettings(color, size, duration, minFall);
   }

   @EventHandler
   private void onTick(TickEvent event) {
      if (mc.player == null) return;
      // A smash resets the fall in mid-air, so a sudden drop to zero counts too.
      if (fallen >= minFall.getValue() && mc.player.fallDistance < 0.5) {
         waves.add(new Wave(mc.player.getEntityPos().add(0.0, 0.05, 0.0), System.currentTimeMillis()));
      }
      fallen = mc.player.fallDistance;
   }

   @EventHandler
   private void onRender(Render3DEvent event) {
      long now = System.currentTimeMillis();
      waves.removeIf(wave -> now - wave.start() > duration.getValue());
      for (Wave wave : waves) {
         double age = (now - wave.start()) / duration.getValue();
         double eased = 1.0 - Math.pow(1.0 - age, 3.0);
         for (int i = 0; i < 3; i++) {
            double radius = size.getValue() * eased * (1.0 - i * 0.22);
            circle(wave.at(), radius, 3.5F - i, argb((int) (255 * (1.0 - age)), color.getRgb()));
         }
      }
   }

   @Override
   public void onDisable() {
      waves.clear();
   }
}

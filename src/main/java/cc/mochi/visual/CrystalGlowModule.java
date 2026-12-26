package cc.mochi.visual;

import cc.mochi.BooleanSetting;
import cc.mochi.ColorSetting;
import cc.mochi.DoubleSetting;
import cc.mochi.Render3D;
import cc.mochi.event.impl.render.Render3DEvent;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.entity.Entity;
import net.minecraft.entity.decoration.EndCrystalEntity;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

/** Layered glow, spinning halos and a light beam on end crystals you can see. */
public final class CrystalGlowModule extends VisualModule {
   private final ColorSetting color = new ColorSetting("Color", 0xD16BFF);
   private final ColorSetting secondColor = new ColorSetting("Second Color", 0x4FC3FF);
   private final DoubleSetting range = new DoubleSetting("Range", 4.0, 48.0, 24.0, 1.0);
   private final BooleanSetting glow = new BooleanSetting("Glow", true);
   private final BooleanSetting halos = new BooleanSetting("Halos", true);
   private final BooleanSetting beam = new BooleanSetting("Beam", true);

   public CrystalGlowModule() {
      super("Crystal Glow", "Shader-style effects on end crystals.");
      addSettings(color, secondColor, range, glow, halos, beam);
   }

   @EventHandler
   private void onRender(Render3DEvent event) {
      if (mc.player == null || mc.world == null) return;
      double time = System.currentTimeMillis() / 1000.0;
      for (Entity entity : mc.world.getEntities()) {
         if (!(entity instanceof EndCrystalEntity) || mc.player.distanceTo(entity) > range.getValue()) continue;
         Vec3d base = entity.getLerpedPos(event.getTickDelta());
         double pulse = 0.5 + 0.5 * Math.sin(time * 3.0 + entity.getId());
         int main = blend(color.getRgb(), secondColor.getRgb(), pulse);
         if (glow.isOn()) {
            for (int layer = 0; layer < 4; layer++) {
               double half = 0.35 + layer * 0.13 + pulse * 0.05;
               Box box = new Box(base.x - half, base.y + 1.0 - half, base.z - half, base.x + half, base.y + 1.0 + half, base.z + half);
               Render3D.updateStateForBox2(box, argb(46 - layer * 10, main), false);
            }
         }
         if (halos.isOn()) {
            halo(base.add(0.0, 1.0, 0.0), 0.85, time * 1.6, 0.6, argb(230, color.getRgb()));
            halo(base.add(0.0, 1.0, 0.0), 1.05, -time * 1.1, -0.45, argb(200, secondColor.getRgb()));
            circle(base.add(0.0, 0.03, 0.0), 0.7 + 0.35 * pulse, 2.5F, argb((int) (220 * (1.0 - pulse * 0.6)), main));
         }
         if (beam.isOn()) {
            for (int i = 0; i < 8; i++) {
               int alpha = 190 - i * 23;
               line(base.add(0.0, 1.6 + i * 0.35, 0.0), base.add(0.0, 1.95 + i * 0.35, 0.0), 3.0F, argb(alpha, main), false);
            }
         }
      }
   }

   /** A tilted ring that turns around the crystal, fading along its length. */
   private static void halo(Vec3d center, double radius, double spin, double tilt, int rgb) {
      Vec3d previous = null;
      for (int i = 0; i <= 30; i++) {
         double angle = spin + i * Math.PI * 1.6 / 30.0;
         Vec3d next = center.add(Math.cos(angle) * radius, Math.sin(angle) * radius * tilt, Math.sin(angle) * radius);
         if (previous != null) line(previous, next, 2.5F, argb((rgb >>> 24) * i / 30, rgb), false);
         previous = next;
      }
   }

   private static int blend(int from, int to, double part) {
      int result = 0;
      for (int shift = 0; shift <= 16; shift += 8) {
         int a = from >> shift & 255, b = to >> shift & 255;
         result |= (int) (a + (b - a) * part) << shift;
      }
      return result;
   }
}

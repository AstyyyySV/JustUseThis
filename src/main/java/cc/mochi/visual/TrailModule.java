package cc.mochi.visual;

import cc.mochi.ColorSetting;
import cc.mochi.DoubleSetting;
import cc.mochi.event.impl.player.TickEvent;
import cc.mochi.event.impl.render.Render3DEvent;
import java.util.ArrayDeque;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.util.math.Vec3d;

/** A fading trail behind you. */
public final class TrailModule extends VisualModule {
   private final ColorSetting color = new ColorSetting("Color", 0x4FC3FF);
   private final DoubleSetting length = new DoubleSetting("Length (ticks)", 5.0, 100.0, 30.0, 1.0);
   private final DoubleSetting width = new DoubleSetting("Width", 0.5, 8.0, 3.0, 0.5);
   private final ArrayDeque<Vec3d> points = new ArrayDeque<>();

   public TrailModule() {
      super("Trail", "Fading trail behind you.");
      addSettings(color, length, width);
   }

   @EventHandler
   private void onTick(TickEvent event) {
      if (mc.player == null) {
         points.clear();
         return;
      }
      Vec3d now = mc.player.getEntityPos().add(0.0, 0.1, 0.0);
      // A teleport would draw a line across the world.
      if (!points.isEmpty() && points.peekLast().squaredDistanceTo(now) > 64.0) points.clear();
      points.addLast(now);
      while (points.size() > length.intValue()) points.removeFirst();
   }

   @EventHandler
   private void onRender(Render3DEvent event) {
      Vec3d previous = null;
      int index = 0;
      for (Vec3d point : points) {
         index++;
         if (previous != null) line(previous, point, width.floatValue(), argb(255 * index / points.size(), color.getRgb()), false);
         previous = point;
      }
   }

   @Override
   public void onDisable() {
      points.clear();
   }
}

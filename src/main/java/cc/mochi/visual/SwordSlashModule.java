package cc.mochi.visual;

import cc.mochi.ColorSetting;
import cc.mochi.DoubleSetting;
import cc.mochi.event.impl.player.AttackEvent;
import cc.mochi.event.impl.render.Render3DEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.util.math.Vec3d;

/** A curved blade trail across your target when you hit it with a sword. */
public final class SwordSlashModule extends VisualModule {
   private final ColorSetting color = new ColorSetting("Color", 0x8B6CFF);
   private final ColorSetting critColor = new ColorSetting("Crit Color", 0xFFD24D);
   private final DoubleSetting size = new DoubleSetting("Size", 0.4, 2.0, 1.0, 0.1);
   private final DoubleSetting duration = new DoubleSetting("Duration (ms)", 100.0, 800.0, 280.0, 20.0);

   private record Slash(Vec3d center, double yaw, double tilt, long start, int color) {}

   private final List<Slash> slashes = new ArrayList<>();
   private boolean flip;

   public SwordSlashModule() {
      super("Sword Slash", "Blade trail on sword hits.");
      addSettings(color, critColor, size, duration);
   }

   @EventHandler
   private void onAttack(AttackEvent event) {
      if (!swordHit(event.getTarget())) return;
      flip = !flip;
      double tilt = (flip ? 0.6 : -0.6) + ThreadLocalRandom.current().nextDouble(-0.3, 0.3);
      slashes.add(new Slash(event.getTarget().getBoundingBox().getCenter(), Math.toRadians(mc.player.getYaw()), tilt,
            System.currentTimeMillis(), critical() ? critColor.getRgb() : color.getRgb()));
   }

   @EventHandler
   private void onRender(Render3DEvent event) {
      long now = System.currentTimeMillis();
      slashes.removeIf(slash -> now - slash.start() > duration.getValue());
      for (Slash slash : slashes) {
         double age = (now - slash.start()) / duration.getValue();
         double head = Math.min(1.0, age * 1.8);
         double tail = Math.max(0.0, age * 1.8 - 0.8);
         for (int layer = 0; layer < 3; layer++) {
            double radius = size.getValue() * (1.0 - layer * 0.07);
            Vec3d previous = null;
            for (int i = 0; i <= 18; i++) {
               double part = tail + (head - tail) * i / 18.0;
               Vec3d next = point(slash, radius, part);
               if (previous != null) {
                  int alpha = (int) (255 * (1.0 - age) * (i / 18.0));
                  if (alpha > 6) line(previous, next, 4.0F - layer, argb(alpha, layer == 0 ? 0xFFFFFF : slash.color()), false);
               }
               previous = next;
            }
         }
      }
   }

   private static Vec3d point(Slash slash, double radius, double part) {
      double angle = Math.PI * (1.15 - 1.3 * part);
      double x = Math.cos(angle) * radius, y = Math.sin(angle) * radius * 0.55 - radius * 0.2;
      double side = x * Math.cos(slash.tilt()) - y * Math.sin(slash.tilt());
      double up = x * Math.sin(slash.tilt()) + y * Math.cos(slash.tilt());
      return slash.center().add(Math.cos(slash.yaw()) * side, up, Math.sin(slash.yaw()) * side);
   }

   @Override
   public void onDisable() {
      slashes.clear();
   }
}

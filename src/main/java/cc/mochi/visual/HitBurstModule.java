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

/** Sparks that fly out of your target on sword hits, more of them on criticals. */
public final class HitBurstModule extends VisualModule {
   private final ColorSetting color = new ColorSetting("Color", 0x4FC3FF);
   private final ColorSetting critColor = new ColorSetting("Crit Color", 0xFFD24D);
   private final DoubleSetting amount = new DoubleSetting("Amount", 4.0, 40.0, 16.0, 1.0);
   private final DoubleSetting speed = new DoubleSetting("Speed", 0.5, 8.0, 3.0, 0.5);
   private final DoubleSetting duration = new DoubleSetting("Duration (ms)", 200.0, 1500.0, 550.0, 50.0);

   private record Spark(Vec3d from, Vec3d velocity, long start, int color) {}

   private final List<Spark> sparks = new ArrayList<>();

   public HitBurstModule() {
      super("Hit Burst", "Sparks on sword hits.");
      addSettings(color, critColor, amount, speed, duration);
   }

   @EventHandler
   private void onAttack(AttackEvent event) {
      if (!swordHit(event.getTarget())) return;
      boolean crit = critical();
      ThreadLocalRandom random = ThreadLocalRandom.current();
      int count = amount.intValue() * (crit ? 2 : 1);
      for (int i = 0; i < count; i++) {
         Vec3d direction = new Vec3d(random.nextDouble(-1.0, 1.0), random.nextDouble(-0.4, 1.0), random.nextDouble(-1.0, 1.0))
               .normalize().multiply(speed.getValue() * random.nextDouble(0.4, 1.0));
         sparks.add(new Spark(event.getTarget().getBoundingBox().getCenter(), direction, System.currentTimeMillis(),
               crit ? critColor.getRgb() : color.getRgb()));
      }
   }

   @EventHandler
   private void onRender(Render3DEvent event) {
      long now = System.currentTimeMillis();
      sparks.removeIf(spark -> now - spark.start() > duration.getValue());
      for (Spark spark : sparks) {
         double seconds = (now - spark.start()) / 1000.0;
         int alpha = (int) (255 * (1.0 - (now - spark.start()) / duration.getValue()));
         if (alpha < 8) continue;
         line(position(spark, Math.max(0.0, seconds - 0.05)), position(spark, seconds), 2.5F, argb(alpha, spark.color()), false);
      }
   }

   private static Vec3d position(Spark spark, double seconds) {
      return spark.from().add(spark.velocity().multiply(seconds)).add(0.0, -4.0 * seconds * seconds, 0.0);
   }

   @Override
   public void onDisable() {
      sparks.clear();
   }
}

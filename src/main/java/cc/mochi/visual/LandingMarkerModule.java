package cc.mochi.visual;

import cc.mochi.ColorSetting;
import cc.mochi.DoubleSetting;
import cc.mochi.event.impl.render.Render3DEvent;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

/** A ring where you are going to land. */
public final class LandingMarkerModule extends VisualModule {
   private final ColorSetting color = new ColorSetting("Color", 0x2FD68C);
   private final DoubleSetting radius = new DoubleSetting("Radius", 0.3, 4.0, 1.5, 0.1);
   private final DoubleSetting minFall = new DoubleSetting("Min Fall Distance", 0.0, 10.0, 1.0, 0.5);

   public LandingMarkerModule() {
      super("Landing Marker", "Shows where you will land.");
      addSettings(color, radius, minFall);
   }

   @EventHandler
   private void onRender(Render3DEvent event) {
      if (mc.player == null || mc.world == null || mc.player.isOnGround() || mc.player.fallDistance < minFall.getValue()) return;
      Vec3d position = mc.player.getLerpedPos(event.getTickDelta());
      Vec3d velocity = mc.player.getVelocity();
      for (int i = 0; i < 120; i++) {
         position = position.add(velocity);
         BlockPos below = BlockPos.ofFloored(position.x, position.y - 0.1, position.z);
         if (!mc.world.getBlockState(below).getCollisionShape(mc.world, below).isEmpty()) {
            Vec3d ground = new Vec3d(position.x, below.getY() + 1.02, position.z);
            circle(ground, radius.getValue(), 3.0F, argb(255, color.getRgb()));
            circle(ground, radius.getValue() * 0.5, 2.0F, argb(160, color.getRgb()));
            return;
         }
         velocity = velocity.subtract(0.0, 0.08, 0.0).multiply(0.91, 0.98, 0.91);
      }
   }
}

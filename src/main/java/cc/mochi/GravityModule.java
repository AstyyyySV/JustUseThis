package cc.mochi;

import cc.mochi.event.impl.player.TickEvent;
import meteordevelopment.orbit.EventHandler;

/** Local gravity controller for singleplayer/testing. Values below 1 slow falling; 0 cancels vanilla gravity. */
public final class GravityModule extends Module {
   private final DoubleSetting gravitySetting;

   public GravityModule() {
      super("Gravity", "Controls local vertical gravity for testing and recordings.", ModuleCategory.MOVEMENT);
      this.gravitySetting = new DoubleSetting("Gravity", 0.0, 3.0, 1.0, 0.05);
      this.addSetting(this.gravitySetting);
   }

   @EventHandler
   private void onTick(TickEvent event) {
      if (mc.player == null || mc.world == null || mc.player.isOnGround() || mc.player.isClimbing()
         || mc.player.isTouchingWater() || mc.player.isGliding() || mc.player.hasVehicle()) {
         return;
      }

      double multiplier = Math.max(0.0, Math.min(3.0, this.gravitySetting.getValue()));
      if (Math.abs(multiplier - 1.0) < 0.001) {
         return;
      }

      // Vanilla applies approximately -0.08 per tick before drag. Applying the delta
      // preserves the normal movement pipeline while making the setting reversible.
      double delta = -0.08 * (multiplier - 1.0);
      mc.player.setVelocity(mc.player.getVelocity().x, mc.player.getVelocity().y + delta, mc.player.getVelocity().z);
   }
}

package cc.mochi.combat;

import cc.mochi.BooleanSetting;
import cc.mochi.DoubleSetting;
import cc.mochi.FriendManager;
import cc.mochi.Module;
import cc.mochi.ModuleCategory;
import cc.mochi.event.impl.player.TickEvent;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.entity.player.PlayerEntity;

/** Strafes side to side around the closest player while you hold forward. */
public final class TargetStrafeModule extends Module {
   private final DoubleSetting range = new DoubleSetting("Range", 2.0, 8.0, 4.0, 0.5);
   private final DoubleSetting switchTicks = new DoubleSetting("Switch Every (ticks)", 4.0, 60.0, 16.0, 1.0);
   private final BooleanSetting requireAttack = new BooleanSetting("Require Attack Key", false);
   private int ticks;
   private boolean left;
   private boolean pressing;

   public TargetStrafeModule() {
      super("Target Strafe", "Strafes around your opponent.", ModuleCategory.COMBAT);
      addSettings(range, switchTicks, requireAttack);
   }

   @EventHandler
   private void onTick(TickEvent event) {
      boolean active = Combat.ready() && mc.options.forwardKey.isPressed()
            && (!requireAttack.isOn() || mc.options.attackKey.isPressed()) && nearby();
      if (!active) {
         release();
         return;
      }
      if (++ticks >= switchTicks.intValue() || mc.player.horizontalCollision) {
         ticks = 0;
         left = !left;
      }
      mc.options.leftKey.setPressed(left);
      mc.options.rightKey.setPressed(!left);
      pressing = true;
   }

   private boolean nearby() {
      for (PlayerEntity player : mc.world.getPlayers()) {
         if (player != mc.player && player.isAlive() && !player.isSpectator() && !FriendManager.testPlayerEntity(player)
               && mc.player.distanceTo(player) <= range.getValue()) return true;
      }
      return false;
   }

   private void release() {
      if (!pressing) return;
      mc.options.leftKey.setPressed(false);
      mc.options.rightKey.setPressed(false);
      pressing = false;
   }

   @Override
   public void onDisable() {
      release();
   }
}

package cc.jtu.combat;

import cc.jtu.BooleanSetting;
import cc.jtu.DoubleSetting;
import cc.jtu.Module;
import cc.jtu.ModuleCategory;
import cc.jtu.event.impl.player.TickEvent;
import java.util.concurrent.ThreadLocalRandom;
import meteordevelopment.orbit.EventHandler;

/** Presses jump in the tick a melee hit reaches you, which turns part of the knockback into height. */
public final class JumpResetModule extends Module {
   private final DoubleSetting chance = new DoubleSetting("Chance %", 0.0, 100.0, 100.0, 5.0);
   private final DoubleSetting delay = new DoubleSetting("Delay (ticks)", 0.0, 4.0, 0.0, 1.0);
   private final BooleanSetting weaponOnly = new BooleanSetting("Weapon Only", false);
   private final BooleanSetting facing = new BooleanSetting("Only Facing Attacker", true);

   private int lastHurt, wait = -1;

   public JumpResetModule() {
      super("Jump Reset", "Jumps as a hit lands to reduce knockback.", ModuleCategory.COMBAT);
      addSettings(chance, delay, weaponOnly, facing);
   }

   @EventHandler
   private void onTick(TickEvent event) {
      if (mc.player == null || !Access.allowed()) return;
      boolean hit = mc.player.hurtTime > lastHurt;
      lastHurt = mc.player.hurtTime;
      if (hit && wanted()) wait = delay.intValue();
      if (wait < 0 || wait-- > 0) return;
      if (Combat.ready() && mc.player.isOnGround() && !mc.player.isTouchingWater() && !mc.player.hasVehicle()) Move.jump();
   }

   /** Only hits from someone: not fall damage, fire or poison. */
   private boolean wanted() {
      var source = mc.player.getRecentDamageSource();
      if (source == null || source.getAttacker() == null || source.getAttacker() == mc.player) return false;
      if (weaponOnly.isOn() && !Combat.weapon(mc.player.getMainHandStack())) return false;
      if (facing.isOn() && Combat.yawDifference(source.getAttacker()) > 90.0F) return false;
      return ThreadLocalRandom.current().nextDouble(100.0) < chance.getValue();
   }

   @Override
   public void onDisable() {
      wait = -1;
   }
}

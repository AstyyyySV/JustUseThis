package cc.jtu.combat;

import cc.jtu.BooleanSetting;
import cc.jtu.ChoiceSetting;
import cc.jtu.DoubleSetting;
import cc.jtu.Module;
import cc.jtu.ModuleCategory;
import cc.jtu.event.impl.player.TickEvent;
import java.util.concurrent.ThreadLocalRandom;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;

/** Attacks what your crosshair is on, with tick accurate hitboxes and timing. */
public final class SwordTriggerModule extends Module {
   private final ChoiceSetting targets = new ChoiceSetting("Targets", "Players", "Players", "Players + Mobs", "All");
   private final BooleanSetting playersOnly = new BooleanSetting("Only When Looking At Player", false);
   private final BooleanSetting weaponOnly = new BooleanSetting("Only Weapon", true);
   private final BooleanSetting requireClick = new BooleanSetting("Only While Clicking", false);
   private final DoubleSetting range = new DoubleSetting("Range", 1.5, 3.0, 3.0, 0.05);
   private final DoubleSetting cps = new DoubleSetting("CPS Limit", 1.0, 20.0, 12.0, 1.0);
   private final DoubleSetting charge = new DoubleSetting("Min Charge (%)", 50.0, 100.0, 92.0, 1.0);
   private final DoubleSetting preDelay = new DoubleSetting("Hit Delay Before (ms)", 0.0, 400.0, 40.0, 10.0);
   private final DoubleSetting postDelay = new DoubleSetting("Hit Delay After (ms)", 0.0, 600.0, 0.0, 10.0);
   private final DoubleSetting ping = new DoubleSetting("Simulated Ping (ms)", 0.0, 200.0, 0.0, 10.0);
   private final BooleanSetting preferCrit = new BooleanSetting("Prefer Critical Timing", true);
   private final BooleanSetting onlyCrit = new BooleanSetting("Only Criticals", false);
   private final BooleanSetting throughWalls = new BooleanSetting("Through Walls", false);
   private final BooleanSetting skipShields = new BooleanSetting("Skip Raised Shields", true);
   private final DoubleSetting missChance = new DoubleSetting("Miss Chance (%)", 0.0, 50.0, 0.0, 1.0);
   private final BooleanSetting ignoreFriends = new BooleanSetting("Ignore Friends", true);
   private final BooleanSetting ignoreInvisible = new BooleanSetting("Ignore Invisible", false);
   private final BooleanSetting pauseUsing = new BooleanSetting("Pause While Using Item", true);

   private final AttackTimer timer = new AttackTimer();

   public SwordTriggerModule() {
      super("Trigger Bot", "Sword trigger bot for your crosshair target.", ModuleCategory.COMBAT);
      addSettings(targets, playersOnly, weaponOnly, requireClick, range, cps, charge, preDelay, postDelay, ping,
            preferCrit, onlyCrit, throughWalls, skipShields, missChance, ignoreFriends, ignoreInvisible, pauseUsing);
   }

   @EventHandler
   private void onTick(TickEvent event) {
      if (!Access.allowed() || !Combat.ready()) return;
      // Kill Aura already owns the clicks.
      if (cc.jtu.KothBridge.isOn("Kill Aura")) return;
      if (weaponOnly.isOn() && !Combat.weapon(mc.player.getMainHandStack())
            || requireClick.isOn() && !mc.options.attackKey.isPressed()
            || pauseUsing.isOn() && mc.player.isUsingItem()) return;
      LivingEntity target = Combat.lookingAt(range.getValue(), throughWalls.isOn());
      if (target == null || playersOnly.isOn() && !(target instanceof PlayerEntity)
            || !Combat.valid(target, targets.getSelected(), ignoreFriends.isOn(), ignoreInvisible.isOn())
            || skipShields.isOn() && target.isBlocking() && Combat.shieldFacesUs(target)) return;
      if (!timer.ready(target, preDelay.getValue(), ping.getValue())) return;
      if (mc.player.getAttackCooldownProgress(0.5F) < charge.getValue() / 100.0 || !critTiming()) return;
      if (ThreadLocalRandom.current().nextDouble(100.0) < missChance.getValue()) {
         timer.hit(cps.getValue(), 150.0);
         return;
      }
      if (Combat.swordAttack(target)) timer.hit(cps.getValue(), postDelay.getValue());
   }

   /** False while it is worth waiting for a better hit. */
   private boolean critTiming() {
      if (Combat.critFall()) {
         if (!mc.player.isSprinting() || !preferCrit.isOn() && !onlyCrit.isOn()) return !onlyCrit.isOn() || !mc.player.isSprinting();
         // A sprinting hit is never critical: let go first and hit on the next tick.
         Move.noSprint(3);
         return false;
      }
      if (onlyCrit.isOn()) return false;
      // Going up: the fall is only a few ticks away.
      return !preferCrit.isOn() || mc.player.isOnGround() || !Combat.canCrit() || mc.player.getVelocity().y <= 0.0;
   }

   @Override
   public void onDisable() {
      timer.reset();
   }
}

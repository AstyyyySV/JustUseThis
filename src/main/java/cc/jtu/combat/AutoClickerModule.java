package cc.jtu.combat;

import cc.jtu.BooleanSetting;
import cc.jtu.ChoiceSetting;
import cc.jtu.DoubleSetting;
import cc.jtu.Module;
import cc.jtu.ModuleCategory;
import cc.jtu.event.impl.player.TickEvent;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.entity.LivingEntity;

/** Keeps hitting your crosshair target while you hold attack. */
public final class AutoClickerModule extends Module {
   private final ChoiceSetting mode = new ChoiceSetting("Timing", "Cooldown", "Cooldown", "CPS");
   private final DoubleSetting cps = new DoubleSetting("CPS", 1.0, 20.0, 10.0, 1.0);
   private final DoubleSetting charge = new DoubleSetting("Min Charge (%)", 50.0, 100.0, 95.0, 1.0);
   private final BooleanSetting swordOnly = new BooleanSetting("Sword Only", true);
   private final AttackTimer timer = new AttackTimer();

   public AutoClickerModule() {
      super("Auto Clicker", "Repeats your sword hits while attack is held.", ModuleCategory.COMBAT);
      addSettings(mode, cps, charge, swordOnly);
   }

   @EventHandler
   private void onTick(TickEvent event) {
      if (!Access.allowed() || !Combat.ready() || !mc.options.attackKey.isPressed() || mc.player.isUsingItem()
            || swordOnly.isOn() && !Combat.holdingSword()) return;
      LivingEntity target = Combat.lookingAt(mc.player.getEntityInteractionRange(), false);
      if (target == null || !Combat.valid(target, "All", true, false) || !timer.ready(target, 0.0, 0.0)) return;
      boolean byCooldown = mode.equals("Cooldown");
      if (byCooldown && mc.player.getAttackCooldownProgress(0.5F) < charge.getValue() / 100.0) return;
      if (Combat.swordAttack(target)) timer.hit(byCooldown ? 20.0 : cps.getValue(), 0.0);
   }
}

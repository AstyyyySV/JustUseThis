package cc.jtu.combat;

import cc.jtu.ChoiceSetting;
import cc.jtu.DoubleSetting;
import cc.jtu.JtuClient;
import cc.jtu.Module;
import cc.jtu.ModuleCategory;
import cc.jtu.event.impl.player.AttackEvent;
import java.util.concurrent.ThreadLocalRandom;
import meteordevelopment.orbit.EventHandler;
import meteordevelopment.orbit.EventPriority;
import net.minecraft.entity.LivingEntity;

/** Holds a hit back until it gives good knockback, never longer than the max wait. */
public final class HitSelectModule extends Module {
   private static HitSelectModule instance;

   private final ChoiceSetting mode = new ChoiceSetting("Prefer", "Smart", "Smart", "Knockback", "Less Knockback Taken", "Criticals");
   private final DoubleSetting maxWait = new DoubleSetting("Max Wait (ticks)", 1.0, 20.0, 8.0, 1.0);
   private final DoubleSetting chance = new DoubleSetting("Chance (%)", 0.0, 100.0, 100.0, 1.0);

   private long waitingSince = -1;
   private long lastAsk;
   private long decidedTick = -1;
   private LivingEntity decidedFor;
   private boolean decision;

   public HitSelectModule() {
      super("HitSelect", "Only hits at good knockback moments.", ModuleCategory.COMBAT);
      addSettings(mode, maxWait, chance);
      instance = this;
   }

   /** Asked before every automatic hit. */
   public static boolean allows(LivingEntity target) {
      HitSelectModule module = instance;
      if (module == null || !module.isEnabled() || JtuClient.INSTANCE == null) return true;
      // The attack event asks again in the same tick and must get the same answer.
      if (module.decidedTick != CombatTracker.tick() || module.decidedFor != target) {
         module.decidedTick = CombatTracker.tick();
         module.decidedFor = target;
         module.decision = module.good(target);
      }
      return module.decision;
   }

   private boolean good(LivingEntity target) {
      long now = CombatTracker.tick();
      if (now - lastAsk > 3) waitingSince = now;
      lastAsk = now;
      if (now - waitingSince >= (long) maxWait.getValue()) {
         waitingSince = now + 1;
         return true;
      }
      if (ThreadLocalRandom.current().nextDouble(100.0) >= chance.getValue()) return true;
      // Inside their invulnerability frames the hit does nothing.
      boolean open = target.hurtTime <= 1;
      boolean result = switch (mode.getSelected()) {
         case "Knockback" -> open && (mc.player.isSprinting() || Combat.critFall());
         case "Less Knockback Taken" -> open && (mc.player.hurtTime > 0 || CombatTracker.sinceHit() < 20);
         case "Criticals" -> open && (Combat.critFall() || mc.player.isOnGround());
         // Hitting while being hit cuts the knockback taken; otherwise wait for an open target.
         default -> open && (mc.player.hurtTime > 0 || mc.player.isSprinting() || Combat.critFall() || mc.player.getVelocity().horizontalLengthSquared() < 0.01);
      };
      if (result) waitingSince = now + 1;
      return result;
   }

   @EventHandler(priority = EventPriority.HIGH)
   private void onAttack(AttackEvent event) {
      if (!Access.allowed() || !(event.getTarget() instanceof LivingEntity living) || allows(living)) return;
      event.setCancelled(true);
   }
}

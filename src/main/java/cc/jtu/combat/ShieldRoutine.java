package cc.jtu.combat;

import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.Items;

/**
 * Hit, raise the shield for at least a second, then answer with a jump critical. If they disable the shield, punish at
 * once. Never holds longer than the maximum.
 */
public final class ShieldRoutine {
   private enum State { IDLE, RAISED, CRIT }

   private static final MinecraftClient mc = MinecraftClient.getInstance();

   private State state = State.IDLE;
   private int ticks;
   private long handledHit = -1;

   public boolean busy() {
      return state != State.IDLE;
   }

   public boolean blocking() {
      return state == State.RAISED;
   }

   public void reset() {
      if (state == State.RAISED) Keys.release(mc.options.useKey);
      state = State.IDLE;
      ticks = 0;
   }

   /** Usage chosen by the situation, for the "Smart" setting. */
   public static double smartUsage(LivingEntity target) {
      double mine = mc.player.getHealth() + mc.player.getAbsorptionAmount();
      double theirs = target.getHealth() + target.getAbsorptionAmount();
      double usage = 40.0 + (theirs - mine) * 3.0 + CombatTracker.comboTaken() * 20.0;
      // An axe disables the shield, so it is worth much less against one.
      if (target.getMainHandStack().getItem() instanceof net.minecraft.item.AxeItem) usage -= 30.0;
      return Math.max(5.0, Math.min(95.0, usage));
   }

   /** usage 0 to 100: how often a hit is followed by blocking. */
   public void tick(LivingEntity target, double usage, int minTicks, int maxTicks) {
      var shield = mc.player.getOffHandStack();
      if (!shield.isOf(Items.SHIELD)) {
         reset();
         return;
      }
      double distance = Combat.reach(target);
      if (mc.player.getItemCooldownManager().isCoolingDown(shield)) {
         // Shield broken: hit back immediately.
         if (state == State.RAISED) {
            reset();
            if (distance <= 3.0) Combat.attack(target);
         }
         return;
      }
      ticks++;
      switch (state) {
         case IDLE -> {
            long hit = CombatTracker.tick() - CombatTracker.sinceHit();
            if (CombatTracker.sinceHit() <= 2 && hit != handledHit) {
               handledHit = hit;
               if (distance < 4.0 && ThreadLocalRandom.current().nextDouble(100.0) < usage) {
                  state = State.RAISED;
                  ticks = 0;
               }
            }
         }
         case RAISED -> {
            mc.options.useKey.setPressed(true);
            boolean left = distance > 4.5;
            if (left || ticks >= maxTicks || ticks >= minTicks && CombatTracker.sinceHurt() > 10) {
               Keys.release(mc.options.useKey);
               state = left ? State.IDLE : State.CRIT;
               ticks = 0;
               if (state == State.CRIT && mc.player.isOnGround()) Move.jump();
            }
         }
         case CRIT -> {
            if (Combat.critFall() && mc.player.getAttackCooldownProgress(0.5F) >= 0.9F && distance <= 3.0) {
               Move.noSprint(3);
               if (!mc.player.isSprinting() && Combat.swordAttack(target)) state = State.IDLE;
            }
            if (ticks > 20 || ticks > 4 && mc.player.isOnGround()) state = State.IDLE;
         }
      }
   }
}

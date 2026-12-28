package cc.jtu.combat;

import cc.jtu.event.impl.player.AttackEvent;
import cc.jtu.event.impl.player.TickEvent;
import meteordevelopment.orbit.EventHandler;
import meteordevelopment.orbit.EventPriority;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.LivingEntity;

/** One place that knows what happened in the fight: hits dealt and taken, combos and the current opponent. */
public final class CombatTracker {
   public static final CombatTracker INSTANCE = new CombatTracker();

   private static final MinecraftClient mc = MinecraftClient.getInstance();

   private long tick;
   private long attackTick = -1;
   private long hitTick = -1000;
   private long hurtTick = -1000;
   private LivingEntity opponent;
   private LivingEntity pending;
   private int lastHurtTime;
   private int swings;
   private int landed;
   private int taken;
   private int combo;
   private int comboTaken;
   private int bestCombo;

   private CombatTracker() {}

   @EventHandler(priority = EventPriority.HIGHEST)
   private void onTick(TickEvent event) {
      tick++;
      if (mc.player == null || mc.world == null) {
         opponent = pending = null;
         return;
      }
      int hurt = mc.player.hurtTime;
      if (hurt > lastHurtTime) {
         taken++;
         comboTaken++;
         combo = 0;
         hurtTick = tick;
      }
      lastHurtTime = hurt;
      // A hit only counts when the server shows the target being hurt.
      if (pending != null) {
         if (pending.hurtTime > 0 && tick - attackTick > 0) {
            landed++;
            combo++;
            comboTaken = 0;
            bestCombo = Math.max(bestCombo, combo);
            hitTick = tick;
            pending = null;
         } else if (tick - attackTick > 12) {
            pending = null;
         }
      }
      if (tick - Math.max(hitTick, hurtTick) > 60) combo = comboTaken = 0;
      if (opponent != null && (!opponent.isAlive() || mc.world.getEntityById(opponent.getId()) != opponent
            || tick - attackTick > 200)) opponent = null;
   }

   /** Runs after every module had the chance to cancel the attack. */
   @EventHandler(priority = EventPriority.LOWEST)
   private void onAttack(AttackEvent event) {
      if (event.isCancelled() || !(event.getTarget() instanceof LivingEntity living)) return;
      attackTick = tick;
      swings++;
      opponent = living;
      if (living.hurtTime == 0) pending = living;
   }

   public static boolean attackedThisTick() {
      return INSTANCE.attackTick == INSTANCE.tick;
   }

   public static long tick() {
      return INSTANCE.tick;
   }

   /** Ticks since the last confirmed hit on the opponent. */
   public static long sinceHit() {
      return INSTANCE.tick - INSTANCE.hitTick;
   }

   public static long sinceHurt() {
      return INSTANCE.tick - INSTANCE.hurtTick;
   }

   public static LivingEntity opponent() {
      return INSTANCE.opponent;
   }

   public static int combo() {
      return INSTANCE.combo;
   }

   public static int comboTaken() {
      return INSTANCE.comboTaken;
   }

   public static int bestCombo() {
      return INSTANCE.bestCombo;
   }

   public static int landed() {
      return INSTANCE.landed;
   }

   public static int taken() {
      return INSTANCE.taken;
   }

   public static int accuracy() {
      return INSTANCE.swings == 0 ? 0 : Math.min(100, Math.round(100.0F * INSTANCE.landed / INSTANCE.swings));
   }

   public static void resetStats() {
      INSTANCE.swings = INSTANCE.landed = INSTANCE.taken = INSTANCE.combo = INSTANCE.comboTaken = INSTANCE.bestCombo = 0;
   }
}

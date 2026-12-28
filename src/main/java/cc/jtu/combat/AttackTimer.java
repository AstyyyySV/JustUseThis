package cc.jtu.combat;

import java.util.concurrent.ThreadLocalRandom;

/**
 * Human click timing counted in game ticks (no wall clock drift). The delay follows the CPS limit with a slowly
 * drifting rhythm, plus a reaction time when a new target appears that includes half of the simulated ping.
 */
public final class AttackTimer {
   private Object seen;
   private long lostAt;
   private double nextAt;
   private double drift;

   public void reset() {
      seen = null;
      nextAt = 0.0;
   }

   /** Call each tick the target is hittable. True once the delays have passed. */
   public boolean ready(Object target, double preMs, double pingMs) {
      long now = CombatTracker.tick();
      // A target that left the crosshair for a moment is not a new one.
      if (target != seen || now - lostAt > 4) {
         seen = target;
         nextAt = Math.max(nextAt, now + (jitter(preMs) + pingMs / 2.0) / 50.0);
      }
      lostAt = now;
      return now >= nextAt;
   }

   public void hit(double cpsLimit, double postMs) {
      drift = drift * 0.7 + ThreadLocalRandom.current().nextGaussian() * 0.06;
      double interval = 1000.0 / Math.max(1.0, cpsLimit) * (1.0 + drift);
      nextAt = CombatTracker.tick() + Math.max(interval, jitter(postMs)) / 50.0;
   }

   private static double jitter(double ms) {
      return Math.max(0.0, ms * (1.0 + ThreadLocalRandom.current().nextGaussian() * 0.2));
   }
}

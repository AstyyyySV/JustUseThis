package cc.mochi.utils.keybinding.simulation;

import java.util.concurrent.Delayed;
import java.util.concurrent.TimeUnit;

final class ClickSimulator$HoldScheduler$Release implements Delayed {
   private final Runnable action;

   private final long dueNanos;

   public void run() {
      this.action.run();
   }

   public ClickSimulator$HoldScheduler$Release(long dueNanos2, Runnable action2) {
      this.dueNanos = dueNanos2;
      this.action = action2;
   }

   @Override
   public long getDelay(TimeUnit timeUnit) {
      return timeUnit.convert(this.dueNanos - System.nanoTime(), TimeUnit.NANOSECONDS);
   }

   public int compareTo(Delayed delayed) {
      return Long.compare(this.dueNanos, ((ClickSimulator$HoldScheduler$Release)delayed).dueNanos);
   }
}

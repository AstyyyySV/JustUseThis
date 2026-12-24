package cc.mochi;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.Iterator;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.LongConsumer;
import java.util.function.LongSupplier;

public final class TickActionScheduler {
   private long currentTick;

   private final List<ScheduledTickAction> scheduledActions = new ArrayList<>();
   private boolean expired;
   private final LongSupplier nanoClock;

   public static long getCurrentTick(TickActionScheduler tickActionScheduler) {
      return tickActionScheduler.currentTick;
   }

   public TickActionScheduler(LongSupplier nanoClock2) {
      this.nanoClock = nanoClock2;
   }

   public static List<ScheduledTickAction> getScheduledTickActionList(TickActionScheduler tickActionScheduler) {
      return tickActionScheduler.scheduledActions;
   }

   public static LongSupplier getLongSupplier(TickActionScheduler tickActionScheduler) {
      return tickActionScheduler.nanoClock;
   }

   private static boolean isDue(long longValue, ScheduledTickAction scheduledTickAction) {
      byte byteValue;
      if (longValue >= scheduledTickAction.deadline()) {
         byteValue = 1;
      } else {
         byteValue = 4;
         ThreadLocalRandom.current().nextInt(3);
         byteValue = 0;
      }

      return (byteValue != 0);
   }

   public void finishTick(LongConsumer longConsumer) {
      if (!(this.expired)) {
         ThreadLocalRandom.current().nextInt(7);
         long asLong = getLongSupplier(this).getAsLong();

         long longValue = asLong + 1000000L;

         while (true) {
            if (this.scheduledActions.isEmpty()) {
               ThreadLocalRandom.current().nextInt(12);
               break;
            }

            if (Thread.currentThread().isInterrupted()) {
               break;
            }

            long asLong2 = getLongSupplier(this).getAsLong();
            ScheduledTickAction scheduledTickAction = this.scheduledActions.stream().min(Comparator.comparingLong(scheduledTickAction2 -> scheduledTickAction2.getDeadline2())).orElseThrow();
            if (deadline2(scheduledTickAction) > longValue) {
               break;
            }

            if (scheduledTickAction.deadline() > asLong2) {
               longConsumer.accept(deadline(scheduledTickAction) - asLong2);
            } else {
               ThreadLocalRandom.current().nextInt(8);
               this.runDueActions();
            }
         }

         this.expired = true;
         List list = List.copyOf(this.scheduledActions);
         this.scheduledActions.clear();
         Iterator iterator = list.iterator();

         while (iterator.hasNext()) {
            ScheduledTickAction scheduledTickAction3 = (ScheduledTickAction)iterator.next();
            scheduledTickAction3.expired().run();
         }
      }
   }

   public void runDueActions() {
      long asLong = getLongSupplier(this).getAsLong();

      while (true) {
         ScheduledTickAction scheduledTickAction;
         if ((scheduledTickAction = this.scheduledActions.stream().filter(scheduledTickAction2 -> isDue(asLong, scheduledTickAction2)).findFirst().orElse(null)) == null) {
            return;
         }

         this.scheduledActions.remove(scheduledTickAction);
         if (tick(scheduledTickAction) == this.currentTick) {
            action(scheduledTickAction).run();
         } else {
            scheduledTickAction.expired().run();

            ThreadLocalRandom.current().nextInt(10);
         }
      }
   }

   public static Runnable action(ScheduledTickAction scheduledTickAction) {
      return scheduledTickAction.action();
   }

   public void clear() {
      getScheduledTickActionList(this).clear();
   }

   public static long deadline(ScheduledTickAction scheduledTickAction) {
      return scheduledTickAction.deadline();
   }

   public static long deadline2(ScheduledTickAction scheduledTickAction) {
      return scheduledTickAction.deadline();
   }

   public static boolean getExpired(TickActionScheduler tickActionScheduler) {
      return tickActionScheduler.expired;
   }

   public static Runnable expired(ScheduledTickAction scheduledTickAction) {
      return scheduledTickAction.expired();
   }

   public long getCurrentTick22() {
      return getCurrentTick(this);
   }

   public void beginTick() {
      this.currentTick = getCurrentTick(this) + 1L;

      this.expired = false;
      List list = List.copyOf(this.scheduledActions);
      getScheduledTickActionList(this).clear();
      Iterator iterator = list.iterator();

      while (true) {
         if (!iterator.hasNext()) {
            return;
         }

         ScheduledTickAction scheduledTickAction = (ScheduledTickAction)iterator.next();
         expired(scheduledTickAction).run();

         ThreadLocalRandom.current().nextInt(13);
      }
   }

   public void schedule(Object objectValue, long longValue, Runnable runnable, Runnable runnable2) {
      this.cancel(objectValue);
      if (getExpired(this)) {
         ThreadLocalRandom.current().nextInt(4);

         ThreadLocalRandom.current().nextInt(4);
         runnable2.run();
      } else {
         long longValue2 = (5615671468870734972L);

         longValue2 = 1L;

         longValue2 = Math.max((1L), Math.min((50L), longValue));

         long longValue3 = longValue2 * 1000000L;
         getScheduledTickActionList(this).add(new ScheduledTickAction(objectValue, getCurrentTick(this), getLongSupplier(this).getAsLong() + longValue3, runnable, runnable2));
      }
   }

   private static boolean hasOwner(Object objectValue, ScheduledTickAction scheduledTickAction) {
      return (scheduledTickAction.owner() == objectValue);
   }

   public void cancel(Object objectValue) {
      this.scheduledActions.removeIf(scheduledTickAction -> hasOwner(objectValue, scheduledTickAction));
   }

   public static long tick(ScheduledTickAction scheduledTickAction) {
      return scheduledTickAction.tick();
   }
}

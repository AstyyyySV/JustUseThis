package cc.mochi;

public record ScheduledTickAction(Object owner, long tick, long deadline, Runnable action, Runnable expired) {
   public Runnable getExpired2() {
      return getExpired(this);
   }

   public Object getOwner() {
      return this.owner;
   }

   public static Runnable getAction(ScheduledTickAction scheduledTickAction) {
      return scheduledTickAction.action;
   }

   public static Runnable getExpired(ScheduledTickAction scheduledTickAction) {
      return scheduledTickAction.expired;
   }

   public Runnable getAction2() {
      return getAction(this);
   }

   public long getDeadline2() {
      return getDeadline(this);
   }

   public long getTick() {
      return this.tick;
   }

   public static long getDeadline(ScheduledTickAction scheduledTickAction) {
      return scheduledTickAction.deadline;
   }
}

package cc.mochi;

public record SprintResetPlan(boolean stap, long durationMs) {
   public boolean getStap2() {
      return getStap(this);
   }

   public long getDurationMs2() {
      return getDurationMs(this);
   }

   public static boolean getStap(SprintResetPlan sprintResetPlan) {
      return sprintResetPlan.stap;
   }

   public static long getDurationMs(SprintResetPlan sprintResetPlan) {
      return sprintResetPlan.durationMs;
   }
}

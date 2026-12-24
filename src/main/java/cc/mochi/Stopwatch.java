package cc.mochi;

public final class Stopwatch {
   private long timestampMillis = System.currentTimeMillis();

   public void updateTimestampMillis() {
      this.timestampMillis = System.currentTimeMillis();
   }

   public long getTimestampMillis() {
      return this.timestampMillis;
   }

   public boolean checkCondition(long longValue) {
      return this.computeLong() >= longValue;
   }

   public long computeLong() {
      return System.currentTimeMillis() - this.timestampMillis;
   }

   public boolean checkCondition2(long longValue, boolean booleanValue) {
      if (this.computeLong() >= longValue) {
         if (booleanValue) {
            this.updateTimestampMillis();
         }

         return true;
      } else {
         return false;
      }
   }
}

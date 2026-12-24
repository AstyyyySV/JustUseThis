package cc.mochi;

public final class RateAccumulator {
   private long lastUpdateMillis;

   private double fractionalActions;

   public int accumulate(double doubleValue) {
      long lastUpdateMillis2 = System.currentTimeMillis();
      if (this.lastUpdateMillis == 0L) {
         this.lastUpdateMillis = lastUpdateMillis2;
         return 0;
      } else {
         long longValue = lastUpdateMillis2 - this.lastUpdateMillis;
         if (longValue <= 0L) {
            return 0;
         } else {
            this.lastUpdateMillis = lastUpdateMillis2;
            this.fractionalActions = this.fractionalActions + Math.max(0.0, doubleValue) * (double)longValue / 1000.0;
            int intValue = (int)Math.floor(this.fractionalActions);
            this.fractionalActions -= (double)intValue;
            return intValue;
         }
      }
   }

   public void reset() {
      this.lastUpdateMillis = 0L;
      this.fractionalActions = 0.0;
   }
}

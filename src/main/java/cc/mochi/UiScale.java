package cc.mochi;

public final class UiScale {
   private UiScale() {
      throw new UnsupportedOperationException("This is a utility class and cannot be instantiated");
   }

   public static float computeFloat() {
      return (float)(System.currentTimeMillis() % 60000L) / 1000.0F;
   }
}

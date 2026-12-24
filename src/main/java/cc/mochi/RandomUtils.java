package cc.mochi;

import java.util.Random;
import java.util.concurrent.ThreadLocalRandom;

public final class RandomUtils {
   private static final Random random = new Random();

   public static int nextInt(int intValue, int intValue2) {
      return ThreadLocalRandom.current().nextInt(intValue, intValue2);
   }

   private RandomUtils() {
      throw new UnsupportedOperationException("This is a utility class and cannot be instantiated");
   }

   public static double computeDouble(double doubleValue, double doubleValue2) {
      if (doubleValue >= doubleValue2) {
         doubleValue--;
      }

      return random.nextDouble(doubleValue, doubleValue2);
   }
}

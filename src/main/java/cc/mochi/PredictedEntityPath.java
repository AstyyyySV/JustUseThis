package cc.mochi;

import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.util.math.Box;

public record PredictedEntityPath(List<Box> boxes, int landTick, boolean airborne) {
   public int getLandTick() {
      return this.landTick;
   }

   public static List<Box> getBoxes(PredictedEntityPath predictedEntityPath) {
      return predictedEntityPath.boxes;
   }

   public static boolean getAirborne(PredictedEntityPath predictedEntityPath) {
      return predictedEntityPath.airborne;
   }

   public static int getLandTick2(PredictedEntityPath predictedEntityPath) {
      return predictedEntityPath.landTick;
   }

   public Box computeBox() {
      ThreadLocalRandom.current().nextInt(11);
      Box box;
      if (getLandTick2(this) >= 0) {
         ThreadLocalRandom.current().nextInt(14);
         box = this.boxes.get(getLandTick2(this));
      } else {
         box = this.boxes.get(this.boxes.size() - 1);
      }

      return box;
   }

   public boolean getAirborne2() {
      return getAirborne(this);
   }

   public List getBoxes22() {
      return getBoxes(this);
   }

   public Box get(int intValue) {
      return this.boxes.get(Math.min(Math.max(0, intValue), getBoxes(this).size() - 1));
   }
}

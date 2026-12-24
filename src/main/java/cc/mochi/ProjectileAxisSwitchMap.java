package cc.mochi;

import net.minecraft.util.math.Direction.Axis;

public class ProjectileAxisSwitchMap {
   static final int[] intArray2 = new int[Axis.values().length];

   static {
      label42: {
         try {
            int[] intArray = intArray2;
            int intValue = Axis.X.ordinal();

            intArray[intValue] = 1;
         } catch (NoSuchFieldError failure) {
            break label42;
         }
      }

      label38: {
         try {
            intArray2[Axis.Y.ordinal()] = 2;
         } catch (NoSuchFieldError failure2) {
            break label38;
         }
      }

      label34: {
         try {
            intArray2[Axis.Z.ordinal()] = 3;
         } catch (NoSuchFieldError failure3) {
            break label34;
         }
      }
   }
}

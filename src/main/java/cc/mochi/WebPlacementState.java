package cc.mochi;

public enum WebPlacementState {
   IDLE,
   AWAIT_PLACE,
   AWAIT_SWAPBACK;

   private static final WebPlacementState[] ENUM_VALUES = {IDLE, AWAIT_PLACE, AWAIT_SWAPBACK};

   private static WebPlacementState[] computeWebPlacementStateArray() {
      WebPlacementState[] webPlacementStateArray = new WebPlacementState[]{getIDLE(), null, null};

      webPlacementStateArray[1] = AWAIT_PLACE;

      webPlacementStateArray[2] = getAWAIT_SWAPBACK();
      return webPlacementStateArray;
   }

   public static WebPlacementState[] getENUM_VALUES() {
      return ENUM_VALUES;
   }

   public static WebPlacementState getIDLE() {
      return IDLE;
   }

   public static WebPlacementState getAWAIT_SWAPBACK() {
      return AWAIT_SWAPBACK;
   }
}

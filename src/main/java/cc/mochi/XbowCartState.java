package cc.mochi;

public enum XbowCartState {
   IDLE,
   RAIL,
   CART,
   SLAB,
   FIRE,
   SHOOT,
   DONE;

   private static final XbowCartState[] ENUM_VALUES = {IDLE, RAIL, CART, SLAB, FIRE, SHOOT, DONE};

   public static XbowCartState getRAIL() {
      return RAIL;
   }

   public static XbowCartState getIDLE() {
      return IDLE;
   }

   private static XbowCartState[] computeXbowCartStateArray() {
      XbowCartState[] xbowCartStateArray = new XbowCartState[7];

      xbowCartStateArray[0] = getIDLE();
      xbowCartStateArray[1] = getRAIL();
      xbowCartStateArray[2] = getCART();

      xbowCartStateArray[3] = SLAB;
      xbowCartStateArray[4] = getFIRE();

      xbowCartStateArray[5] = SHOOT;
      xbowCartStateArray[6] = DONE;
      return xbowCartStateArray;
   }

   public static XbowCartState[] getENUM_VALUES() {
      return ENUM_VALUES;
   }

   public static XbowCartState getCART() {
      return CART;
   }

   public static XbowCartState getFIRE() {
      return FIRE;
   }
}

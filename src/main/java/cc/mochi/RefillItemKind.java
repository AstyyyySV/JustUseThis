package cc.mochi;

public enum RefillItemKind {
   NONE,
   POTION,
   TOTEM;

   private static final RefillItemKind[] ENUM_VALUES = {NONE, POTION, TOTEM};

   private static RefillItemKind[] computeRefillItemKindArray() {
      RefillItemKind[] refillItemKindArray = new RefillItemKind[]{NONE, POTION, null};

      refillItemKindArray[2] = TOTEM;
      return refillItemKindArray;
   }

   public static RefillItemKind[] getENUM_VALUES() {
      return ENUM_VALUES;
   }
}

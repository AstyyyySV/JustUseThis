package cc.mochi;

public enum PlacementOwner {
   SELF,
   ENEMY,
   UNKNOWN;

   private static final PlacementOwner[] ENUM_VALUES = {SELF, ENEMY, UNKNOWN};

   private static PlacementOwner[] computePlacementOwnerArray() {
      PlacementOwner[] placementOwnerArray = new PlacementOwner[]{SELF, getENEMY(), null};

      placementOwnerArray[2] = UNKNOWN;
      return placementOwnerArray;
   }

   public static PlacementOwner getENEMY() {
      return ENEMY;
   }

   public static PlacementOwner[] getENUM_VALUES() {
      return ENUM_VALUES;
   }
}

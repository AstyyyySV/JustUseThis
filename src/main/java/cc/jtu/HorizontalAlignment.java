package cc.jtu;

public enum HorizontalAlignment {
   LEFT,
   CENTER,
   RIGHT;

   private static HorizontalAlignment[] createValues() {
      return new HorizontalAlignment[]{LEFT, CENTER, RIGHT};
   }
}

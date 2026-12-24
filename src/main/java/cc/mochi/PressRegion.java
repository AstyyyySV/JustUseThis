package cc.mochi;

public record PressRegion(Rect rect, UiLayer layer, PressHandler press, boolean catcher) {
   public UiLayer getLayer() {
      return this.layer;
   }

   public PressHandler getPress() {
      return this.press;
   }

   public boolean getCatcher2() {
      return getCatcher(this);
   }

   public static boolean getCatcher(PressRegion pressRegion) {
      return pressRegion.catcher;
   }

   public Rect getRect() {
      return this.rect;
   }
}

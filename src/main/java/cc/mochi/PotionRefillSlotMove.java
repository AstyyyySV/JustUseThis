package cc.mochi;

public record PotionRefillSlotMove(int hotbar, int source) {
   public int getHotbar() {
      return this.hotbar;
   }

   public int getSource() {
      return this.source;
   }
}

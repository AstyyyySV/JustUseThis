package cc.mochi;

public final class ScrollModel {
   private float currentOffset;
   private float targetOffset;
   private float maxOffset;

   public static void setCurrentOffset(ScrollModel scrollModel, float currentOffset2) {
      scrollModel.currentOffset = currentOffset2;
   }

   public static float getCurrentOffset(ScrollModel scrollModel) {
      return scrollModel.currentOffset;
   }

   public static float getMaxOffset(ScrollModel scrollModel) {
      return scrollModel.maxOffset;
   }

   public float update(UiContext uiContext, float contentHeight, float viewportHeight) {
      setMaxOffset(this, Math.max(0.0F, contentHeight - viewportHeight));
      this.targetOffset = Math.max(0.0F, Math.min(getMaxOffset(this), this.targetOffset));
      if (uiContext.isReducedMotion()) {
         setCurrentOffset(this, this.targetOffset);
      } else {
         float floatValue = 1.0F - (float)Math.pow(2.0, (double)(-uiContext.getDeltaSeconds() / 0.05F));
         setCurrentOffset(this, getCurrentOffset(this) + (this.targetOffset - this.currentOffset) * floatValue);
         if (Math.abs(getTargetOffset(this) - getCurrentOffset(this)) < 0.05F) {
            setCurrentOffset(this, this.targetOffset);
         }
      }

      this.currentOffset = Math.max(0.0F, Math.min(getMaxOffset(this), getCurrentOffset(this)));
      return getCurrentOffset(this);
   }

   public void reset() {
      this.targetOffset = 0.0F;
      this.currentOffset = 0.0F;
   }

   public float getOffset() {
      return this.currentOffset;
   }

   public void ensureVisible(float itemTop, float itemBottom, float viewportHeight) {
      if (itemTop < this.targetOffset) {
         setTargetOffset(this, itemTop);
      } else if (itemBottom > this.targetOffset + viewportHeight) {
         this.targetOffset = itemBottom - viewportHeight;
      }
   }

   public static float getTargetOffset(ScrollModel scrollModel) {
      return scrollModel.targetOffset;
   }

   public static void setTargetOffset(ScrollModel scrollModel, float targetOffset2) {
      scrollModel.targetOffset = targetOffset2;
   }

   public void drawScrollbar(UiContext uiContext, Rect rect, float contentHeight, float opacity) {
      if (!(getMaxOffset(this) <= 0.5F) && !(contentHeight <= 0.0F)) {
         ThemeSnapshot themeSnapshot2 = uiContext.getThemeSnapshot();
         float floatValue = uiContext.animateHover("scroll." + System.identityHashCode(this), uiContext.isHovered(rect, UiLayer.BASE));
         float floatValue2 = rect.getHeight() - 6.0F;
         float height = Math.max(18.0F, floatValue2 * (rect.getHeight() / contentHeight));
         float y = rect.getY() + 3.0F + (floatValue2 - height) * (this.currentOffset / this.maxOffset);
         float width = 2.0F + floatValue;
         uiContext.getUiRenderContext().fillRoundedRect(rect.right() - width - 2.0F, y, width, height, width / 2.0F, UiContext.multiplyAlpha(themeSnapshot2.getSecondaryText2(), (0.25F + 0.25F * floatValue) * opacity));
      }
   }

   public float getMaximumOffset() {
      return getMaxOffset(this);
   }

   public void scroll(double wheelDelta) {
      setTargetOffset(this, Math.max(0.0F, Math.min(this.maxOffset, this.targetOffset - (float)wheelDelta * 26.0F)));
   }

   public static void setMaxOffset(ScrollModel scrollModel, float maxOffset2) {
      scrollModel.maxOffset = maxOffset2;
   }

}

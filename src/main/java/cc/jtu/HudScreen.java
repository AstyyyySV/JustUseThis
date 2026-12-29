package cc.jtu;

import net.minecraft.client.gui.DrawContext;

/** Drag the HUD elements where you want them; the corner dot changes their size. */
public final class HudScreen extends GuiBase {
   private static final Scroll chips = new Scroll();
   private float grabX, grabY;

   public HudScreen() {
      HudElements.updateState();
   }

   public static boolean open() {
      return net.minecraft.client.MinecraftClient.getInstance().currentScreen instanceof HudScreen;
   }

   @Override
   String style() {
      return ClickGuiModule.guiStyle.getSelected();
   }

   @Override
   public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {
      context.fill(0, 0, width, height, 0x40000000);
   }

   @Override
   void pressedOn(float x, float y) {
      grabX = x;
      grabY = y;
   }

   @Override
   void draw() {
      // HUD layouts use their own 1080p-like units.
      float scale = width / (float) UiViewport.getWidth() / (width / vw());
      java.util.List<?> elements = HudElements.computeList();
      for (Object entry : elements) {
         HudElement element = (HudElement) entry;
         HudLayout layout = element.computeHudLayout();
         if (layout == null || !HudElements.testHudElement(element)) continue;
         float x = layout.getX() * scale, y = layout.getY() * scale;
         float w = Math.max(16, layout.getWidth() * scale), h = Math.max(12, layout.getHeight() * scale);
         round(x - 1, y - 1, w + 2, 1, 0, 0xC0FFFFFF);
         round(x - 1, y + h, w + 2, 1, 0, 0xC0FFFFFF);
         round(x - 1, y, 1, h, 0, 0xC0FFFFFF);
         round(x + w, y, 1, h, 0, 0xC0FFFFFF);
         small(element.computeString(), x, y - 6, 0xFFFFFFFF);
         float startX = layout.getX(), startY = layout.getY(), startW = layout.getWidth();
         handle(x, y, w, h, (px, py) -> {
            layout.setPosition(startX + (px - grabX) / scale, startY + (py - grabY) / scale);
            layout.clampToViewport();
         });
         round(x + w - 4, y + h - 4, 8, 8, 4, 0xFFDC143C);
         handle(x + w - 9, y + h - 9, 18, 18, (px, py) -> {
            float natural = element.getFloatConstant2();
            if (natural > 0) element.updateState5((startW + (px - grabX) / scale) / natural);
            element.updateState8();
         });
      }

      float barW = Math.min(620, vw() - 16), barX = (vw() - barW) / 2, barY = vh() - 40;
      round(barX, barY, barW, 32, 16, 0xF00B0B0E);
      float doneW = textWidth("Done") + 24, resetW = textWidth("Reset") + 24;
      round(barX + barW - doneW - 4, barY + 4, doneW, 24, 12, accent());
      text("Done", barX + barW - doneW + 8, barY + 16, onAccent());
      hit(barX + barW - doneW - 4, barY + 4, doneW, 24, this::close);
      float resetX = barX + barW - doneW - resetW - 10;
      round(resetX, barY + 4, resetW, 24, 12, 0xFF16161B);
      text("Reset", resetX + 12, barY + 16, 0xFFF4F4F2);
      hit(resetX, barY + 4, resetW, 24, () -> {
         for (Object entry : elements) ((HudElement) entry).updateState7();
         HudElements.updateState();
      });

      float view = resetX - barX - 12;
      float px = barX + 6 - chips.offset, total = 0;
      beginScroll(barX + 6, barY, view, 32, chips);
      for (Object entry : elements) {
         Module module = (Module) entry;
         float cw = textWidth(module.getName()) + 18;
         round(px, barY + 6, cw, 20, 10, module.isEnabled() ? accent() : 0xFF16161B);
         text(module.getName(), px + 9, barY + 16, module.isEnabled() ? onAccent() : 0xFF7A7A84);
         hit(px, barY + 4, cw, 24, module::toggle);
         px += cw + 4;
         total += cw + 4;
      }
      endScroll();
      // Scrolling is vertical everywhere else; here the arrows move the row of names.
      chips.clamp(total, view);
   }

   @Override
   public boolean mouseScrolled(double mouseX, double mouseY, double horizontal, double vertical) {
      chips.offset -= (float) (vertical + horizontal) * 40;
      return true;
   }
}

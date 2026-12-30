package cc.jtu;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.DrawContext;

/** Drag the HUD elements where you want them; the list on the left switches them on and off. */
public final class HudScreen extends GuiBase {
   private static final Scroll list = new Scroll();
   private static String chosen = "";
   private float grabX, grabY;
   private boolean moving;

   public HudScreen() {
      skipIntro();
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
      context.fill(0, 0, width, height, 0x1F000000);
   }

   @Override
   void pressedOn(float x, float y) {
      grabX = x;
      grabY = y;
      moving = false;
   }

   @Override
   public boolean mouseReleased(net.minecraft.client.gui.Click click) {
      moving = false;
      return super.mouseReleased(click);
   }

   private static String title(HudElement element) {
      String name = element.computeString();
      return name != null ? name : ((Module) element).getName();
   }

   @Override
   void draw() {
      // HUD layouts use their own 1080p-like units.
      float scale = width / (float) UiViewport.getWidth() / (width / vw());
      List<HudElement> elements = new ArrayList<>();
      for (Object entry : HudElements.computeList()) elements.add((HudElement) entry);

      HudElement picked = null;
      for (HudElement element : elements) {
         HudLayout layout = element.computeHudLayout();
         if (layout == null || !HudElements.testHudElement(element)) continue;
         float x = layout.getX() * scale, y = layout.getY() * scale;
         float w = Math.max(16, layout.getWidth() * scale), h = Math.max(12, layout.getHeight() * scale);
         String id = ((Module) element).getName();
         boolean on = id.equals(chosen);
         if (on) {
            picked = element;
            round(x - 1.5F, y - 1.5F, w + 3, 1, 0, 0xFFF4F4F2);
            round(x - 1.5F, y + h + 0.5F, w + 3, 1, 0, 0xFFF4F4F2);
            round(x - 1.5F, y - 1, 1, h + 2, 0, 0xFFF4F4F2);
            round(x + w + 0.5F, y - 1, 1, h + 2, 0, 0xFFF4F4F2);
         } else {
            dashed(x - 1, y - 1, w + 2, h + 2, 0x70FFFFFF);
         }
         float startX = layout.getX(), startY = layout.getY(), startW = layout.getWidth();
         hit(x, y, w, h, () -> chosen = id);
         handle(x, y, w, h, (px, py) -> {
            chosen = id;
            moving = true;
            float nx = startX + (px - grabX) / scale;
            // Snaps to the middle of the screen.
            float middle = (nx + layout.getWidth() / 2) * scale;
            if (Math.abs(middle - vw() / 2) < 6) nx = vw() / 2 / scale - layout.getWidth() / 2;
            layout.setPosition(nx, startY + (py - grabY) / scale);
            layout.clampToViewport();
         });
         if (on) {
            for (int corner = 0; corner < 4; corner++) {
               float cx = corner % 2 == 0 ? x : x + w, cy = corner < 2 ? y : y + h;
               round(cx - 3.5F, cy - 3.5F, 7, 7, 99, 0xFFF4F4F2);
               int sign = corner % 2 == 0 ? -1 : 1;
               handle(cx - 8, cy - 8, 16, 16, (px, py) -> {
                  float natural = element.getFloatConstant2();
                  if (natural > 0) element.updateState5((startW + sign * (px - grabX) / scale) / natural);
                  element.updateState8();
               });
            }
            String tag = title(element) + " · " + Math.round(element.computeFloat6() * 100) + "%";
            float tw = boldWidth(tag, 7) + 14, ty = y > 22 ? y - 18 : y + h + 5;
            round(x, ty, tw, 14, 99, accent());
            bold(tag, x + 7, ty + 2, 7, onAccent());
         }
      }
      if (moving) {
         for (float y = 0; y < vh(); y += 7) round(vw() / 2 - 0.4F, y, 0.8F, 4, 0, 0x90FFFFFF);
      }
      String hint = "Drag to move · drag a corner to resize";
      label(hint, vw() / 2 - labelWidth(hint, 7) / 2, vh() - 12, 7, 0xFFE0E0E4);

      if (picked != null) popup(picked, scale);
      HudLayout under = picked == null ? null : picked.computeHudLayout();
      drawer(elements, under != null && under.getX() * scale < 160 ? vw() - 156 : 8);
   }

   private void popup(HudElement element, float scale) {
      HudLayout layout = element.computeHudLayout();
      float x = Math.max(162, Math.min(vw() - 236, layout.getX() * scale + layout.getWidth() * scale / 2 - 114));
      float below = (layout.getY() + layout.getHeight()) * scale + 12;
      float y = layout.getY() * scale > 116 ? layout.getY() * scale - 116 : Math.min(vh() - 108, below);
      round(x, y, 228, 92, 14, 0xFF2C2C34);
      round(x + 1, y + 1, 226, 90, 13, bg(0x0C0C0F));
      hit(x, y, 228, 92, () -> {});
      bold(title(element), x + 12, y + 8, 10, 0xFFF4F4F2);
      glyph(0xf00d, x + 205, y + 8, 10, 0xFF90909A);
      hit(x + 196, y + 2, 28, 22, () -> chosen = "");
      float size = element.computeFloat6();
      label("Scale", x + 12, y + 29, 8, 0xFFB7B7BE);
      String percent = Math.round(size * 100) + "%";
      label(percent, x + 216 - labelWidth(percent, 8), y + 29, 8, 0xFFF4F4F2);
      float part = Math.max(0, Math.min(1, (size - 0.4F) / 1.6F));
      round(x + 12, y + 45, 204, 3, 99, 0xFF26262D);
      round(x + 12, y + 45, 204 * part, 3, 99, accent());
      round(x + 12 + 204 * part - 4.5F, y + 42, 9, 9, 99, accent());
      float from = x + 12;
      handle(x + 8, y + 37, 212, 18, (px, py) -> {
         element.updateState5(0.4F + 1.6F * Math.max(0, Math.min(1, (px - from) / 204)));
         element.updateState8();
      });
      button(x + 12, y + 60, 99, 22, "Reset position", 0xe00b, 0, () -> {
         element.updateState7();
         HudElements.updateState();
      });
      button(x + 117, y + 60, 99, 22, "Settings", 0xf013, 0, () -> {
         Module module = (Module) element;
         PanelScreen.openDetails(module);
      });
   }

   private void drawer(List<HudElement> elements, float left) {
      float h = vh() - 16;
      round(left, 8, 148, h, 16, 0xFF2C2C34);
      round(left + 1, 9, 146, h - 2, 15, bg(0x0C0C0F));
      hit(left, 8, 148, h, () -> {});
      bold("HUD editor", left + 12, 17, 12, 0xFFF4F4F2);
      int on = 0;
      for (HudElement element : elements) if (((Module) element).isEnabled()) on++;
      label(on + " of " + elements.size() + " on", left + 12, 34, 7.5F, 0xFF6F6F78);
      float view = h - 79;
      beginScroll(left + 4, 49, 140, view, list);
      for (int i = 0; i < elements.size(); i++) {
         HudElement element = elements.get(i);
         Module module = (Module) element;
         float y = 49 + i * 24 - list.offset;
         if (y + 22 < 49 || y > 49 + view) continue;
         boolean current = module.getName().equals(chosen);
         if (current) round(left + 6, y, 136, 22, 8, 0xFF23232B);
         label(cut(title(element), 92, 8.5F), left + 13, y + 5.25F, 8.5F, module.isEnabled() ? 0xFFF4F4F2 : 0xFF70707A);
         pip(left + 111, y + 4.5F, module.isEnabled());
         hit(left + 6, y, 100, 22, () -> chosen = module.getName());
         hit(left + 106, y, 36, 22, () -> {
            module.toggle();
            chosen = module.getName();
         });
      }
      endScroll();
      list.clamp(elements.size() * 24, view);
      button(left + 8, vh() - 39, 60, 22, "Reset all", 0, 0, () -> {
         for (HudElement element : elements) element.updateState7();
         HudElements.updateState();
      });
      button(left + 74, vh() - 39, 66, 22, "Done", 0, 1, this::close);
   }
}

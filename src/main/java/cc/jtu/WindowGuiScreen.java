package cc.jtu;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** The ClickGUI: one window per category, each movable, resizable and foldable, and a toolbar at the bottom. */
public final class WindowGuiScreen extends GuiBase {
   private static final Map<ModuleCategory, Scroll> scrolls = new HashMap<>();
   private static final Map<ModuleCategory, Float> heights = new HashMap<>();
   private static final List<ModuleCategory> order = new ArrayList<>();
   private static String open = "";
   private static final Map<ModuleCategory, String> tabs = new HashMap<>();
   private float grabX, grabY;
   private GuiState.Box moving;

   @Override
   String style() {
      return "ClickGUI";
   }

   /** Where a window starts: x, y, width, height (0 for as tall as its rows) and folded (1). */
   private float[] start(ModuleCategory category) {
      return switch (category) {
         case COMBAT -> new float[] {10, 10, 198, 306, 0};
         case MOVEMENT -> new float[] {216, 10, 146, 160, 0};
         case PLAYER -> new float[] {216, 178, 146, 130, 1};
         case SCRIPTS -> new float[] {216, 214, 146, 110, 1};
         case RENDER -> new float[] {410, 24, 158, 270, 0};
         case CLIENT -> new float[] {vw() - 164, 10, 154, 0, 0};
         default -> new float[] {216, 250, 146, 0, 1};
      };
   }

   private GuiState.Box box(ModuleCategory category) {
      GuiState.Box box = GuiState.get().windows.computeIfAbsent("v2_" + category.name(), name -> new GuiState.Box());
      if (Float.isNaN(box.x) || box.w == 0) {
         float[] at = start(category);
         box.x = at[0];
         box.y = at[1];
         box.w = at[2];
         box.h = at[3];
         box.collapsed = at[4] == 1;
      }
      box.w = Math.max(120, Math.min(box.w, vw() - 4));
      if (box.h != 0) box.h = Math.max(70, Math.min(box.h, vh() - 4));
      box.x = Math.max(40 - box.w, Math.min(box.x, vw() - 40));
      box.y = Math.max(0, Math.min(box.y, vh() - 28));
      return box;
   }

   private float height(ModuleCategory category, GuiState.Box box) {
      if (box.collapsed) return 28;
      if (box.h != 0) return box.h;
      return Math.max(60, Math.min(vh() - box.y - 44, heights.getOrDefault(category, 200.0F)));
   }

   @Override
   void draw() {
      List<ModuleCategory> categories = categories();
      order.retainAll(categories);
      for (ModuleCategory category : categories) if (!order.contains(category)) order.add(category);
      if (moving != null) {
         for (float y = 0; y < vh(); y += 7) round(vw() / 2 - 0.4F, y, 0.8F, 4, 0, 0x60FFFFFF);
      }
      for (ModuleCategory category : order) {
         if (!GuiState.get().hiddenWindows.contains(category.name())) window(category, box(category));
      }
      toolbar(categories);
   }

   @Override
   void pressedOn(float x, float y) {
      moving = null;
      // The last window drawn is on top, so look from the end.
      for (int i = order.size() - 1; i >= 0; i--) {
         if (GuiState.get().hiddenWindows.contains(order.get(i).name())) continue;
         GuiState.Box box = box(order.get(i));
         if (x >= box.x && x < box.x + box.w && y >= box.y && y < box.y + height(order.get(i), box)) {
            grabX = x - box.x;
            grabY = y - box.y;
            order.add(order.remove(i));
            return;
         }
      }
   }

   @Override
   public boolean mouseReleased(net.minecraft.client.gui.Click click) {
      moving = null;
      return super.mouseReleased(click);
   }

   private void window(ModuleCategory category, GuiState.Box box) {
      float x = box.x, y = box.y, w = box.w, h = height(category, box);
      box(x, y, w, h, 13, bg(0x0C0C0F), moving == box ? 0xFF8A8A94 : 0xFF2A2A32);
      hit(x, y, w, h, () -> {});
      round(x + 1, y + 1, w - 2, 27, 12, 0xFF17171C);
      if (!box.collapsed) {
         round(x + 1, y + 15, w - 2, 13, 0, 0xFF17171C);
         round(x + 1, y + 28, w - 2, 1, 0, 0xFF222229);
      }
      handle(x, y, w, 28, (px, py) -> {
         moving = box;
         float nx = px - grabX;
         if (Math.abs(nx - vw() / 2) < 6) nx = vw() / 2;
         else if (Math.abs(nx + box.w - vw() / 2) < 6) nx = vw() / 2 - box.w;
         box.x = nx;
         box.y = py - grabY;
      });
      glyph(categoryIcon(category), x + 9, y + 8, 12, 0xFFF4F4F2);
      bold(category.getName(), x + 28, y + 7.5F, 10, 0xFFF4F4F2);
      String count = String.valueOf(modules(category).size());
      label(count, x + w - 25 - labelWidth(count, 7.5F), y + 9, 7.5F, 0xFF70707A);
      label(box.collapsed ? "+" : "–", x + w - 16, y + 7, 11, 0xFF70707A);
      hit(x + w - 24, y, 24, 28, () -> box.collapsed = !box.collapsed);
      if (box.collapsed) return;

      Scroll scroll = scrolls.computeIfAbsent(category, key -> new Scroll());
      float top = y + 31, view = h - 36;
      String tab = tabs.getOrDefault(category, "All");
      if (ModuleArt.tabbed(category)) {
         round(x + 4, y + 32, w - 8, 19, 7, 0xFF08080A);
         float each = (w - 12) / ModuleArt.TABS.length;
         for (int i = 0; i < ModuleArt.TABS.length; i++) {
            String name = ModuleArt.TABS[i];
            float tx = x + 6 + i * each;
            boolean current = tab.equals(name);
            if (current) round(tx, y + 34, each, 15, 5, 0xFF2C2C35);
            int ink = current ? 0xFFF4F4F2 : 0xFF70707A;
            if (each >= 28) label(name, tx + each / 2 - labelWidth(name, 7.5F) / 2, y + 36, 7.5F, ink);
            else glyph(ModuleArt.tabIcon(name), tx + each / 2 - 5, y + 36.5F, 10, ink);
            hit(tx, y + 32, each, 19, () -> {
               tabs.put(category, name);
               scroll.offset = 0;
            });
         }
         top += 24;
         view -= 24;
      }
      beginScroll(x + 1, top, w - 2, view, scroll);
      float at = top + 1 - scroll.offset;
      String query = search.toLowerCase(Locale.ROOT);
      for (Module module : modules(category)) {
         if (!module.getName().toLowerCase(Locale.ROOT).contains(query)) continue;
         if (query.isEmpty() && ModuleArt.tabbed(category) && !tab.equals("All") && !ModuleArt.group(module).equals(tab)) continue;
         boolean on = module.isEnabled(), expanded = open.equals(module.getName());
         if (on) round(x + 4, at, w - 8, 20, 7, accent());
         else if (expanded || over(x + 4, at, w - 8, 20)) round(x + 4, at, w - 8, 20, 7, 0xFF1D1D23);
         int ink = on ? onAccent() : 0xFFC4C4CA;
         boolean fav = favorite(module);
         String name = cut(module.getName(), w - (fav ? 48 : 36), 9);
         label(name, x + 11, at + 4, 9, ink);
         if (fav) glyph(0xf005, x + 16 + labelWidth(name, 9), at + 6, 8, MenuTheme.raw(ClickGuiModule.guiStar.getRgb()));
         glyph(0xf013, x + w - 20, at + 5.5F, 9, alpha(on ? onAccent() : 0xFFC4C4CA, 0.45F));
         hit(x + 4, at, w - 8, 20, module::toggle, () -> toggleFavorite(module));
         hit(x + w - 28, at, 24, 20, () -> open = expanded ? "" : module.getName());
         at += 21;
         if (expanded) {
            float from = at;
            float used = compactRows(module, x + 15, at + 2, w - 27, null);
            at += used + 4;
            label("Favorite", x + 15, at, 7.5F, 0xFFA8A8B0);
            glyph(0xf005, x + w - 22, at + 0.5F, 10, fav ? MenuTheme.raw(ClickGuiModule.guiStar.getRgb()) : 0xFF3C3C44);
            hit(x + 6, at - 3, w - 10, 16, () -> toggleFavorite(module));
            at += 16;
            round(x + 8, from + 1, 2, at - from - 4, 1, 0xFF3A3A44);
         }
      }
      endScroll();
      float content = at + scroll.offset - top;
      scroll.clamp(content, view);
      heights.put(category, content + (top - y) + 6);
      grip(x + w - 3, y + h - 3);
      handle(x + w - 16, y + h - 16, 18, 18, (px, py) -> {
         box.w = px - box.x + 5;
         box.h = py - box.y + 5;
      });
   }

   private void toolbar(List<ModuleCategory> categories) {
      String query = search.isEmpty() ? "Search" : search + (typingSearch ? "_" : "");
      float find = Math.max(68, Math.min(150, labelWidth(query, 8.5F) + 36));
      float reset = labelWidth("Reset layout", 8.5F) + 30, panel = labelWidth("Panel", 8.5F) + 30;
      float w = 8 + find + categories.size() * 27 + 10 + reset + panel;
      float x = (vw() - w) / 2, y = vh() - 39;
      box(x, y, w, 32, 99, 0xFF0E0E10, 0xFF222226);
      hit(x, y, w, 32, () -> {});
      round(x + 4, y + 4, find, 24, 99, 0xFF1B1B21);
      glyph(0xf002, x + 15, y + 10.5F, 11, 0xFFA0A0A8);
      label(cut(query, find - 34, 8.5F), x + 31, y + 10.25F, 8.5F, search.isEmpty() ? 0xFFA0A0A8 : 0xFFF4F4F2);
      hit(x + 4, y + 4, find, 24, () -> typingSearch = true);
      float at = x + 7 + find;
      for (ModuleCategory category : categories) {
         boolean shown = !GuiState.get().hiddenWindows.contains(category.name());
         if (shown) round(at, y + 4, 24, 24, 99, accent());
         glyph(categoryIcon(category), at + 6.5F, y + 10.5F, 11, shown ? onAccent() : 0xFF70707A);
         hit(at, y + 3, 26, 26, () -> {
            if (!GuiState.get().hiddenWindows.remove(category.name())) GuiState.get().hiddenWindows.add(category.name());
         });
         at += 27;
      }
      round(at + 2, y + 8.5F, 1, 15, 0, 0xFF2C2C34);
      at += 8;
      glyph(0xf009, at + 7, y + 10.5F, 11, 0xFFC4C4CA);
      label("Reset layout", at + 23, y + 10.25F, 8.5F, 0xFFC4C4CA);
      hit(at, y + 4, reset, 24, () -> {
         GuiState.get().resetLayout();
         GuiState.get().hiddenWindows.clear();
      });
      at += reset;
      glyph(0xf065, at + 7, y + 10.5F, 11, 0xFFC4C4CA);
      label("Panel", at + 23, y + 10.25F, 8.5F, 0xFFC4C4CA);
      hit(at, y + 4, panel, 24, () -> {
         ClickGuiModule.guiStyle.select("Panel");
         ClickGuiModule.showMenu();
      });
   }
}

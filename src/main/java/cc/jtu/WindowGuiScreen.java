package cc.jtu;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** The ClickGUI: one window per category. Each can be moved, resized and folded. */
public final class WindowGuiScreen extends GuiBase {
   private static final Map<ModuleCategory, Scroll> scrolls = new HashMap<>();
   private static final List<ModuleCategory> order = new ArrayList<>();
   private static String open = "";
   private static final Map<ModuleCategory, String> tabs = new HashMap<>();
   private float grabX, grabY;

   @Override
   String style() {
      return "ClickGUI";
   }

   private GuiState.Box box(ModuleCategory category, int index, int count) {
      GuiState.Box box = GuiState.get().windows.computeIfAbsent(category.name(), name -> new GuiState.Box());
      if (Float.isNaN(box.x) || box.w == 0) {
         int perRow = Math.max(1, Math.min(count, (int) ((vw() - 8) / 130)));
         box.w = 126;
         box.h = Math.min(260, vh() - 44);
         box.x = 8 + index % perRow * 131;
         box.y = index < perRow ? 8 : vh() - 30 - (index / perRow - 1) * 28;
         box.collapsed = index >= perRow;
      }
      box.w = Math.max(100, Math.min(box.w, vw() - 4));
      box.h = Math.max(70, Math.min(box.h, vh() - 4));
      box.x = Math.max(40 - box.w, Math.min(box.x, vw() - 40));
      box.y = Math.max(0, Math.min(box.y, vh() - 24));
      return box;
   }

   @Override
   void draw() {
      List<ModuleCategory> categories = categories();
      order.retainAll(categories);
      for (ModuleCategory category : categories) if (!order.contains(category)) order.add(category);
      for (ModuleCategory category : order) window(category, box(category, categories.indexOf(category), categories.size()));
      if (!search.isEmpty()) {
         String query = "Search: " + search;
         round(vw() / 2 - textWidth(query) / 2 - 10, vh() - 24, textWidth(query) + 20, 20, corner(8), 0xFF000000);
         text(query, vw() / 2 - textWidth(query) / 2, vh() - 14, TEXT);
      }
   }

   @Override
   void pressedOn(float x, float y) {
      // The last window drawn is on top, so look from the end.
      for (int i = order.size() - 1; i >= 0; i--) {
         GuiState.Box box = GuiState.get().windows.get(order.get(i).name());
         float h = box.collapsed ? 24 : box.h;
         if (x >= box.x && x < box.x + box.w && y >= box.y && y < box.y + h) {
            grabX = x - box.x;
            grabY = y - box.y;
            order.add(order.remove(i));
            return;
         }
      }
   }

   private void window(ModuleCategory category, GuiState.Box box) {
      float x = box.x, y = box.y, w = box.w, h = box.collapsed ? 24 : box.h;
      box(x, y, w, h, corner(10), bg(BG), 0xFF4A4A4A);
      hit(x, y, w, h, () -> {});
      handle(x, y, w, 24, (px, py) -> {
         box.x = px - grabX;
         box.y = py - grabY;
      });
      icon(categoryIcon(category), x + 13, y + 12, TEXT);
      text(fit(category.getName(), w - 48), x + 25, y + 12, TEXT);
      round(x + w - 21, y + 4, 16, 16, 8, 0xFF222222);
      icon(box.collapsed ? 0xf067 : 0xf068, x + w - 13, y + 12, TEXT);
      hit(x + w - 24, y, 24, 24, () -> box.collapsed = !box.collapsed);
      if (box.collapsed) return;

      Scroll scroll = scrolls.computeIfAbsent(category, key -> new Scroll());
      float top = y + 25, view = h - 30;
      String tab = tabs.getOrDefault(category, "All");
      if (ModuleArt.tabbed(category)) {
         float each = (w - 8) / ModuleArt.TABS.length;
         for (int i = 0; i < ModuleArt.TABS.length; i++) {
            String name = ModuleArt.TABS[i];
            float tx = x + 4 + i * each;
            boolean current = tab.equals(name);
            round(tx + 1, top, each - 2, 18, corner(6), current ? accent() : solid(over(tx, top, each, 18) ? HOVER : CARD));
            // The windows are narrow, so the tabs are icons only.
            icon(ModuleArt.tabIcon(name), tx + each / 2, top + 9, current ? onAccent() : 0xFF9A9A9A);
            hit(tx, top, each, 18, () -> {
               tabs.put(category, name);
               scroll.offset = 0;
            });
         }
         top += 21;
         view -= 21;
      }
      beginScroll(x + 2, top, w - 4, view, scroll);
      float at = top - scroll.offset;
      String query = search.toLowerCase(Locale.ROOT);
      for (Module module : modules(category)) {
         if (!module.getName().toLowerCase(Locale.ROOT).contains(query)) continue;
         if (query.isEmpty() && ModuleArt.tabbed(category) && !tab.equals("All") && !ModuleArt.group(module).equals(tab)) continue;
         boolean on = module.isEnabled(), expanded = open.equals(module.getName());
         round(x + 4, at, w - 8, 22, corner(7), solid(on ? CARD_ON : over(x + 4, at, w - 8, 22) ? HOVER : CARD));
         if (on) round(x + 4, at + 5, 2, 12, 1, accent());
         boolean fav = favorite(module);
         if (fav) star(x + 13, at + 11, true);
         text(fit(module.getName(), w - (fav ? 62 : 52)), x + (fav ? 20 : 10), at + 11, on ? TEXT : 0xFFB4B4B4);
         toggle(x + w - 37, at + 2.5F, on);
         Runnable expand = () -> open = expanded ? "" : module.getName();
         hit(x + 4, at, w - 8, 22, expand, () -> toggleFavorite(module));
         hit(x + w - 40, at, 36, 22, module::toggle);
         at += 24;
         if (expanded) {
            round(x + 6, at, w - 12, 20, corner(6), solid(CARD));
            text(fit("Favorite", w - 40), x + 13, at + 10, DIM);
            star(x + w - 17, at + 10, fav);
            hit(x + 6, at, w - 12, 20, () -> toggleFavorite(module));
            at += 23;
            at += settingRows(module, x + 6, at, w - 12);
         }
      }
      endScroll();
      scroll.clamp(at + scroll.offset - top, view);
      grip(x + w - 2, y + h - 2);
      handle(x + w - 18, y + h - 18, 20, 20, (px, py) -> {
         box.w = px - box.x + 4;
         box.h = py - box.y + 4;
      });
   }
}

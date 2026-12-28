package cc.jtu;

import cc.jtu.combat.Access;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** The three column panel: categories, module cards and the settings of the chosen module. Movable and resizable. */
public final class PanelScreen extends GuiBase {
   private static final Scroll list = new Scroll();
   private static final Scroll inspector = new Scroll();
   private static final Scroll side = new Scroll();
   private static String filter = "All";
   private static String tab = "All";
   private float grabX, grabY;

   @Override
   String style() {
      return "Panel";
   }

   private static ModuleCategory category() {
      for (ModuleCategory category : categories()) if (category.name().equals(GuiState.get().category)) return category;
      return categories().get(0);
   }

   private static Module selected() {
      for (ModuleCategory category : categories()) {
         for (Module module : modules(category)) if (module.getName().equals(GuiState.get().selected)) return module;
      }
      return modules(category()).get(0);
   }

   private void select(Module module) {
      GuiState.get().selected = module.getName();
      inspector.offset = 0;
   }

   @Override
   void draw() {
      GuiState.Box box = GuiState.get().panel;
      float minW = Math.min(520, vw() - 8), minH = Math.min(250, vh() - 8);
      if (Float.isNaN(box.x)) {
         box.w = Math.min(780, vw() - 20);
         box.h = Math.min(340, vh() - 20);
         box.x = (vw() - box.w) / 2;
         box.y = (vh() - box.h) / 2;
      }
      box.w = Math.max(minW, Math.min(box.w, vw() - 4));
      box.h = Math.max(minH, Math.min(box.h, vh() - 4));
      box.x = Math.max(60 - box.w, Math.min(box.x, vw() - 60));
      box.y = Math.max(0, Math.min(box.y, vh() - 34));
      float x = box.x, y = box.y, w = box.w, h = box.collapsed ? 34 : box.h;
      int r = corner(16);
      box(x, y, w, h, r, bg(BG), 0xFF4A4A4A);
      hit(x, y, w, h, () -> {});
      header(box, x, y, w);
      if (box.collapsed) return;

      sidebar(x + 6, y + 40, 128, h - 46);
      float iw = Math.max(180, Math.min(260, w * 0.31F));
      cards(x + 140, y + 40, w - 152 - iw, h - 46);
      inspector(x + w - 6 - iw, y + 40, iw, h - 46);
      grip(x + w - 3, y + h - 3);
      handle(x + w - 22, y + h - 22, 24, 24, (px, py) -> {
         box.w = px - box.x + 6;
         box.h = py - box.y + 6;
      });
   }

   private void header(GuiState.Box box, float x, float y, float w) {
      // The whole bar moves the window; the buttons on it are added after and so win.
      handle(x, y, w, 34, (px, py) -> {
         box.x = px - grabX;
         box.y = py - grabY;
      });
      logo(x + 8, y + 6, 22, 255);
      text("JustUse", x + 36, y + 17, TEXT);
      text("This", x + 36 + textWidth("JustUse"), y + 17, DIM);

      float px = x + 140, end = x + w - 62;
      box(px, y + 6, end - px, 22, corner(8), solid(BG), solid(LINE));
      icon(0xf07b, px + 12, y + 17, DIM);
      text("Home  /", px + 22, y + 17, DIM);
      text(category().getName(), px + 27 + textWidth("Home  /"), y + 17, TEXT);
      float sx = px + 60 + textWidth("Home  /") + textWidth(category().getName());
      icon(0xf002, sx, y + 17, DIM);
      String query = typingSearch || !search.isEmpty() ? search + (typingSearch ? "_" : "") : "Search modules";
      text(fit(query, end - sx - 14), sx + 9, y + 17, search.isEmpty() ? DIM : TEXT);
      hit(sx - 8, y + 6, end - sx + 8, 22, () -> typingSearch = true, () -> search = "");

      round(x + w - 56, y + 6, 22, 22, 11, 0xFF222222);
      icon(box.collapsed ? 0xf065 : 0xf068, x + w - 45, y + 17, TEXT);
      hit(x + w - 56, y + 4, 24, 26, () -> box.collapsed = !box.collapsed);
      round(x + w - 28, y + 6, 22, 22, 11, accent());
      icon(0xf00d, x + w - 17, y + 17, onAccent());
      hit(x + w - 30, y + 4, 26, 26, this::close);
   }

   @Override
   void pressedOn(float x, float y) {
      grabX = x - GuiState.get().panel.x;
      grabY = y - GuiState.get().panel.y;
   }

   private void sidebar(float x, float y, float w, float h) {
      small("MODULES", x + 8, y + 6, DIM);
      List<ModuleCategory> categories = categories();
      float navTop = y + 13, navH = h - 13 - 62, step = Math.max(19, Math.min(27, navH / categories.size()));
      beginScroll(x, navTop, w, navH, side);
      float top = navTop - side.offset;
      for (ModuleCategory item : categories) {
         boolean current = item == category() && search.isEmpty();
         if (current || over(x, top, w, step - 1)) round(x, top, w, step - 1, corner(8), solid(current ? 0x1C1C1C : HOVER));
         if (current) round(x, top + 5, 3, step - 11, 1, accent());
         icon(categoryIcon(item), x + 15, top + step / 2, current ? TEXT : DIM);
         text(item.getName(), x + 28, top + step / 2, current ? TEXT : 0xFFB4B4B4);
         int on = 0;
         for (Module module : modules(item)) if (module.isEnabled()) on++;
         if (on > 0) {
            float badge = textWidth(String.valueOf(on)) * 0.8F + 10;
            round(x + w - badge - 6, top + step / 2 - 6.5F, badge, 13, 6, accent());
            small(String.valueOf(on), x + w - badge - 1, top + step / 2, onAccent());
         }
         hit(x, top, w, step, () -> {
            GuiState.get().category = item.name();
            search = "";
            list.offset = 0;
         });
         top += step;
      }
      endScroll();
      side.clamp(step * categories.size(), navH);

      float card = y + h - 58;
      box(x, card, w, 30, corner(9), solid(PANEL), solid(LINE));
      icon(0xf007, x + 15, card + 15, TEXT);
      small(client.world == null ? "Main menu" : client.isInSingleplayer() ? "Singleplayer" : "Server", x + 28, card + 10, TEXT);
      boolean allowed = client.world == null || Access.allowed();
      small(client.world == null ? "No world" : allowed ? "Combat ready" : "Combat locked", x + 28, card + 21, allowed ? 0xFFCFCFCF : DIM);

      int[] glyphs = {0xf0c7, 0xf013, 0xf11c, 0xf009};
      Runnable[] actions = {
         () -> ClickGuiScreen.updateStateForClickGuiTab(ClickGuiTab.CONFIGS),
         () -> {
            for (ModuleCategory item : categories) {
               for (Module module : modules(item)) {
                  if (module instanceof ClickGuiModule) {
                     GuiState.get().category = item.name();
                     select(module);
                  }
               }
            }
         },
         () -> client.setScreen(new KeybindsScreen()),
         () -> JtuClient.INSTANCE.getModuleManager().findFirst(HudEditorModule.class)
               .ifPresent(module -> ((HudEditorModule) module).setScreen())
      };
      float bw = (w - 9) / 4;
      for (int i = 0; i < 4; i++) {
         float bx = x + i * (bw + 3);
         round(bx, y + h - 24, bw, 24, corner(7), solid(over(bx, y + h - 24, bw, 24) ? HOVER : 0x171717));
         icon(glyphs[i], bx + bw / 2, y + h - 12, 0xFFB4B4B4);
         hit(bx, y + h - 24, bw, 24, actions[i]);
      }
   }

   private List<Module> shown() {
      String query = search.toLowerCase(Locale.ROOT);
      List<Module> shown = new ArrayList<>();
      for (ModuleCategory item : categories()) {
         if (query.isEmpty() && !filter.equals("Favorites") && item != category()) continue;
         for (Module module : modules(item)) {
            if (!query.isEmpty() && !module.getName().toLowerCase(Locale.ROOT).contains(query)) continue;
            if (query.isEmpty() && !filter.equals("Favorites") && ModuleArt.tabbed(item) && !tab.equals("All")
                  && !ModuleArt.group(module).equals(tab)) continue;
            if (filter.equals("On") && !module.isEnabled() || filter.equals("Favorites") && !favorite(module)) continue;
            shown.add(module);
         }
      }
      return shown;
   }

   private void cards(float x, float y, float w, float h) {
      box(x, y, w, h, corner(12), bg(PANEL), solid(LINE));
      String title = !search.isEmpty() ? "Search" : filter.equals("Favorites") ? "Favorites" : category().getName();
      float seg = segments(x + w - 6, y + 6, new String[] {"All", "On", "Favorites"}, filter, pick -> {
         filter = pick;
         list.offset = 0;
      });
      scaled(fit(title, (w - seg - 18) / 1.25F), x + 8, y + 16, 1.25F, TEXT);

      List<Module> shown = shown();
      float top = y + 31, view = h - 35;
      if (search.isEmpty() && !filter.equals("Favorites") && ModuleArt.tabbed(category())) {
         float each = (w - 12) / ModuleArt.TABS.length;
         for (int i = 0; i < ModuleArt.TABS.length; i++) {
            String name = ModuleArt.TABS[i];
            float tx = x + 6 + i * each;
            boolean current = tab.equals(name);
            round(tx + 1, top, each - 2, 20, corner(7), current ? accent() : solid(over(tx, top, each, 20) ? HOVER : CARD));
            boolean icons = each > 62;
            float start = tx + each / 2 - (textWidth(name) + (icons ? 13 : 0)) / 2;
            if (icons) icon(ModuleArt.tabIcon(name), start + 4, top + 10, current ? onAccent() : 0xFF9A9A9A);
            text(name, start + (icons ? 13 : 0), top + 10, current ? onAccent() : 0xFFB4B4B4);
            hit(tx, top, each, 20, () -> {
               tab = name;
               list.offset = 0;
            });
         }
         top += 25;
         view -= 25;
      }
      String columns = ClickGuiModule.guiColumns.getSelected();
      int cols = columns.equals("Auto") ? Math.max(1, (int) (w / 175)) : Integer.parseInt(columns);
      float cw = (w - 12 - (cols - 1) * 5) / cols;
      beginScroll(x + 4, top, w - 8, view, list);
      for (int i = 0; i < shown.size(); i++) {
         Module module = shown.get(i);
         float cx = x + 6 + i % cols * (cw + 5), cy = top + i / cols * 49 - list.offset;
         if (cy + 44 < top || cy > top + view) continue;
         boolean on = module.isEnabled(), current = module == selected();
         box(cx, cy, cw, 44, corner(10), solid(on ? CARD_ON : over(cx, cy, cw, 44) ? HOVER : CARD),
               current ? accent() : solid(on ? 0x6A6A6A : LINE));
         round(cx + 8, cy + 8, 28, 28, corner(8), on ? accent() : 0xFF222222);
         icon(moduleIcon(module), cx + 22, cy + 22, on ? onAccent() : 0xFF9A9A9A);
         if (favorite(module)) star(cx + 35, cy + 9, true);
         float room = cw - 82;
         boolean descriptions = ClickGuiModule.guiDescriptions.isOn();
         text(fit(module.getName(), room), cx + 43, cy + (descriptions ? 16 : 22), TEXT);
         if (descriptions) small(fit(module.getDescription(), room / 0.8F), cx + 43, cy + 30, DIM);
         toggle(cx + cw - 37, cy + 13.5F, on);
         hit(cx, cy, cw, 44, () -> select(module), () -> toggleFavorite(module));
         hit(cx + cw - 42, cy, 42, 44, module::toggle);
      }
      endScroll();
      int rows = (shown.size() + cols - 1) / cols;
      list.clamp(rows * 49, view);
      if (shown.isEmpty()) text(filter.equals("Favorites") ? "Tap the star of a module to keep it here" : "Nothing here", x + 14, top + 20, DIM);
      else if (rows * 49 > view) {
         float bar = Math.max(16, view * view / (rows * 49));
         round(x + w - 4, top + (view - bar) * list.offset / (rows * 49 - view), 2, bar, 1, 0xFF4A4A4A);
      }
   }

   private void inspector(float x, float y, float w, float h) {
      box(x, y, w, h, corner(12), bg(PANEL), solid(LINE));
      Module module = selected();
      boolean on = module.isEnabled();
      round(x + 8, y + 8, 28, 28, corner(8), on ? accent() : 0xFF222222);
      icon(moduleIcon(module), x + 22, y + 22, on ? onAccent() : 0xFF9A9A9A);
      scaled(fit(module.getName(), (w - 112) / 1.15F), x + 43, y + 16, 1.15F, TEXT);
      small(module.getCategory().getName() + (on ? "  -  On" : "  -  Off"), x + 43, y + 30, DIM);
      star(x + w - 52, y + 22, favorite(module));
      hit(x + w - 64, y + 8, 24, 28, () -> toggleFavorite(module));
      toggle(x + w - 38, y + 13.5F, on);
      hit(x + w - 42, y + 8, 38, 28, module::toggle);

      float top = y + 42;
      Setting shownAbove = null;
      for (Object object : module.getSettings()) {
         if (object instanceof ChoiceSetting mode && mode.getName().equals("Mode") && module instanceof PvpAiModule) {
            segments(x + w - 6, top, new String[] {"Auto", "Aggressive", "Balanced", "Defensive"}, mode.getSelected(), pick -> {
               for (int i = 0; i < 4 && !mode.getSelected().equals(pick); i++) mode.cycle();
            });
            top += 24;
            shownAbove = mode;
         }
      }
      float view = y + h - 5 - top;
      beginScroll(x + 4, top, w - 8, view, inspector);
      small(fit(module.getDescription(), (w - 16) / 0.8F), x + 8, top + 6 - inspector.offset, DIM);
      float used = 14 + settingRows(module, x + 6, top + 14 - inspector.offset, w - 12, shownAbove);
      endScroll();
      inspector.clamp(used, view);
   }
}

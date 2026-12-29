package cc.jtu;

import cc.jtu.combat.Access;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * The main menu: categories on top, sub-tabs under them, module tiles and a bar with the chosen module's main
 * settings at the bottom. Movable by its top bar and resizable from the bottom right corner.
 */
public final class PanelScreen extends GuiBase {
   private static final int SHEET = 0x0B0B0E, TILE = 0x121216, EDGE = 0x1B1B21, BAR = 0x141419, WHITE = 0xFFF4F4F2,
         INK = 0xFF0A0A0C, MUTED = 0xFF7A7A84, FAINT = 0xFF63636D, GROOVE = 0xFF2A2A33, CARMINE = 0xFFDC143C;
   private static final int[] SWATCHES = {0xF4F4F2, 0xDC143C, 0x9DB8FF, 0xA9D8B8, 0xE5C07B, 0xC9A6FF};
   private static final Scroll grid = new Scroll();
   private static final Scroll details = new Scroll();
   private static String tab = "All";
   private static boolean showDetails;
   private float grabX, grabY;

   @Override
   String style() {
      return "Panel";
   }

   private static ModuleCategory category() {
      for (ModuleCategory category : categories()) if (category.name().equals(GuiState.get().category)) return category;
      return categories().get(0);
   }

   private List<Module> shown() {
      String query = search.toLowerCase(Locale.ROOT);
      List<Module> shown = new ArrayList<>();
      for (ModuleCategory item : categories()) {
         if (query.isEmpty() && item != category()) continue;
         for (Module module : modules(item)) {
            if (!query.isEmpty()) {
               if (module.getName().toLowerCase(Locale.ROOT).contains(query)) shown.add(module);
            } else if (tab.equals("On") ? module.isEnabled() : tab.equals("Favorites") ? favorite(module) : ModuleArt.inTab(module, tab)) {
               shown.add(module);
            }
         }
      }
      return shown;
   }

   /** The chosen module if it is in sight, else the first one in sight. */
   private static Module selected(List<Module> shown) {
      for (Module module : shown) if (module.getName().equals(GuiState.get().selected)) return module;
      return shown.isEmpty() ? null : shown.get(0);
   }

   @Override
   void draw() {
      GuiState.Box box = GuiState.get().panel;
      float minW = Math.min(560, vw() - 8), minH = Math.min(240, vh() - 8);
      if (Float.isNaN(box.x)) {
         box.w = Math.min(776, vw() - 20);
         box.h = Math.min(340, vh() - 20);
         box.x = (vw() - box.w) / 2;
         box.y = (vh() - box.h) / 2;
      }
      box.w = Math.max(minW, Math.min(box.w, vw() - 4));
      box.h = Math.max(minH, Math.min(box.h, vh() - 4));
      box.x = Math.max(60 - box.w, Math.min(box.x, vw() - 60));
      box.y = Math.max(0, Math.min(box.y, vh() - 34));
      float x = box.x, y = box.y, w = box.w, h = box.h;
      int r = corner(16) * 3 / 2;
      box(x, y, w, h, r, bg(SHEET), 0xFF24242B);
      hit(x, y, w, h, () -> {});

      header(box, x, y, w);
      List<Module> shown = shown();
      Module module = selected(shown);
      if (showDetails && module != null) {
         details(module, x, y + 44, w, h - 50);
      } else {
         showDetails = false;
         tabs(x, y + 46, w);
         tiles(shown, module, x + 16, y + 71, w - 32, h - 71 - 57);
         if (module != null) bar(module, x + 12, y + h - 51, w - 24);
      }
      grip(x + w - 3, y + h - 3);
      handle(x + w - 16, y + h - 16, 18, 18, (px, py) -> {
         box.w = px - box.x + 6;
         box.h = py - box.y + 6;
      });
   }

   @Override
   void pressedOn(float x, float y) {
      grabX = x - GuiState.get().panel.x;
      grabY = y - GuiState.get().panel.y;
   }

   private void header(GuiState.Box box, float x, float y, float w) {
      handle(x, y, w, 42, (px, py) -> {
         box.x = px - grabX;
         box.y = py - grabY;
      });
      logo(x + 14, y + 13, 20, 255);

      Runnable[] actions = {
         this::close,
         () -> {
            typingSearch = true;
            showDetails = false;
         },
         () -> client.setScreen(new ConfigsScreen()),
         () -> client.setScreen(new BindsScreen()),
         () -> client.setScreen(new HudScreen()),
         () -> client.setScreen(new ScriptsScreen()),
         () -> client.setScreen(new PlayersScreen()),
         () -> client.setScreen(new ThemesScreen())
      };
      int[] glyphs = {0xf00d, 0xf002, 0xf0c7, 0xf11c, 0xf390, 0xe014, 0xf007, 0xf013};
      for (int i = 0; i < glyphs.length; i++) {
         float bx = x + w - 35 - i * 25;
         round(bx, y + 12, 22, 22, 11, solid(over(bx, y + 11, 24, 24) ? HOVER : 0x16161B));
         icon(glyphs[i], bx + 11, y + 23, 0xFFA0A0A8);
         hit(bx, y + 11, 24, 24, actions[i]);
      }

      List<ModuleCategory> categories = categories();
      float room = w - 46 - (glyphs.length * 25 + 14);
      float full = 0;
      for (ModuleCategory item : categories) full += textWidth(item.getName()) + (item == category() ? 39 : 16);
      boolean compact = full > room;
      float px = x + 44;
      for (ModuleCategory item : categories) {
         boolean current = item == category() && search.isEmpty();
         String name = item.getName();
         float pw = current ? textWidth(name) + 39 : compact ? 22 : textWidth(name) + 16;
         if (current) round(px, y + 9, pw, 28, 14, accent());
         else if (over(px, y + 9, pw, 28)) round(px, y + 9, pw, 28, 14, solid(HOVER));
         if (current) {
            icon(categoryIcon(item), px + 16, y + 23, onAccent());
            text(name, px + 26, y + 23, onAccent());
         } else if (compact) {
            icon(categoryIcon(item), px + 11, y + 23, MUTED);
         } else {
            text(name, px + 8, y + 23, MUTED);
         }
         hit(px, y + 9, pw, 28, () -> {
            GuiState.get().category = item.name();
            search = "";
            tab = "All";
            grid.offset = 0;
            showDetails = false;
         });
         px += pw + 2;
      }
   }

   private void tabs(float x, float y, float w) {
      if (typingSearch || !search.isEmpty()) {
         round(x + 16, y, 220, 19, 9, 0xFF16161B);
         icon(0xf002, x + 28, y + 9.5F, MUTED);
         String query = search.isEmpty() ? "Type to search" : search + (typingSearch ? "_" : "");
         text(fit(query, 180), x + 38, y + 9.5F, search.isEmpty() ? FAINT : WHITE);
         hit(x + 16, y, 196, 19, () -> typingSearch = true);
         icon(0xf00d, x + 224, y + 9.5F, MUTED);
         hit(x + 214, y, 22, 19, () -> search = "");
      } else {
         float px = x + 16;
         for (String name : ModuleArt.tabs(category())) px += tabButton(name, px, y) + 14;
         float right = x + w - 16;
         for (String name : new String[] {"Favorites", "On"}) {
            right -= textWidth(name);
            tabButton(name, right, y);
            right -= 14;
         }
      }
      if (client.world != null && !Access.allowed()) {
         String note = "Combat locked here";
         small(note, x + w / 2 + 40, y + 9.5F, CARMINE);
      }
   }

   private float tabButton(String name, float x, float y) {
      float tw = textWidth(name);
      boolean current = tab.equals(name);
      text(name, x, y + 8, current ? WHITE : FAINT);
      if (current) round(x, y + 17, tw, 2, 1, CARMINE);
      hit(x - 6, y - 3, tw + 12, 24, () -> {
         tab = name;
         grid.offset = 0;
      });
      return tw;
   }

   private void tiles(List<Module> shown, Module chosen, float x, float y, float w, float h) {
      boolean large = search.isEmpty() && category() == ModuleCategory.RENDER;
      float wide = large ? 170 : 112, th = large ? 92 : 58;
      int cols = Math.max(1, Math.round((w + 6) / (wide + 6)));
      float tw = (w - (cols - 1) * 6) / cols;
      beginScroll(x - 3, y - 3, w + 6, h + 6, grid);
      for (int i = 0; i < shown.size(); i++) {
         Module module = shown.get(i);
         float tx = x + i % cols * (tw + 6), ty = y + i / cols * (th + 6) - grid.offset;
         if (ty + th < y - 3 || ty > y + h + 3) continue;
         boolean on = module.isEnabled(), current = module == chosen;
         if (current) round(tx - 2, ty - 2, tw + 4, th + 4, corner(14) + 2, on ? WHITE : 0xFF62626E);
         box(tx, ty, tw, th, corner(14), on ? accent() : solid(over(tx, ty, tw, th) ? HOVER : TILE),
               on ? (current ? solid(SHEET) : accent()) : solid(EDGE));
         int ink = on ? onAccent() : 0xFF7C7C87;
         if (large) icon(moduleIcon(module), tx + tw / 2, ty + th / 2 - 11, 22, ink);
         else icon(moduleIcon(module), tx + 20, ty + 18, 17, ink);
         text(fit(module.getName(), tw - 20), tx + 11, ty + th - 12, on ? onAccent() : 0xFFB4B4BC);
         if (favorite(module)) star(tx + tw - 13, ty + 13, true);
         // A second tap on the chosen tile switches it, so a phone needs no right click.
         hit(tx, ty, tw, th, () -> {
            if (module == chosen) module.toggle();
            else GuiState.get().selected = module.getName();
         }, () -> toggleFavorite(module));
      }
      endScroll();
      int rows = (shown.size() + cols - 1) / cols;
      grid.clamp(rows * (th + 6) - 6, h);
      if (shown.isEmpty()) text(tab.equals("Favorites") ? "Tap the star of a module to keep it here" : "Nothing here", x + 4, y + 14, FAINT);
   }

   private static Setting pick(Module module, Class<? extends Setting> type, String... preferred) {
      Setting first = null;
      for (Object object : module.getSettings()) {
         Setting setting = (Setting) object;
         if (!type.isInstance(setting) || !setting.isVisible()) continue;
         for (String name : preferred) if (setting.getName().equals(name)) return setting;
         if (first == null) first = setting;
      }
      return first;
   }

   private void bar(Module module, float x, float y, float w) {
      boolean on = module.isEnabled();
      round(x, y, w, 42, corner(15), solid(BAR));
      round(x + 9, y + 8, 27, 27, corner(9), on ? accent() : 0xFF222229);
      icon(moduleIcon(module), x + 22.5F, y + 21.5F, 13, on ? onAccent() : 0xFF9A9AA4);
      text(fit(module.getName(), 118), x + 45, y + 15, WHITE);
      if (ClickGuiModule.guiDescriptions.isOn()) small(fit(module.getDescription(), 150), x + 45, y + 29, MUTED);
      star(x + 176, y + 21, favorite(module));
      hit(x + 165, y + 9, 22, 24, () -> toggleFavorite(module));

      float end = x + w;
      toggle(end - 40, y + 12.5F, on);
      hit(end - 46, y + 4, 44, 34, module::toggle);
      float all = end - 150;
      box(all, y + 9, 100, 24, 12, solid(over(all, y + 9, 100, 24) ? HOVER : BAR), 0xFF2E2E38);
      icon(0xf013, all + 15, y + 21, WHITE);
      text("All settings", all + 25, y + 21, WHITE);
      hit(all, y + 7, 100, 28, () -> {
         GuiState.get().selected = module.getName();
         details.offset = 0;
         showDetails = true;
      });

      float left = x + 196, right = all - 12;
      if (pick(module, ColorSetting.class) instanceof ColorSetting color && category() == ModuleCategory.RENDER) {
         for (int i = 0; i < SWATCHES.length && left + 18 < right; i++, left += 20) {
            int rgb = SWATCHES[i];
            if ((color.getRgb() & 0xFFFFFF) == rgb) round(left - 2, y + 12, 19, 19, 9, WHITE);
            round(left, y + 14, 15, 15, 7, solid(rgb));
            hit(left - 2, y + 10, 20, 24, () -> color.setRgba(rgb >> 16 & 255, rgb >> 8 & 255, rgb & 255, color.getAlpha()));
         }
         left += 10;
      } else if (pick(module, ChoiceSetting.class, "Mode", "Shield", "Trigger") instanceof ChoiceSetting choice) {
         float total = 4;
         for (String option : ChoiceSetting.getChoices(choice)) total += textWidth(option) + 16;
         if (left + total < right - 104) {
            round(left, y + 9, total, 24, 12, 0xFF09090B);
            float px = left + 2;
            for (String option : ChoiceSetting.getChoices(choice)) {
               float pw = textWidth(option) + 16;
               boolean current = choice.equals(option);
               if (current) round(px, y + 11, pw, 20, 10, 0xFF2C2C36);
               text(option, px + 8, y + 21, current ? WHITE : MUTED);
               hit(px, y + 9, pw, 24, () -> choice.select(option));
               px += pw;
            }
            left += total + 14;
         } else if (left + 90 < right) {
            // Too many options for a row: one chip that steps through them.
            float cw = Math.min(110, right - left);
            round(left, y + 9, cw, 24, 12, 0xFF09090B);
            small(fit(choice.getName(), (cw - 16) / 0.8F), left + 9, y + 16, MUTED);
            text(fit(choice.getSelected(), cw - 16), left + 9, y + 26, WHITE);
            hit(left, y + 7, cw, 28, choice::cycle);
            left += cw + 14;
         }
      }
      if (right - left >= 80 && pick(module, DoubleSetting.class, "Min Height Above Target", "Distance", "Range") instanceof DoubleSetting slider) {
         float sw = Math.min(130, right - left);
         double span = slider.getMaximum() - slider.getMinimum();
         float part = span > 0 ? (float) ((slider.getValue() - slider.getMinimum()) / span) : 0;
         double number = slider.getValue();
         String value = number == Math.rint(number) ? String.valueOf((long) number) : String.format(Locale.ROOT, "%.2f", number);
         small(value, left + sw - textWidth(value) * 0.8F, y + 13, WHITE);
         small(fit(slider.getName(), (sw - textWidth(value) * 0.8F - 6) / 0.8F), left, y + 13, MUTED);
         round(left, y + 27, sw, 3, 1, GROOVE);
         round(left, y + 27, sw * part, 3, 1, accent());
         round(left + sw * part - 5, y + 23.5F, 10, 10, 5, accent());
         float from = left;
         handle(left - 5, y + 17, sw + 10, 24,
               (px, py) -> slider.setValue(slider.getMinimum() + span * Math.max(0, Math.min(1, (px - from) / sw))));
      }
   }

   private void details(Module module, float x, float y, float w, float h) {
      boolean on = module.isEnabled();
      float cw = Math.min(520, w - 32), cx = x + (w - cw) / 2;
      round(cx, y, 62, 24, 12, 0xFF16161B);
      text("< Back", cx + 14, y + 12, WHITE);
      hit(cx, y, 62, 24, () -> showDetails = false);
      icon(moduleIcon(module), cx + 82, y + 12, 15, WHITE);
      text(fit(module.getName(), cw - 180), cx + 96, y + 12, WHITE);
      star(cx + cw - 52, y + 12, favorite(module));
      hit(cx + cw - 64, y, 24, 24, () -> toggleFavorite(module));
      toggle(cx + cw - 32, y + 3.5F, on);
      hit(cx + cw - 36, y, 38, 24, module::toggle);

      float top = y + 30, view = h - 32;
      beginScroll(cx, top, cw, view, details);
      small(fit(module.getDescription(), cw / 0.8F), cx + 4, top + 6 - details.offset, MUTED);
      float used = 14 + settingRows(module, cx, top + 14 - details.offset, cw);
      endScroll();
      details.clamp(used, view);
   }
}

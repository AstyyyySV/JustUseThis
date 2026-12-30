package cc.jtu;

import java.util.ArrayList;
import java.util.List;

/** The palettes of the menu: cards with a small preview, and the colours of the chosen one. */
public final class ThemesScreen extends RailScreen {
   private static final Scroll list = new Scroll();
   private static final String[] PARTS = {"Background", "Surface", "Accent", "Text", "Favorite star"};
   private int editing = -1;

   @Override
   String page() {
      return "Themes";
   }

   private static int get(MenuTheme.Palette p, int part) {
      return switch (part) {
         case 0 -> p.bg;
         case 1 -> p.surface;
         case 2 -> p.accent;
         case 3 -> p.text;
         default -> p.star;
      };
   }

   /** Built-in palettes are not changed: the first edit makes a copy of the user's own. */
   private static void set(int part, int rgb) {
      MenuTheme.Palette p = MenuTheme.current();
      if (!GuiState.get().themes.contains(p)) {
         p = p.copy(freeName("Custom"));
         GuiState.get().themes.add(p);
      }
      switch (part) {
         case 0 -> p.bg = rgb;
         case 1 -> p.surface = rgb;
         case 2 -> p.accent = rgb;
         case 3 -> p.text = rgb;
         default -> p.star = rgb;
      }
      MenuTheme.select(p);
   }

   private static String freeName(String base) {
      String name = base;
      for (int i = 2; taken(name); i++) name = base + " " + i;
      return name;
   }

   private static boolean taken(String name) {
      for (MenuTheme.Palette p : MenuTheme.BUILT_IN) if (p.name.equals(name)) return true;
      for (MenuTheme.Palette p : GuiState.get().themes) if (p.name.equals(name)) return true;
      return false;
   }

   private void add() {
      MenuTheme.Palette made = MenuTheme.current().copy(freeName("My theme"));
      GuiState.get().themes.add(made);
      MenuTheme.select(made);
   }

   @Override
   void body() {
      List<MenuTheme.Palette> all = new ArrayList<>(List.of(MenuTheme.BUILT_IN));
      all.addAll(GuiState.get().themes);
      heading("Themes", all.size() + " palettes · used by all menus");

      MenuTheme.Palette current = MenuTheme.current();
      beginScroll(81, 62, 428, 284, list);
      for (int i = 0; i < all.size(); i++) {
         MenuTheme.Palette p = all.get(i);
         float x = 81 + i % 3 * 144, y = 64 + i / 3 * 140 - list.offset;
         boolean on = p == current;
         box(x, y, 136, 130, 14, 0xFF121216, on ? 0xFFF4F4F2 : 0xFF22222A);
         box(x + 8, y + 8, 120, 88, 9, MenuTheme.raw(p.bg), 0xFF2A2A32);
         round(x + 13, y + 13, 24, 78, 6, MenuTheme.raw(p.surface));
         for (int j = 0; j < 4; j++) round(x + 43, y + 15 + j * 19, 78, 14, 5, MenuTheme.raw(j == 0 ? p.accent : p.surface));
         label(cut(p.name, 90, 10), x + 10, y + 104, 10, WHITE);
         hit(x, y, 136, 130, () -> {
            MenuTheme.select(p);
            editing = -1;
         });
         if (on) {
            round(x + 108, y + 103, 18, 18, 99, accent());
            mono("✓", x + 114, y + 106, 9, onAccent());
         }
         if (GuiState.get().themes.contains(p)) {
            glyph(0xf00d, x + (on ? 92 : 114), y + 107, 10, FAINT);
            hit(x + (on ? 88 : 108), y + 100, 20, 24, () -> {
               GuiState.get().themes.remove(p);
               if (on) MenuTheme.select(MenuTheme.BUILT_IN[0]);
            });
         }
      }
      float x = 81 + all.size() % 3 * 144, y = 64 + all.size() / 3 * 140 - list.offset;
      dashed(x, y, 136, 130, 0xFF32323A);
      glyph(0xf067, x + 59, y + 46, 18, 0xFFA0A0A8);
      label("New theme", x + 68 - labelWidth("New theme", 9) / 2, y + 71, 9, 0xFFA0A0A8);
      hit(x, y, 136, 130, this::add);
      endScroll();
      list.clamp((all.size() / 3 + 1) * 140 - 8, 282);

      current = MenuTheme.current();
      side(522, 58, 252, 281);
      bold(cut(current.name, 224, 14), 536, 70, 14, WHITE);
      label("Applies instantly", 536, 90, 7.5F, MUTED);
      for (int k = 0; k < PARTS.length; k++) {
         float row = 110 + k * 30;
         int rgb = get(current, k), part = k;
         round(532, row, 232, 26, 9, editing == k || over(532, row, 232, 26) ? 0xFF1D1D24 : 0xFF15151A);
         label(PARTS[k], 542, row + 7, 8.5F, 0xFFC4C4CA);
         label(String.format("#%06X", rgb), 690, row + 7, 8, FAINT);
         box(740, row + 6, 14, 14, 99, MenuTheme.raw(rgb), 0xFF55555E);
         hit(532, row, 232, 26, () -> editing = editing == part ? -1 : part);
      }
      if (editing < 0) {
         button(536, 268, 224, 28, "Save as my theme", 0, 1, this::add);
         label("Edit any color and it becomes a custom theme.", 536, 306, 7.5F, FAINT);
      } else {
         int rgb = get(current, editing), part = editing;
         for (int i = 0; i < 3; i++) {
            float row = 266 + i * 23;
            int shift = 16 - i * 8, value = rgb >> shift & 255;
            label(new String[] {"Red", "Green", "Blue"}[i], 536, row, 7.5F, MUTED);
            label(String.valueOf(value), 760 - labelWidth(String.valueOf(value), 7.5F), row, 7.5F, WHITE);
            round(536, row + 14, 224, 3, 99, 0xFF26262D);
            round(536, row + 14, 224 * value / 255.0F, 3, 99, accent());
            round(536 + 224 * value / 255.0F - 4.5F, row + 11, 9, 9, 99, accent());
            handle(530, row + 6, 236, 18, (px, py) -> {
               int now = Math.round(255 * Math.max(0, Math.min(1, (px - 536) / 224)));
               int old = get(MenuTheme.current(), part);
               set(part, old & ~(255 << shift) | now << shift);
            });
         }
      }
   }
}

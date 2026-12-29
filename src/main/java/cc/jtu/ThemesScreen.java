package cc.jtu;

/** Colour sets for the menu, plus the theme the HUD elements use. */
public final class ThemesScreen extends SheetScreen {
   private static final Scroll list = new Scroll();
   private static final String[] NAMES = {"Onyx", "Carmine", "Ice", "Sage", "Gold", "Violet"};
   private static final int[] ACCENTS = {0xF4F4F2, 0xDC143C, 0x9DB8FF, 0xA9D8B8, 0xE5C07B, 0xC9A6FF};

   @Override
   String title() {
      return "Themes";
   }

   @Override
   void body(float x, float y, float w, float h) {
      beginScroll(x, y, w, h, list);
      float top = y - list.offset;
      text("Menu accent", x + 4, top + 8, MUTED);
      float cw = (w - 30) / 6;
      int current = ClickGuiModule.guiAccent.getRgb() & 0xFFFFFF;
      for (int i = 0; i < NAMES.length; i++) {
         float cx = x + i * (cw + 6);
         int rgb = ACCENTS[i];
         box(cx, top + 18, cw, 62, corner(12), solid(ROW), current == rgb ? solid(rgb) : solid(0x1B1B21));
         round(cx + cw / 2 - 11, top + 28, 22, 22, 11, solid(rgb));
         text(NAMES[i], cx + cw / 2 - textWidth(NAMES[i]) / 2, top + 66, WHITE);
         hit(cx, top + 18, cw, 62, () -> ClickGuiModule.guiAccent.setRgba(rgb >> 16 & 255, rgb >> 8 & 255, rgb & 255, 255));
      }
      float next = top + 90;
      for (Module module : modules(ModuleCategory.CLIENT)) {
         if (module instanceof ClickGuiModule) next += settingRows(module, x, next, w) + 8;
      }
      endScroll();
      list.clamp(next - top, h);
   }
}

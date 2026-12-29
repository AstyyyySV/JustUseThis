package cc.jtu;

/** A menu page: the panel's sheet with a title, a back button and a close button. */
abstract class SheetScreen extends GuiBase {
   static final int WHITE = 0xFFF4F4F2, MUTED = 0xFF7A7A84, FAINT = 0xFF63636D, CARMINE = 0xFFDC143C,
         SHEET = 0x0B0B0E, ROW = 0x121216, FIELD = 0xFF16161B;

   @Override
   String style() {
      return ClickGuiModule.guiStyle.getSelected();
   }

   abstract String title();

   /** Draws inside the sheet, below the title bar. */
   abstract void body(float x, float y, float w, float h);

   @Override
   void draw() {
      float w = Math.min(776, vw() - 16), h = Math.min(340, vh() - 12);
      float x = (vw() - w) / 2, y = (vh() - h) / 2;
      box(x, y, w, h, corner(16) * 3 / 2, bg(SHEET), 0xFF24242B);
      chip("< Menu", x + 14, y + 11, false, ClickGuiModule::showMenu);
      scaled(title(), x + 92, y + 23, 1.25F, WHITE);
      round(x + w - 37, y + 11, 24, 24, 12, FIELD);
      icon(0xf00d, x + w - 25, y + 23, WHITE);
      hit(x + w - 39, y + 9, 28, 28, this::close);
      body(x + 14, y + 44, w - 28, h - 56);
   }

   /** A pill button; returns its width. */
   float chip(String label, float x, float y, boolean filled, Runnable tap) {
      float width = textWidth(label) + 22;
      round(x, y, width, 24, 12, filled ? accent() : solid(over(x, y, width, 24) ? HOVER : 0x16161B));
      text(label, x + 11, y + 12, filled ? onAccent() : WHITE);
      hit(x, y, width, 24, tap);
      return width;
   }

   /** The text box used for names and search. */
   void field(String hint, float x, float y, float w) {
      round(x, y, w, 24, 12, FIELD);
      String shown = search.isEmpty() && !typingSearch ? hint : search + (typingSearch ? "_" : "");
      text(fit(shown, w - 20), x + 11, y + 12, search.isEmpty() ? FAINT : WHITE);
      hit(x, y, w, 24, () -> typingSearch = true);
   }

   void row(float x, float y, float w) {
      round(x, y, w, 28, corner(9), solid(over(x, y, w, 28) ? HOVER : ROW));
   }
}

package cc.jtu;

/** A menu page: an 800 by 360 sheet with the rail of pages on the left, as in the approved designs. */
abstract class RailScreen extends GuiBase {
   static final int WHITE = 0xFFF4F4F2, MUTED = 0xFF83838C, FAINT = 0xFF6F6F78, CARMINE = 0xFFDC143C;

   RailScreen() {
      skipIntro();
   }

   @Override
   String style() {
      return ClickGuiModule.guiStyle.getSelected();
   }

   @Override
   boolean framed() {
      return true;
   }

   /** The name under the highlighted rail button. */
   abstract String page();

   abstract void body();

   @Override
   void draw() {
      sheet();
      hit(13, 11, 56, 338, () -> {});
      rail();
      body();
   }

   final void sheet() {
      round(12, 10, 776, 340, 20, 0xFF2C2C34);
      round(13, 11, 774, 338, 19, bg(0x0C0C0F));
      round(13, 11, 56, 338, 19, 0xFF08080A);
      round(50, 11, 19, 338, 0, 0xFF08080A);
      round(69, 11, 1, 338, 0, 0xFF1B1B21);
      logo(30, 23, 22, 255);
   }

   void railItem(String name, int glyph, float y, float h, boolean on, Runnable tap) {
      if (on) round(19, y, 44, h, 12, accent());
      else if (over(19, y, 44, h)) round(19, y, 44, h, 12, 0xFF17171C);
      int ink = on ? onAccent() : 0xFF70707A;
      glyph(glyph, 33.5F, y + 6, 15, ink);
      label(name, 41 - labelWidth(name, 6.5F) / 2, y + 22, 6.5F, ink);
      hit(19, y, 44, h, tap);
   }

   void rail() {
      String[] names = {"Configs", "Themes", "Binds", "Friends", "HUD"};
      int[] glyphs = {0xf07b, 0xf3a5, 0xf11c, 0xe012, 0xf390};
      for (int i = 0; i < names.length; i++) {
         String name = names[i];
         railItem(name, glyphs[i], 46 + i * 42, 37, name.equals(page()), () -> open(name));
      }
      glyph(0xf009, 33.5F, 299, 15, 0xFFA0A0A8);
      label("Modules", 41 - labelWidth("Modules", 6.5F) / 2, 315, 6.5F, 0xFFA0A0A8);
      hit(19, 296, 44, 30, ClickGuiModule::showMenu);
   }

   private void open(String name) {
      if (name.equals(page())) return;
      client.setScreen(switch (name) {
         case "Themes" -> new ThemesScreen();
         case "Binds" -> new BindsScreen();
         case "Friends" -> new PlayersScreen();
         case "HUD" -> new HudScreen();
         default -> new ConfigsScreen();
      });
   }

   /** Title, the line under it and the round close button. */
   void heading(String title, String sub) {
      bold(title, 81, 21, 18, WHITE);
      label(sub, 82, 45, 8, FAINT);
      closeButton(751, 21);
   }

   void closeButton(float x, float y) {
      box(x, y, 25, 25, 99, over(x, y, 25, 25) ? 0xFF1C1C22 : 0xFF0C0C0F, 0xFF26262D);
      glyph(0xf00d, x + 7, y + 7, 11, 0xFFA0A0A8);
      hit(x, y, 25, 25, this::close);
   }

   /** The side card on the right. */
   void side(float x, float y, float w, float h) {
      box(x, y, w, h, 16, 0xFF0F0F13, 0xFF24242B);
   }

   /** A list card. */
   void card(float x, float y, float w, float h, boolean chosen) {
      boolean over = over(x, y, w, h);
      box(x, y, w, h, 12, chosen ? 0xFF1B1B22 : over ? 0xFF17171D : 0xFF121216, chosen ? 0xFF62626C : 0xFF1F1F25);
   }
}

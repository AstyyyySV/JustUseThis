package cc.jtu;

/**
 * The menu palette. The screens are drawn in Onyx colours; another theme moves every neutral grey to the matching
 * place between its own background, surface and text. Coloured pixels and "raw" colours are left alone.
 */
final class MenuTheme {
   static final class Palette {
      String name;
      int bg, surface, accent, text, star;

      Palette() {}

      Palette(String name, int bg, int surface, int accent, int text, int star) {
         this.name = name;
         this.bg = bg;
         this.surface = surface;
         this.accent = accent;
         this.text = text;
         this.star = star;
      }

      Palette copy(String as) {
         return new Palette(as, bg, surface, accent, text, star);
      }
   }

   static final Palette[] BUILT_IN = {
      new Palette("Onyx", 0x0A0A0C, 0x17171C, 0xF4F4F2, 0xF1F1EF, 0xDC143C),
      new Palette("Carmine", 0x10080A, 0x1E1015, 0xDC143C, 0xF6ECEE, 0xFF5C76),
      new Palette("Paper", 0xEDEDE8, 0xFFFFFF, 0x141416, 0x141416, 0xDC143C),
      new Palette("Midnight", 0x0A0D16, 0x141A2A, 0xB9C8FF, 0xE9EDFF, 0xDC143C),
      new Palette("Moss", 0x0B100D, 0x151D18, 0xB8E0C2, 0xECF4EE, 0xDC143C)};

   private MenuTheme() {}

   static Palette current() {
      GuiState state = GuiState.get();
      for (Palette palette : BUILT_IN) if (palette.name.equals(state.theme)) return palette;
      for (Palette palette : state.themes) if (palette.name.equals(state.theme)) return palette;
      return BUILT_IN[0];
   }

   static void select(Palette palette) {
      GuiState.get().theme = palette.name;
      apply(palette);
   }

   static void apply(Palette p) {
      ClickGuiModule.guiAccent.setRgba(p.accent >> 16 & 255, p.accent >> 8 & 255, p.accent & 255, 255);
      ClickGuiModule.guiStar.setRgba(p.star >> 16 & 255, p.star >> 8 & 255, p.star & 255, 255);
   }

   /** A colour that must show as it is, whatever the theme: swatches and theme previews. */
   static int raw(int rgb) {
      return 0xFE000000 | rgb & 0xFFFFFF;
   }

   static int tint(int color) {
      int alpha = color >>> 24;
      if (alpha == 0xFE) return 0xFF000000 | color;
      Palette p = current();
      if (p == BUILT_IN[0]) return color;
      int r = color >> 16 & 255, g = color >> 8 & 255, b = color & 255;
      if (Math.max(r, Math.max(g, b)) - Math.min(r, Math.min(g, b)) > 20) return color;
      float light = (r * 299 + g * 587 + b * 114) / 1000.0F;
      int rgb;
      if (light <= 10) rgb = mix(0, p.bg, 0.9F + light / 100.0F);
      else if (light <= 23) rgb = mix(p.bg, p.surface, (light - 10) / 13.0F);
      else rgb = mix(p.surface, p.text, Math.min(1.0F, (light - 23) / 218.0F));
      return alpha << 24 | rgb;
   }

   static int mix(int from, int to, float amount) {
      int out = 0;
      for (int shift = 0; shift <= 16; shift += 8) {
         int a = from >> shift & 255, b = to >> shift & 255;
         out |= Math.round(a + (b - a) * amount) << shift;
      }
      return out;
   }
}

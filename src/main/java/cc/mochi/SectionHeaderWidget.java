package cc.mochi;

import java.util.Locale;

public final class SectionHeaderWidget {
   private SectionHeaderWidget() {
   }

   public static void updateStateForUiContext(UiContext uiContext, float x2, float y, float floatValue3, String string, String text, float floatValue4) {
      ThemeSnapshot themeSnapshot2 = uiContext.getThemeSnapshot();
      String text2 = string.toUpperCase(Locale.ROOT);
      uiContext.drawVerticallyCenteredText(text2, x2, y, TextStyle.OVERLINE, UiContext.multiplyAlpha(themeSnapshot2.getSecondaryText2(), 0.85F * floatValue4));
      float x = x2 + uiContext.measureText(text2, TextStyle.OVERLINE) + 6.0F;
      if (text != null && !text.isEmpty()) {
         uiContext.drawVerticallyCenteredText(text, x, y, TextStyle.OVERLINE, UiContext.multiplyAlpha(themeSnapshot2.getDisabledText2(), floatValue4));
         x += uiContext.measureText(text, TextStyle.OVERLINE) + 6.0F;
      }

      if (x < x2 + floatValue3) {
         uiContext.getUiRenderContext().fillRect(x, y, x2 + floatValue3 - x, 1.0F, UiContext.multiplyAlpha(themeSnapshot2.getHairline2(), 0.6F * floatValue4));
      }
   }
}

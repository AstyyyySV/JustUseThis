package cc.mochi;

import java.awt.Color;
import java.util.List;

public final class ThemePresetStrip {
   private ThemePresetStrip() {
   }

   static void updateStateForUiContext(UiContext uiContext, float floatValue, float floatValue2, float floatValue3, float floatValue4) {
      ThemeSnapshot themeSnapshot2 = uiContext.getThemeSnapshot();
      List list = ThemeManager.unmodifiableList();
      int intValue = Math.min(list.size(), Math.max(1, (int)((floatValue3 - 12.0F) / 14.0F)));
      if (intValue != 0) {
         int intValue2 = 0;
         if (list.size() > intValue) {
            int intValue42 = 0;

            for (int intValue4 = 0; intValue4 < list.size(); intValue4++) {
               if (((Theme)list.get(intValue4)).getName().equals(ThemeManager.getString())) {
                  intValue42 = intValue4;
               }
            }

            intValue2 = Math.max(0, Math.min(list.size() - intValue, intValue42 - intValue + 1));
         }

         float floatValue5 = (float)intValue * 14.0F + 12.0F;
         Rect rect = new Rect(floatValue - floatValue5, floatValue2, floatValue5, 22.0F);
         PanelRenderer.updateStateForUiContext5(uiContext, rect, 11.0F, floatValue4);
         String name = null;

         for (int intValue5 = 0; intValue5 < intValue; intValue5++) {
            Theme theme = (Theme)list.get(intValue2 + intValue5);
            float centerX = rect.getX() + 6.0F + 14.0F * (float)intValue5 + 7.0F;
            Rect rect2 = Rect.centered(centerX, rect.centerY(), 14.0F, 22.0F);
            boolean hovered = uiContext.isHovered(rect2, UiLayer.BASE);
            boolean active = theme.getName().equals(ThemeManager.getString());
            float floatValue7 = uiContext.animateHover("strip." + theme.getName(), hovered);
            float floatValue8 = uiContext.animateToggle("strip.on." + theme.getName(), active, 0.05F);
            float radius = 4.0F + floatValue7 * 1.2F;
            if (floatValue8 > 0.01F) {
               uiContext.getUiRenderContext().pushBloom(themeSnapshot2.computeFloat3(0.6F) * floatValue8 * floatValue4);
               uiContext.getUiRenderContext().strokeCircle(centerX, rect.centerY(), radius + 2.4F, 1.2F, UiContext.multiplyAlpha(ThemeSnapshot.computeColorForColor(theme.getAccent2()), floatValue8 * floatValue4));
               uiContext.getUiRenderContext().popBloom();
            }

            uiContext.getUiRenderContext().fillCircle(centerX, rect.centerY(), radius, UiContext.multiplyAlpha(ThemeSnapshot.computeColorForColor(theme.getAccent2()), floatValue4));
            uiContext.getUiRenderContext().fillCircle(centerX - radius * 0.3F, rect.centerY() - radius * 0.3F, radius * 0.35F, UiContext.multiplyAlpha(Color.WHITE, 0.25F * floatValue4));
            if (hovered) {
               name = theme.getName();
            }

            uiContext.getInputRouter().addClickRegion(rect2, UiLayer.BASE, () -> updateStateForTheme(active, theme));
         }

         float floatValue10 = uiContext.animateToggle("strip.label", name != null, 0.04F);
         String text = name != null ? name : ThemeManager.getString();
         if (floatValue10 > 0.01F) {
            uiContext.drawRightAlignedText(text, rect.getX() - 8.0F + 4.0F * (1.0F - floatValue10), rect.centerY(), TextStyle.SMALL, UiContext.multiplyAlpha(themeSnapshot2.getPrimaryText(), floatValue10 * floatValue4));
         }
      }
   }

   private static void updateStateForTheme(boolean booleanValue, Theme theme) {
      if (!booleanValue) {
         ThemeUiAccess.getThemeSetting().select(theme.getName());
         ClientSounds.updateState3();
      }
   }
}

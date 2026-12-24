package cc.mochi;

public final class TextInputWidget {
   public static void updateStateForUiContext(UiContext uiContext, String string, Rect rect, UiLayer uiLayer, TextInputModel textInputModel, String string2, Icon icon, float floatValue) {
      updateStateForUiContext2(uiContext, string, rect, uiLayer, textInputModel, string2, icon, null, floatValue);
   }

   private static void updateStateForTextInputModel(TextInputModel textInputModel, int intValue, double doubleValue, double doubleValue2) {
      if (!textInputModel.getBooleanState2()) {
         ClientSounds.updateState5();
      }

      textInputModel.updateState3(true);
   }

   public static void updateStateForUiContext2(UiContext uiContext, String string, Rect rect, UiLayer uiLayer, TextInputModel textInputModel, String text3, Icon icon, String text, float floatValue) {
      ThemeSnapshot themeSnapshot2 = uiContext.getThemeSnapshot();
      boolean hovered = uiContext.isHovered(rect, uiLayer);
      float floatValue2 = uiContext.animateHover(string + ".h", hovered);
      float progress = uiContext.animateToggle(string + ".f", textInputModel.getBooleanState2(), 0.035F);
      float radius = Math.min(8.0F, rect.getHeight() / 2.0F);
      uiContext.getUiRenderContext().fillRoundedRect(rect.getX(), rect.getY(), rect.getWidth(), rect.getHeight(), radius, UiContext.multiplyAlpha(UiContext.blendColors(themeSnapshot2.getSurfaceSunken(), themeSnapshot2.getSurface2(), 0.4F * floatValue2 + 0.5F * progress), floatValue));
      if (progress > 0.01F) {
         uiContext.getUiRenderContext().drawDefaultShadow(rect.getX(), rect.getY(), rect.getWidth(), rect.getHeight(), radius, UiContext.multiplyAlpha(themeSnapshot2.getAccent2(), 0.22F * progress * floatValue));
      }

      float x = rect.getX() + 8.0F;
      if (icon != null) {
         UiShapeRenderer.updateStateForUiRenderContext3(uiContext.getUiRenderContext(), icon, x + 4.5F, rect.centerY(), 9.0F, UiContext.multiplyAlpha(UiContext.blendColors(themeSnapshot2.getSecondaryText2(), themeSnapshot2.getAccentText2(), progress), floatValue));
         x += 15.0F;
      }

      float floatValue6 = rect.right() - 8.0F;
      if (text != null && !text.isEmpty()) {
         float floatValue7 = uiContext.measureText(text, TextStyle.CAPTION);
         uiContext.drawVerticallyCenteredText(text, floatValue6 - floatValue7, rect.centerY(), TextStyle.CAPTION, UiContext.multiplyAlpha(themeSnapshot2.getDisabledText2(), floatValue));
         floatValue6 -= floatValue7 + 6.0F;
      }

      float maxWidth = Math.max(4.0F, floatValue6 - x);
      uiContext.getUiRenderContext().pushClip(x - 1.0F, rect.getY(), maxWidth + 2.0F, rect.getHeight());
      if (textInputModel.isEmpty()) {
         uiContext.drawVerticallyCenteredText(uiContext.ellipsize(text3, TextStyle.BODY, maxWidth), x, rect.centerY(), TextStyle.BODY, UiContext.multiplyAlpha(themeSnapshot2.getDisabledText2(), floatValue));
         if (textInputModel.checkCondition2(uiContext.getDeltaSeconds())) {
            updateStateForUiContext3(uiContext, x, rect, floatValue);
         }
      } else {
         String text2 = textInputModel.toString();
         float floatValue9 = uiContext.measureText(text2.substring(0, Math.min(text2.length(), textInputModel.getCounter9())), TextStyle.BODY);
         float floatValue10 = Math.max(0.0F, floatValue9 - maxWidth + 3.0F);
         uiContext.drawVerticallyCenteredText(text2, x - floatValue10, rect.centerY(), TextStyle.BODY, UiContext.multiplyAlpha(themeSnapshot2.getPrimaryText(), floatValue));
         if (textInputModel.checkCondition2(uiContext.getDeltaSeconds())) {
            updateStateForUiContext3(uiContext, x - floatValue10 + floatValue9 + 0.5F, rect, floatValue);
         }
      }

      uiContext.getUiRenderContext().popClip();
      uiContext.getInputRouter().addPressRegion(rect, uiLayer, (intValue, doubleValue, doubleValue2) -> updateStateForTextInputModel(textInputModel, intValue, doubleValue, doubleValue2));
   }

   private static void updateStateForUiContext3(UiContext uiContext, float x, Rect rect, float floatValue2) {
      float height = uiContext.measureFontHeight(TextStyle.BODY);
      uiContext.getUiRenderContext().pushBloom(uiContext.getThemeSnapshot().computeFloat3(0.6F) * floatValue2);
      uiContext.getUiRenderContext().fillRect(x, rect.centerY() - height / 2.0F, 1.0F, height, UiContext.multiplyAlpha(uiContext.getThemeSnapshot().getAccent2(), floatValue2));
      uiContext.getUiRenderContext().popBloom();
   }

   private TextInputWidget() {
   }
}

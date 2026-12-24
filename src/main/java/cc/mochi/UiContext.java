package cc.mochi;

import java.awt.Color;
import java.util.ArrayList;
import java.util.List;

public final class UiContext {
   private UiRenderContext uiRenderContext;
   private double mouseY;
   private final UiInputRouter uiInputRouter;
   private ThemeSnapshot themeSnapshot;
   private float deltaSeconds;
   private final UiAnimations uiAnimations = new UiAnimations();
   private double mouseX;

   private float elapsedSeconds;

   public float measureFontHeight(TextStyle textStyle) {
      return getUiRenderContext2(this).measureFontHeight(TextStyleAccess10.getSize(textStyle), textStyle.face);
   }

   public static UiAnimations getUiAnimations(UiContext uiContext) {
      return uiContext.uiAnimations;
   }

   public static float getDeltaSeconds(UiContext uiContext) {
      return uiContext.deltaSeconds;
   }

   public void drawRightAlignedText(String text, float x, float y, TextStyle textStyle, Color color) {
      this.uiRenderContext.drawRightAlignedText(text, x, y, textStyle.size, color, TextStyleAccess10.getFace(textStyle));
   }

   public static float lerp(float start, float end, float progress) {
      return start + (end - start) * progress;
   }

   public static void setDeltaSeconds(UiContext uiContext, float deltaSeconds2) {
      uiContext.deltaSeconds = deltaSeconds2;
   }

   public UiRenderContext getUiRenderContext() {
      return this.uiRenderContext;
   }

   public float getElapsedSeconds() {
      return this.elapsedSeconds;
   }

   public List wrapText(String string, TextStyle textStyle, float maxWidth, int maxLines) {
      ArrayList arrayList = new ArrayList();
      if (string != null && !string.isBlank()) {
         String[] stringArray = string.trim().split("\\s+");
         StringBuilder stringBuilder = new StringBuilder();
         int intValue = 0;

         while (intValue < stringArray.length) {
            String text = stringBuilder.isEmpty() ? stringArray[intValue] : stringBuilder + " " + stringArray[intValue];
            if (!(this.measureText(text, textStyle) <= maxWidth) && !stringBuilder.isEmpty()) {
               if (arrayList.size() == maxLines - 1) {
                  break;
               }

               arrayList.add(stringBuilder.toString());
               stringBuilder.setLength(0);
            } else {
               stringBuilder.setLength(0);
               stringBuilder.append(text);
               intValue++;
            }
         }

         if (!stringBuilder.isEmpty()) {
            String text2 = stringBuilder.toString();
            if (intValue < stringArray.length) {
               text2 = this.ellipsize(text2 + " " + stringArray[intValue], textStyle, maxWidth);
               if (!text2.endsWith("…")) {
                  text2 = this.ellipsize(text2 + "…", textStyle, maxWidth);
               }
            }

            arrayList.add(this.ellipsize(text2, textStyle, maxWidth));
         }

         return arrayList;
      } else {
         return arrayList;
      }
   }

   public double getMouseY() {
      return this.mouseY;
   }

   public String ellipsize(String text, TextStyle textStyle, float maxWidth) {
      return getUiRenderContext2(this).ellipsize(text, textStyle.size, TextStyleAccess10.getFace(textStyle), maxWidth);
   }

   public float animateHover(String string, boolean hovered) {
      return getUiAnimations(this).animateTo(string, hovered ? 1.0F : 0.0F, 0.035F);
   }

   public double getMouseX() {
      return this.mouseX;
   }

   public void drawText(String text, float x, float y, TextStyle textStyle, Color color) {
      getUiRenderContext2(this).drawText(text, x, y, textStyle.size, color, textStyle.face);
   }

   public boolean isReducedMotion() {
      return getUiAnimations(this).isReducedMotion();
   }

   public static float clampUnit(float floatValue) {
      return floatValue < 0.0F ? 0.0F : Math.min(1.0F, floatValue);
   }

   public static UiRenderContext getUiRenderContext2(UiContext uiContext) {
      return uiContext.uiRenderContext;
   }

   public static void setMouseY(UiContext uiContext, double mouseY2) {
      uiContext.mouseY = mouseY2;
   }

   public float measureText(String text, TextStyle textStyle) {
      return this.uiRenderContext.measureText(text, textStyle.size, TextStyleAccess10.getFace(textStyle));
   }

   public float pulse(float frequency) {
      return this.isReducedMotion() ? 0.6F : 0.5F + 0.5F * (float)Math.sin((double)this.elapsedSeconds * Math.PI * 2.0 * (double)frequency);
   }

   public static Color multiplyAlpha(Color color, float floatValue) {
      return UiRenderContext.multiplyAlpha(color, Math.max(0.0F, Math.min(1.0F, floatValue)));
   }

   public void commitFrame() {
      getUiInputRouter(this).commitFrame();
   }

   public float animateToggle(String string, boolean active, float halfLifeSeconds) {
      return getUiAnimations(this).animateTo(string, active ? 1.0F : 0.0F, halfLifeSeconds);
   }

   public static UiInputRouter getUiInputRouter(UiContext uiContext) {
      return uiContext.uiInputRouter;
   }

   public boolean isHovered(Rect rect, UiLayer uiLayer) {
      return this.uiInputRouter.acceptsLayer(uiLayer) && rect.contains(this.mouseX, this.mouseY);
   }

   public float getDeltaSeconds() {
      return this.deltaSeconds;
   }

   public UiContext() {
      this.uiInputRouter = new UiInputRouter();
   }

   public void drawVerticallyCenteredText(String text, float x, float y, TextStyle textStyle, Color color) {
      getUiRenderContext2(this).drawVerticallyCenteredText(text, x, y, TextStyleAccess10.getSize(textStyle), color, TextStyleAccess10.getFace(textStyle));
   }

   public void beginFrame(UiRenderContext uiRenderContext2, ThemeSnapshot themeSnapshot2, double mouseX2, double mouseY2, float deltaSeconds2) {
      setUiRenderContext(this, uiRenderContext2);
      this.themeSnapshot = themeSnapshot2;
      this.mouseX = mouseX2;
      setMouseY(this, mouseY2);
      setDeltaSeconds(this, Math.max(0.0F, Math.min(0.1F, deltaSeconds2)));
      this.elapsedSeconds = this.elapsedSeconds + getDeltaSeconds(this);
      this.uiAnimations.beginFrame(this.deltaSeconds, themeSnapshot2.getMotion() <= 0.0F);
      this.uiInputRouter.beginFrame();
   }

   public static Color blendColors(Color color, Color color2, float progress) {
      return UiRenderContext.blendColors(color, color2, progress);
   }

   public ThemeSnapshot getThemeSnapshot() {
      return getThemeSnapshot(this);
   }

   public static ThemeSnapshot getThemeSnapshot(UiContext uiContext) {
      return uiContext.themeSnapshot;
   }

   public void drawCenteredText(String text, float x, float y, TextStyle textStyle, Color color) {
      getUiRenderContext2(this).drawCenteredText(text, x, y, textStyle.size, color, TextStyleAccess10.getFace(textStyle));
   }

   public UiAnimations getAnimations() {
      return getUiAnimations(this);
   }

   public UiInputRouter getInputRouter() {
      return this.uiInputRouter;
   }

   public static void setUiRenderContext(UiContext uiContext, UiRenderContext uiRenderContext2) {
      uiContext.uiRenderContext = uiRenderContext2;
   }
}

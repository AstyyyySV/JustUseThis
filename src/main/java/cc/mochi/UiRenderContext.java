package cc.mochi;

import cc.mochi.utils.platform.PlatformService;
import java.awt.Color;
import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.item.ItemStack;
import org.joml.Matrix3x2fStack;

public final class UiRenderContext {
   private boolean glassEnabled;
   private UiRenderBackend uiRenderBackend;

   private final Map<String, Float> fontHeightCache;

   private float clipWidth;

   private final Map<String, Float> textWidthCache = new HashMap<>();

   private DrawContext drawContext;

   private float clipHeight;
   private static final Color TRANSPARENT = new Color(0, 0, 0, 0);

   private boolean clipEnabled;
   private final ArrayDeque<float[]> clipStack;

   private float clipY;

   private float clipX;
   private boolean blurAvailable;

   private float scale;

   public static UiRenderBackend getUiRenderBackend(UiRenderContext uiRenderContext) {
      return uiRenderContext.uiRenderBackend;
   }

   public static float getScale(UiRenderContext uiRenderContext) {
      return uiRenderContext.scale;
   }

   public static void setClipEnabled(UiRenderContext uiRenderContext, boolean clipEnabled2) {
      uiRenderContext.clipEnabled = clipEnabled2;
   }

   public void popOpacity() {
      getUiRenderBackend(this).popOpacity();
   }

   public void setDrawContext(DrawContext drawContext2) {
      setDrawContext(this, drawContext2);
   }

   public boolean setBackend(UiRenderBackend uiRenderBackend2) {
      this.uiRenderBackend = uiRenderBackend2;
      this.textWidthCache.clear();
      this.fontHeightCache.clear();
      this.blurAvailable = supportsEffects(uiRenderBackend2) && KawaseBlurRenderer.isNotBooleanState2();
      return true;
   }

   public void setClip(float x, float y, float width, float height) {
      getUiRenderBackend(this).setClip(x * getScale(this), y * getScale(this), width * getScale(this), height * getScale(this));
      this.clipX = x * this.scale;
      setClipY(this, y * this.scale);
      this.clipWidth = width * getScale(this);
      this.clipHeight = height * this.scale;
      setClipEnabled(this, true);
   }

   public void drawGlassCard(float x, float y, float width, float height, float radius, ThemeSnapshot themeSnapshot, Color color2, float floatValue6, float floatValue7, float floatValue8) {
      this.drawGlassCard(x, y, width, height, radius, themeSnapshot, color2, floatValue6, floatValue7, floatValue8, true);
   }

   public boolean isGlassAvailable() {
      return this.glassEnabled && GlassPanelRenderer.checkCondition2();
   }

   private static boolean supportsEffects(UiRenderBackend uiRenderBackend2) {
      return !uiRenderBackend2.isFallback() && !PlatformService.isMobile();
   }

   public void popTransform() {
      getUiRenderBackend(this).popTransform();
   }

   public void drawCard(float x, float y, float width, float height, float radius, ThemeSnapshot themeSnapshot, float floatValue6, float floatValue7, float floatValue8) {
      float factor = Math.max(0.0F, Math.min(1.0F, floatValue6));
      if (!(factor <= 0.001F) && !(width <= 0.0F) && !(height <= 0.0F)) {
         if (floatValue7 > 0.0F) {
            Color shadow2 = themeSnapshot.getTheme().getShadow2();
            this.drawGlowOutline(x, y, width, height, radius, 26.0F + 10.0F * floatValue7, 10.0F * floatValue7, withAlpha(shadow2, 81.6F * floatValue7 * factor));
            this.drawGlowOutline(x, y, width, height, radius, 6.0F, 2.0F, withAlpha(shadow2, 56.1F * floatValue7 * factor));
         }

         Color color2 = themeSnapshot.getLight4() ? themeSnapshot.getTheme().getCardGlass() : blendColors(themeSnapshot.getTheme().getCardGlass(), themeSnapshot.getTheme().getShellGlass22(), 0.25F);
         this.fillRoundedRect(x, y, width, height, radius, withAlpha(color2, 255.0F * factor));
         this.fillVerticalGradient(x, y, width, Math.min(height, 34.0F), radius, withAlpha(ElevationStyleAccess.getWHITE(), 255.0F * (themeSnapshot.getLight4() ? 0.2F : 0.06F) * factor), TRANSPARENT);
         Color color3 = blendColors(themeSnapshot.getHairline2(), themeSnapshot.getAccent2(), 0.25F * floatValue8);
         this.strokeRoundedRect(x, y, width, height, radius, 1.0F, multiplyAlpha(color3, factor));
      }
   }

   public void drawElevationShadow(float x, float y, float width, float height, float radius, ElevationStyle elevationStyle, ThemeSnapshot themeSnapshot, float floatValue6) {
      if (elevationStyle != ElevationStyle.FLAT) {
         this.drawGlowOutline(x, y, width, height, radius, ElevationStyleAccess.getBlur(elevationStyle), ElevationStyleAccess.getOffsetY(elevationStyle), withAlpha(themeSnapshot.getTheme().getShadow2(), 255.0F * ElevationStyleAccess.getOpacity(elevationStyle) * floatValue6));
      }
   }

   public void drawCamouflage(float x, float y, float width, float height, float radius) {
      getUiRenderBackend(this).drawCamouflage(x * getScale(this), y * getScale(this), width * this.scale, height * getScale(this), radius * this.scale);
   }

   public static void setGlassEnabled(UiRenderContext uiRenderContext, boolean glassEnabled2) {
      uiRenderContext.glassEnabled = glassEnabled2;
   }

   public void popBloom() {
      this.uiRenderBackend.popBloom();
   }

   public void popClip() {
      getUiRenderBackend(this).popClip();
      float[] floatArray = getClipStack(this).poll();
      if (floatArray == null) {
         this.clipEnabled = false;
      } else {
         setClipEnabled(this, floatArray[0] > 0.0F);
         setClipX(this, floatArray[1]);
         setClipY(this, floatArray[2]);
         setClipWidth(this, floatArray[3]);
         setClipHeight(this, floatArray[4]);
      }
   }

   public void drawCenteredText(String text, float x, float y, float size, Color color2, FontFace font) {
      this.drawText(text, x - this.measureText(text, size, font) / 2.0F, y - this.measureFontHeight(size, font) / 2.0F, size, color2, font);
   }

   public void drawLineSegment(float floatValue, float floatValue2, float floatValue3, float floatValue4, float floatValue5, Color color2) {
      if (isVisibleColor(color2)) {
         this.uiRenderBackend.drawLineSegment(floatValue * getScale(this), floatValue2 * getScale(this), floatValue3 * getScale(this), floatValue4 * getScale(this), Math.max(0.75F, floatValue5 * getScale(this)), color2);
      }
   }

   public static boolean getClipEnabled(UiRenderContext uiRenderContext) {
      return uiRenderContext.clipEnabled;
   }

   public static void setClipX(UiRenderContext uiRenderContext, float clipX2) {
      uiRenderContext.clipX = clipX2;
   }

   private Float measureTextUncached(String text, float size, FontFace font, String string2) {
      return this.uiRenderBackend.measureText(text, size * this.scale, font) / this.scale;
   }

   public void drawAuroraBackdrop(ThemeSnapshot themeSnapshot, float width, float height, float floatValue3, float floatValue4) {
      int[] intArray = new int[]{packArgbWithOpacity(themeSnapshot.getGradientStart(), 0.9F), packArgbWithOpacity(themeSnapshot.getGradientMid(), 0.75F), packArgbWithOpacity(themeSnapshot.getGradientEnd2(), 0.7F), packArgbWithOpacity(themeSnapshot.getAccent2(), 0.55F)};
      Color backdropDim = themeSnapshot.getTheme().getBackdropDim();
      int intValue = packArgbWithOpacity(backdropDim, Math.max(0.0F, Math.min(1.0F, floatValue3)));
      float floatValue5 = themeSnapshot.getLight4() ? 0.45F : 0.62F;
      if (!this.supportsEffects() || !this.uiRenderBackend.drawAurora(intArray, intValue, floatValue5 * Math.max(0.2F, floatValue4), 0.018F, 0.55F)) {
         Color topColor = blendColors(withAlpha(backdropDim, 255.0F * floatValue3), withAlpha(themeSnapshot.getGradientStart(), 255.0F * floatValue3), 0.18F);
         Color bottomColor = blendColors(withAlpha(backdropDim, 255.0F * floatValue3), withAlpha(themeSnapshot.getGradientMid(), 255.0F * floatValue3), 0.12F);
         this.fillVerticalGradient(0.0F, 0.0F, width, height, 0.0F, topColor, bottomColor);
      }
   }

   public float measureText(String text, float size, FontFace font) {
      if (text != null && !text.isEmpty()) {
         String string2 = text + "\u0000" + (int)(size * 4.0F) + "\u0000" + font;
         return this.textWidthCache.computeIfAbsent(string2, string3 -> this.measureTextUncached(text, size, font, string3));
      } else {
         return 0.0F;
      }
   }

   public void updateState(double doubleValue, double doubleValue2) {
      if (this.glassEnabled) {
         GlassPanelRenderer.updateState7((float)doubleValue * getScale(this), (float)doubleValue2 * getScale(this));
      }
   }

   public static ArrayDeque<float[]> getClipStack(UiRenderContext uiRenderContext) {
      return uiRenderContext.clipStack;
   }

   public void drawRoundedTexture(String string, float x, float y, float width, float height, float radius, Color color2) {
      getUiRenderBackend(this).drawRoundedTexture(string, x * getScale(this), y * getScale(this), width * getScale(this), height * this.scale, radius * getScale(this), color2);
   }

   public void drawShadow(float x, float y, float width, float height, float radius, float blur, float offset, Color color2) {
      if (color2 != null && color2.getAlpha() > 0) {
         getUiRenderBackend(this)
            .drawShadow(x * getScale(this), y * this.scale, width * this.scale, height * getScale(this), radius * getScale(this), Math.max(0.5F, blur * getScale(this)), offset * getScale(this), color2);
      }
   }

   public void fillHorizontalGradient(float x, float y, float width, float height, float radius, Color leftColor, Color rightColor) {
      if (isVisibleColor(leftColor) || isVisibleColor(rightColor)) {
         this.uiRenderBackend.fillHorizontalGradient(x * getScale(this), y * this.scale, width * this.scale, height * getScale(this), radius * getScale(this), leftColor, rightColor);
      }
   }

   public static Color blendColors(Color color2, Color color3, float progress) {
      progress = Math.max(0.0F, Math.min(1.0F, progress));
      return new Color(
         Math.round((float)color2.getRed() + (float)(color3.getRed() - color2.getRed()) * progress),
         Math.round((float)color2.getGreen() + (float)(color3.getGreen() - color2.getGreen()) * progress),
         Math.round((float)color2.getBlue() + (float)(color3.getBlue() - color2.getBlue()) * progress),
         Math.round((float)color2.getAlpha() + (float)(color3.getAlpha() - color2.getAlpha()) * progress)
      );
   }

   public void updateState2() {
      if (getGlassEnabled(this)) {
         GlassPanelRenderer.checkCondition3();
      }
   }

   public void strokeCircle(float centerX, float centerY, float radius, float thickness, Color color2) {
      if (isVisibleColor(color2)) {
         this.uiRenderBackend.strokeCircle(centerX * this.scale, centerY * this.scale, radius * getScale(this), Math.max(0.75F, thickness * getScale(this)), color2);
      }
   }

   public void pushOpacity(float opacity) {
      this.uiRenderBackend.pushOpacity(opacity);
   }

   public static Color getTransparentColor() {
      return TRANSPARENT;
   }

   public static void setUiRenderBackend(UiRenderContext uiRenderContext, UiRenderBackend uiRenderBackend2) {
      uiRenderContext.uiRenderBackend = uiRenderBackend2;
   }

   public void pushTransform() {
      this.uiRenderBackend.pushTransform();
   }

   public void drawVerticallyCenteredText(String text, float x, float y, float size, Color color2, FontFace font) {
      this.drawText(text, x, y - this.measureFontHeight(size, font) / 2.0F, size, color2, font);
   }

   public boolean getBlurAvailable() {
      return this.blurAvailable;
   }

   public static void setClipY(UiRenderContext uiRenderContext, float clipY2) {
      uiRenderContext.clipY = clipY2;
   }

   public float getScale() {
      return this.scale;
   }

   public void clearClip() {
      getUiRenderBackend(this).applyClip();
      this.clipEnabled = false;
   }

   public void drawGlassCard(float x, float y, float width, float height, float radius, ThemeSnapshot themeSnapshot, Color color2, float floatValue6, float floatValue7, float floatValue8, boolean booleanValue) {
      float factor = Math.max(0.0F, Math.min(1.0F, floatValue6));
      if (!(factor <= 0.001F) && !(width <= 0.0F) && !(height <= 0.0F)) {
         if (floatValue7 > 0.0F) {
            Color color3 = withAlpha(themeSnapshot.getShadow(), (float)themeSnapshot.getShadow().getAlpha() * 0.6F * floatValue7 * factor);
            Color color4 = withAlpha(themeSnapshot.getShadow(), (float)themeSnapshot.getShadow().getAlpha() * 0.45F * floatValue7 * factor);
            this.drawGlowOutline(x, y, width, height, radius, 26.0F + 10.0F * floatValue7, 10.0F * floatValue7, color3);
            this.drawGlowOutline(x, y, width, height, radius, 6.0F, 2.0F, color4);
         }

         boolean booleanValue2 = false;
         if (this.isGlassAvailable()) {
            Color color5 = blendColors(Color.WHITE, ThemeSnapshot.computeColorForColor(themeSnapshot.getAccent2()), themeSnapshot.getLight4() ? 0.55F : 0.35F);
            float floatValue10 = (color2 == null ? 0.0F : (float)color2.getAlpha() / 255.0F) * (themeSnapshot.getLight4() ? 0.8F : 0.86F);
            booleanValue2 = this.uiRenderBackend
               .drawGlassPanel(
                  new GlassPanelStyle(
                     x * this.scale,
                     y * this.scale,
                     width * getScale(this),
                     height * this.scale,
                     radius * getScale(this),
                     getScale(this),
                     factor,
                     ThemeSnapshot.computeColorForColor(color2),
                     floatValue10,
                     color5,
                     floatValue8 * 1.4F,
                     themeSnapshot.getLight4() ? 1.0F : 0.78F
                  )
               );
         }

         if (!booleanValue2) {
            this.fillRoundedRect(x, y, width, height, radius, multiplyAlpha(color2, factor));
         }

         if (booleanValue) {
            float floatValue11 = themeSnapshot.getLight4() ? 0.22F : 0.07F;
            this.fillVerticalGradient(x, y, width, Math.min(height, 34.0F), radius, withAlpha(ElevationStyleAccess.getWHITE(), 255.0F * floatValue11 * factor), TRANSPARENT);
         }

         Color color6 = blendColors(themeSnapshot.getHairline2(), themeSnapshot.getAccent2(), 0.25F * floatValue8);
         this.strokeRoundedRect(x, y, width, height, radius, 1.0F, multiplyAlpha(color6, factor));
      }
   }

   public static void setClipHeight(UiRenderContext uiRenderContext, float clipHeight2) {
      uiRenderContext.clipHeight = clipHeight2;
   }

   public static float getClipX(UiRenderContext uiRenderContext) {
      return uiRenderContext.clipX;
   }

   public void pushClip(float x, float y, float width, float height) {
      this.uiRenderBackend.pushClip(x * getScale(this), y * this.scale, width * getScale(this), height * this.scale);
      this.clipStack.push(new float[]{getClipEnabled(this) ? 1.0F : 0.0F, getClipX(this), this.clipY, this.clipWidth, this.clipHeight});
      float clipX2 = x * getScale(this);
      float clipY2 = y * this.scale;
      float floatValue3 = clipX2 + width * this.scale;
      float floatValue4 = clipY2 + height * this.scale;
      if (getClipEnabled(this)) {
         clipX2 = Math.max(clipX2, getClipX(this));
         clipY2 = Math.max(clipY2, getClipY(this));
         floatValue3 = Math.min(floatValue3, this.clipX + this.clipWidth);
         floatValue4 = Math.min(floatValue4, this.clipY + getClipHeight(this));
      }

      setClipX(this, clipX2);
      setClipY(this, clipY2);
      this.clipWidth = Math.max(0.0F, floatValue3 - clipX2);
      this.clipHeight = Math.max(0.0F, floatValue4 - clipY2);
      this.clipEnabled = true;
   }

   public void fillRoundedRect(float x, float y, float width, float height, float radius, Color color2) {
      if (isVisibleColor(color2)) {
         getUiRenderBackend(this).fillRoundedRect(x * this.scale, y * getScale(this), width * this.scale, height * getScale(this), radius * getScale(this), color2);
      }
   }

   public void pushBloom(float floatValue) {
      this.uiRenderBackend.pushBloom(Math.max(0.0F, floatValue));
   }

   public static DrawContext getDrawContext(UiRenderContext uiRenderContext) {
      return uiRenderContext.drawContext;
   }

   public void fillVerticalGradient(float x, float y, float width, float height, float radius, Color topColor, Color bottomColor) {
      if (isVisibleColor(topColor) || isVisibleColor(bottomColor)) {
         getUiRenderBackend(this).fillVerticalGradient(x * getScale(this), y * getScale(this), width * this.scale, height * this.scale, radius * this.scale, topColor, bottomColor);
      }
   }

   public void fillCircle(float centerX, float centerY, float radius, Color color2) {
      if (isVisibleColor(color2)) {
         getUiRenderBackend(this).fillCircle(centerX * getScale(this), centerY * getScale(this), radius * this.scale, color2);
      }
   }

   public static float getClipHeight(UiRenderContext uiRenderContext) {
      return uiRenderContext.clipHeight;
   }

   public void translate(float floatValue, float floatValue2) {
      this.uiRenderBackend.translate(floatValue * this.scale, floatValue2 * this.scale);
   }

   public void scaleAroundPoint(float scale2, float centerX, float centerY) {
      this.uiRenderBackend.translate(centerX * getScale(this), centerY * getScale(this));
      this.uiRenderBackend.scale(scale2, scale2);
      getUiRenderBackend(this).translate(-centerX * getScale(this), -centerY * getScale(this));
   }

   public void drawLine(float floatValue, float floatValue2, float floatValue3, float floatValue4, float floatValue5, Color color2) {
      if (isVisibleColor(color2)) {
         this.uiRenderBackend.drawLine(floatValue * this.scale, floatValue2 * this.scale, floatValue3 * getScale(this), floatValue4 * getScale(this), Math.max(0.75F, floatValue5 * this.scale), color2);
      }
   }

   public void strokeArc(float floatValue, float floatValue2, float floatValue3, float floatValue4, float startAngle, float sweepAngle, Color color2) {
      if (isVisibleColor(color2)) {
         getUiRenderBackend(this).strokeArc(floatValue * getScale(this), floatValue2 * getScale(this), floatValue3 * this.scale, floatValue4 * this.scale, startAngle, sweepAngle, color2);
      }
   }

   public static Color withAlpha(Color color2, float alpha) {
      if (color2 == null) {
         return new Color(0, 0, 0, 0);
      } else {
         int intValue = Math.max(0, Math.min(255, Math.round(alpha)));
         return new Color(color2.getRed(), color2.getGreen(), color2.getBlue(), intValue);
      }
   }

   public void drawHorizontallyCenteredText(String text, float x, float y, float size, Color color2, FontFace font) {
      this.drawText(text, x - this.measureText(text, size, font) / 2.0F, y, size, color2, font);
   }

   public static Color multiplyAlpha(Color color2, float factor) {
      return withAlpha(color2, color2 == null ? 0.0F : (float)color2.getAlpha() * factor);
   }

   public UiRenderContext() {
      this.fontHeightCache = new HashMap<>();
      this.scale = 1.0F;
      this.clipStack = new ArrayDeque<>();
   }

   public void close() {
      if (getGlassEnabled(this)) {
         this.glassEnabled = false;

         try {
            GlassPanelRenderer.updateState5();
         } catch (RuntimeException failure) {
         }
      }

      if (getUiRenderBackend(this) != null) {
         getUiRenderBackend(this).close();
      }

      setUiRenderBackend(this, null);
      this.drawContext = null;
      setClipEnabled(this, false);
      getClipStack(this).clear();
   }

   public static void setDrawContext(UiRenderContext uiRenderContext, DrawContext drawContext2) {
      uiRenderContext.drawContext = drawContext2;
   }

   public static float getClipY(UiRenderContext uiRenderContext) {
      return uiRenderContext.clipY;
   }

   public float measureFontHeight(float size, FontFace font) {
      String string = "" + (int)(size * 4.0F) + font;
      return getFontHeightCache(this).computeIfAbsent(string, string2 -> this.measureFontHeightUncached(size, font, string2));
   }

   public void updateState7(float floatState, float floatState2, boolean booleanState3) {
      setGlassEnabled(this, this.uiRenderBackend != null && supportsEffects(this.uiRenderBackend) && GlassPanelRenderer.checkCondition2());
      if (this.glassEnabled) {
         GlassPanelRenderer.updateState3(floatState, floatState2, booleanState3);
      }
   }

   public boolean supportsEffects() {
      return getUiRenderBackend(this) != null && supportsEffects(getUiRenderBackend(this));
   }

   public void drawTextureFromResource(String string, float x, float y, float width, float height, Color color2) {
      this.uiRenderBackend.drawTextureFromResource(string, x * this.scale, y * this.scale, width * this.scale, height * this.scale, color2);
   }

   public void updateScale(float floatValue) {
      this.scale = floatValue <= 0.0F ? 1.0F : floatValue;
   }

   public boolean testBlurQuality(float floatValue, float floatValue2, float floatValue3, float floatValue4, float floatValue5, float floatValue6, BlurQuality blurQuality) {
      return HudBlurRenderer.testBlurQuality3(floatValue, floatValue2, floatValue3, floatValue4, floatValue5, floatValue6, blurQuality);
   }

   private static boolean isVisibleColor(Color color2) {
      return color2 != null && color2.getAlpha() > 0;
   }

   public void fillGlowingRoundedRect(float x, float y, float width, float height, float radius, Color color2, Color color3, float blur, float spread) {
      if (isVisibleColor(color2) || isVisibleColor(color3)) {
         getUiRenderBackend(this).fillGlowingRoundedRect(x * getScale(this), y * this.scale, width * this.scale, height * this.scale, radius * this.scale, color2, color3, blur * this.scale, spread * this.scale);
      }
   }

   public static boolean getGlassEnabled(UiRenderContext uiRenderContext) {
      return uiRenderContext.glassEnabled;
   }

   public static void setClipWidth(UiRenderContext uiRenderContext, float clipWidth2) {
      uiRenderContext.clipWidth = clipWidth2;
   }

   public void drawItemStack(ItemStack itemStack, float x, float y, float size) {
      DrawContext drawContext2 = getDrawContext(this);
      if (drawContext2 != null && itemStack != null && !itemStack.isEmpty() && !(size <= 0.0F)) {
         float floatValue = x * this.scale;
         float floatValue2 = y * this.scale;
         float floatValue3 = size * getScale(this);
         if (!getClipEnabled(this) || !(floatValue + floatValue3 <= this.clipX) && !(floatValue2 + floatValue3 <= this.clipY) && !(floatValue >= getClipX(this) + getClipWidth(this)) && !(floatValue2 >= getClipY(this) + this.clipHeight)) {
            if (getClipEnabled(this)) {
               drawContext2.enableScissor(
                  (int)Math.floor((double)this.clipX),
                  (int)Math.floor((double)this.clipY),
                  (int)Math.ceil((double)(getClipX(this) + this.clipWidth)),
                  (int)Math.ceil((double)(getClipY(this) + this.clipHeight))
               );
            }

            Matrix3x2fStack matrices = drawContext2.getMatrices();
            matrices.pushMatrix();
            matrices.translate(floatValue, floatValue2);
            matrices.scale(floatValue3 / 16.0F, floatValue3 / 16.0F);
            drawContext2.drawItem(itemStack, 0, 0);
            if (itemStack.getCount() > 1) {
               drawContext2.drawStackOverlay(MinecraftClient.getInstance().textRenderer, itemStack, 0, 0);
            }

            matrices.popMatrix();
            if (this.clipEnabled) {
               drawContext2.disableScissor();
            }
         }
      }
   }

   private static int packArgbWithOpacity(Color color2, float opacity) {
      int intValue = Math.max(0, Math.min(255, Math.round(opacity * 255.0F)));
      return intValue << 24 | color2.getRGB() & 16777215;
   }

   public String ellipsize(String text, float size, FontFace font, float maxWidth) {
      if (text == null) {
         return "";
      } else if (this.measureText(text, size, font) <= maxWidth) {
         return text;
      } else {
         String string2 = "…";
         String string = text;

         while (string.length() > 1 && this.measureText(string + string2, size, font) > maxWidth) {
            string = string.substring(0, string.length() - 1);
         }

         return string + string2;
      }
   }

   public void drawText(String text, float x, float y, float size, Color color2, FontFace font) {
      if (text != null && !text.isEmpty() && isVisibleColor(color2)) {
         this.uiRenderBackend.drawText(text, x * getScale(this), y * getScale(this), size * this.scale, color2, font);
      }
   }

   public void fillRoundedCorners(float x, float y, float width, float height, float topLeftRadius, float topRightRadius, float bottomRightRadius, float bottomLeftRadius, Color color2) {
      if (isVisibleColor(color2)) {
         this.uiRenderBackend.fillRoundedCorners(x * getScale(this), y * getScale(this), width * this.scale, height * this.scale, topLeftRadius * this.scale, topRightRadius * getScale(this), bottomRightRadius * this.scale, bottomLeftRadius * this.scale, color2);
      }
   }

   public void flushBloom() {
      getUiRenderBackend(this).flushBloom();
   }

   public void drawRightAlignedText(String text, float x, float y, float size, Color color2, FontFace font) {
      this.drawText(text, x - this.measureText(text, size, font), y - this.measureFontHeight(size, font) / 2.0F, size, color2, font);
   }

   public void strokeRoundedRect(float x, float y, float width, float height, float radius, float thickness, Color color2) {
      if (isVisibleColor(color2)) {
         this.uiRenderBackend.strokeRoundedRect(x * getScale(this), y * getScale(this), width * getScale(this), height * getScale(this), radius * this.scale, Math.max(0.75F, thickness * this.scale), color2);
      }
   }

   public static Map<String, Float> getFontHeightCache(UiRenderContext uiRenderContext) {
      return uiRenderContext.fontHeightCache;
   }

   private Float measureFontHeightUncached(float size, FontFace font, String string) {
      return getUiRenderBackend(this).measureFontHeight(size * getScale(this), font) / this.scale;
   }

   public static float getClipWidth(UiRenderContext uiRenderContext) {
      return uiRenderContext.clipWidth;
   }

   public void drawGlowOutline(float x, float y, float width, float height, float radius, float blur, float spread, Color color2) {
      if (isVisibleColor(color2)) {
         getUiRenderBackend(this)
            .drawGlowOutline(x * this.scale, y * getScale(this), width * this.scale, height * getScale(this), radius * getScale(this), Math.max(0.5F, blur * this.scale), spread * this.scale, color2);
      }
   }

   public void fillAngledGradient(float x, float y, float width, float height, float radius, Color color2, Color color3, float angle) {
      if (isVisibleColor(color2) || isVisibleColor(color3)) {
         getUiRenderBackend(this)
            .fillAngledGradient(x * getScale(this), y * this.scale, width * getScale(this), height * getScale(this), radius * this.scale, color2 == null ? getTransparentColor() : color2, color3 == null ? TRANSPARENT : color3, angle);
      }
   }

   public void fillRect(float x, float y, float width, float height, Color color2) {
      if (isVisibleColor(color2)) {
         getUiRenderBackend(this).fillRect(x * this.scale, y * this.scale, width * getScale(this), height * getScale(this), color2);
      }
   }

   public void drawDefaultShadow(float x, float y, float width, float height, float radius, Color color2) {
      if (color2 != null && color2.getAlpha() > 0) {
         this.uiRenderBackend.drawShadow(x * getScale(this), y * getScale(this), width * this.scale, height * this.scale, radius * getScale(this), 10.0F * this.scale, 2.0F * this.scale, color2);
      }
   }

   public boolean testBlurQuality2(float floatValue, BlurQuality blurQuality) {
      return HudBlurRenderer.testBlurQuality2(floatValue, blurQuality);
   }
}

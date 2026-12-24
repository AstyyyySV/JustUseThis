package cc.mochi;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.Identifier;

public interface RenderBackendProvider {
   void resetResources();

   boolean isFallback();

   void drawTexture(
      DrawContext drawContext,
      int intValue,
      int intValue2,
      Identifier identifier,
      float floatValue,
      float floatValue2,
      float floatValue3,
      float floatValue4,
      float floatValue5,
      float floatValue6,
      int intValue3,
      int intValue4,
      int intValue5,
      int intValue6
   );

   default void reloadResources() {
   }

   void initialize();

   UiRenderBackend openUnscaled(DrawContext drawContext, int intValue, int intValue2);

   UiRenderBackend openScaled(DrawContext drawContext, int intValue, int intValue2);
}

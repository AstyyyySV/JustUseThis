package cc.mochi;

import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.EntityRenderManager;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;

public final class ScreenRenderCompatibility {
   private ScreenRenderCompatibility() {
   }

   public static void updateStateForEntityRenderManager(
      EntityRenderManager entityRenderManager,
      Entity entity,
      double doubleValue,
      double doubleValue2,
      double doubleValue3,
      float floatValue,
      float floatValue2,
      MatrixStack matrixStack,
      VertexConsumerProvider vertexConsumerProvider,
      int intValue
   ) {
      try {
         entityRenderManager.getClass()
            .getMethod(
               "render", Entity.class, double.class, double.class, double.class, float.class, MatrixStack.class, VertexConsumerProvider.class, int.class
            )
            .invoke(entityRenderManager, entity, doubleValue, doubleValue2, doubleValue3, floatValue, matrixStack, vertexConsumerProvider, intValue);
         return;
      } catch (NoSuchMethodException failure) {
      } catch (Throwable failure2) {
      }

      try {
         entityRenderManager.getClass()
            .getMethod(
               "render",
               Entity.class,
               double.class,
               double.class,
               double.class,
               float.class,
               float.class,
               MatrixStack.class,
               VertexConsumerProvider.class,
               int.class
            )
            .invoke(entityRenderManager, entity, doubleValue, doubleValue2, doubleValue3, floatValue, floatValue2, matrixStack, vertexConsumerProvider, intValue);
      } catch (Throwable failure3) {
      }
   }
}

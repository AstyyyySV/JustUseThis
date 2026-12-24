package cc.mochi;

import com.mojang.blaze3d.opengl.GlStateManager;
import com.mojang.blaze3d.vertex.VertexFormat.DrawMode;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.BuiltBuffer;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.RotationAxis;
import org.joml.Matrix4f;

public final class TextureDrawing {
   public static void updateStateForDrawContext(DrawContext drawContext, Identifier identifier, float floatValue, float floatValue2, float floatValue3, float floatValue4, float floatValue5, int intValue, boolean booleanValue) {
      drawContext.getMatrices();
      MatrixStack matrixStack = new MatrixStack();
      matrixStack.push();
      matrixStack.translate(floatValue, floatValue2, 0.0F);
      if (floatValue5 != 0.0F) {
         matrixStack.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(floatValue5));
      }

      RenderSystemAccess.updateState2();
      if (booleanValue) {
         updateState3();
      }

      Matrix4f positionMatrix = matrixStack.peek().getPositionMatrix();
      float floatValue6 = floatValue3 * 0.5F;
      float floatValue7 = floatValue4 * 0.5F;
      int intValue2 = intValue >> 24 & 0xFF;
      int intValue3 = intValue >> 16 & 0xFF;
      int intValue4 = intValue >> 8 & 0xFF;
      int intValue5 = intValue & 0xFF;
      BufferBuilder bufferBuilder = Tessellator.getInstance().begin(DrawMode.QUADS, VertexFormats.POSITION_TEXTURE_COLOR);
      bufferBuilder.vertex(positionMatrix, -floatValue6, floatValue7, 0.0F).texture(0.0F, 1.0F).color(intValue3, intValue4, intValue5, intValue2);
      bufferBuilder.vertex(positionMatrix, floatValue6, floatValue7, 0.0F).texture(1.0F, 1.0F).color(intValue3, intValue4, intValue5, intValue2);
      bufferBuilder.vertex(positionMatrix, floatValue6, -floatValue7, 0.0F).texture(1.0F, 0.0F).color(intValue3, intValue4, intValue5, intValue2);
      bufferBuilder.vertex(positionMatrix, -floatValue6, -floatValue7, 0.0F).texture(0.0F, 0.0F).color(intValue3, intValue4, intValue5, intValue2);
      BuiltBuffer builtBuffer = bufferBuilder.end();
      if (builtBuffer != null) {
         builtBuffer.close();
      }

      if (booleanValue) {
         updateState4();
      }

      matrixStack.pop();
   }

   public static void updateStateForDrawContext2(DrawContext drawContext, Identifier identifier, float floatValue, float floatValue2, float floatValue3, float floatValue4, float floatValue5, int intValue) {
      updateStateForDrawContext4(drawContext, identifier, floatValue, floatValue2, floatValue3, floatValue4, floatValue5, intValue, false);
   }

   public static void updateState() {
      GlStateManager._depthFunc(514);
      GlStateManager._depthMask(false);
      GlStateManager._colorMask(true, true, true, true);
   }

   private TextureDrawing() {
   }

   public static void updateState2() {
      GlStateManager._enableDepthTest();
      GlStateManager._depthFunc(519);
      GlStateManager._depthMask(false);
      GlStateManager._colorMask(false, false, false, false);
   }

   public static void updateState3() {
   }

   public static void updateStateForMatrixStack(MatrixStack matrixStack, Identifier identifier, float floatValue, float floatValue2, int intValue, boolean booleanValue) {
      RenderSystemAccess.updateState2();
      if (booleanValue) {
         updateState3();
      }

      Matrix4f positionMatrix = matrixStack.peek().getPositionMatrix();
      float floatValue3 = floatValue * 0.5F;
      float floatValue4 = floatValue2 * 0.5F;
      int intValue2 = intValue >> 24 & 0xFF;
      int intValue3 = intValue >> 16 & 0xFF;
      int intValue4 = intValue >> 8 & 0xFF;
      int intValue5 = intValue & 0xFF;
      BufferBuilder bufferBuilder = Tessellator.getInstance().begin(DrawMode.QUADS, VertexFormats.POSITION_TEXTURE_COLOR);
      bufferBuilder.vertex(positionMatrix, -floatValue3, floatValue4, 0.0F).texture(0.0F, 1.0F).color(intValue3, intValue4, intValue5, intValue2);
      bufferBuilder.vertex(positionMatrix, floatValue3, floatValue4, 0.0F).texture(1.0F, 1.0F).color(intValue3, intValue4, intValue5, intValue2);
      bufferBuilder.vertex(positionMatrix, floatValue3, -floatValue4, 0.0F).texture(1.0F, 0.0F).color(intValue3, intValue4, intValue5, intValue2);
      bufferBuilder.vertex(positionMatrix, -floatValue3, -floatValue4, 0.0F).texture(0.0F, 0.0F).color(intValue3, intValue4, intValue5, intValue2);
      BuiltBuffer builtBuffer = bufferBuilder.end();
      if (builtBuffer != null) {
         builtBuffer.close();
      }

      if (booleanValue) {
         updateState4();
      }
   }

   public static void updateState4() {
   }

   public static void updateStateForDrawContext3(DrawContext drawContext, Identifier identifier, float floatValue, float floatValue2, float floatValue3, float floatValue4, int intValue) {
      updateStateForDrawContext(drawContext, identifier, floatValue, floatValue2, floatValue3, floatValue4, 0.0F, intValue, false);
   }

   public static void updateStateForDrawContext4(DrawContext drawContext, Identifier identifier, float floatValue, float floatValue2, float floatValue3, float floatValue4, float floatValue5, int intValue, boolean booleanValue) {
      drawContext.getMatrices();
      MatrixStack matrixStack = new MatrixStack();
      matrixStack.push();
      matrixStack.translate(floatValue, floatValue2, 0.0F);
      if (floatValue5 != 0.0F) {
         matrixStack.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(floatValue5));
      }

      updateStateForMatrixStack(matrixStack, identifier, floatValue3, floatValue4, intValue, booleanValue);
      matrixStack.pop();
   }

   public static void updateStateForMatrixStack2(MatrixStack matrixStack, Identifier identifier, float floatValue, float floatValue2, int intValue) {
      updateStateForMatrixStack(matrixStack, identifier, floatValue, floatValue2, intValue, false);
   }

   public static void updateState5() {
      GlStateManager._depthFunc(515);
      GlStateManager._depthMask(true);
      GlStateManager._colorMask(true, true, true, true);
      GlStateManager._disableDepthTest();
   }
}

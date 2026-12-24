package cc.mochi;

import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.systems.CommandEncoder;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.systems.RenderSystem.ShapeIndexBuffer;
import com.mojang.blaze3d.textures.GpuTextureView;
import com.mojang.blaze3d.vertex.VertexFormat.DrawMode;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.List;
import java.util.OptionalInt;
import org.lwjgl.system.MemoryUtil;

final class UiQuadRenderer {
   private int scissorX;

   private boolean scissorEnabled;

   private TextureHandle currentTexture;
   private final String renderPassLabel;
   static final int VERTEX_SIZE = UiRenderPipelines.UI_VERTEX_FORMAT.getVertexSize();
   private boolean batchHasTexture;

   private final List<QuadBatch> batches;

   private int scissorWidth;
   private int batchStartQuad;

   private final GpuBuffer[] vertexBuffers;

   private int scissorHeight;

   private int scissorY;

   private int bufferIndex;

   private int quadCount;

   private final ByteBuffer vertexData = MemoryUtil.memAlloc(32768 * VERTEX_SIZE);

   UiQuadRenderer(String renderPassLabel2) {
      this.vertexBuffers = new GpuBuffer[3];
      this.batches = new ArrayList<>();
      this.renderPassLabel = renderPassLabel2;
   }

   void finishQuad() {
      this.quadCount++;
   }

   boolean isEmpty() {
      return this.quadCount == 0;
   }

   private String getString() {
      return this.renderPassLabel;
   }

   void flush(RenderPipeline pipeline, GpuTextureView targetView, GpuBuffer uniforms, TextureHandle fallbackTexture, float scale, boolean clearTarget) {
      if (this.quadCount == 0) {
         this.reset();
      } else {
         this.finishBatch();
         this.vertexData.flip();
         int requiredBytes = this.vertexData.remaining();
         CommandEncoder commandEncoder = RenderSystem.getDevice().createCommandEncoder();
         GpuBuffer gpuBuffer = this.acquireVertexBuffer(requiredBytes);
         commandEncoder.writeToBuffer(gpuBuffer.slice(0L, (long)requiredBytes), this.vertexData);
         ShapeIndexBuffer sequentialBuffer = RenderSystem.getSequentialBuffer(DrawMode.QUADS);
         int intValue = 0;

         for (QuadBatch quadBatch : this.batches) {
            intValue = Math.max(intValue, quadBatch.quadCount());
         }

         GpuBuffer indexBuffer = sequentialBuffer.getIndexBuffer(intValue * 6);
         int width = targetView.getWidth(0);
         int height = targetView.getHeight(0);

         try {
            RenderPass renderPass = commandEncoder.createRenderPass(() -> this.getString(), targetView, clearTarget ? OptionalInt.of(0) : OptionalInt.empty());

            try {
               renderPass.setPipeline(pipeline);
               renderPass.setUniform("MochiUi", uniforms);
               renderPass.setVertexBuffer(0, gpuBuffer);
               renderPass.setIndexBuffer(indexBuffer, sequentialBuffer.getIndexType());

               for (QuadBatch quadBatch2 : this.batches) {
                  TextureHandle textureHandle = quadBatch2.texture() != null ? quadBatch2.texture() : fallbackTexture;
                  renderPass.bindTexture("Sampler0", textureHandle.getView(), textureHandle.getSampler());
                  if (quadBatch2.scissor()) {
                     int intValue2 = clampCoordinate((int)Math.floor((double)((float)quadBatch2.x() * scale)), width);
                     int intValue3 = clampCoordinate((int)Math.floor((double)((float)quadBatch2.y() * scale)), height);
                     int intValue4 = clampCoordinate((int)Math.ceil((double)((float)(quadBatch2.x() + quadBatch2.w()) * scale)), width);
                     int intValue5 = clampCoordinate((int)Math.ceil((double)((float)(quadBatch2.y() + quadBatch2.h()) * scale)), height);
                     if (intValue4 <= intValue2 || intValue5 <= intValue3) {
                        continue;
                     }

                     renderPass.enableScissor(intValue2, intValue3, intValue4 - intValue2, intValue5 - intValue3);
                  } else {
                     renderPass.disableScissor();
                  }

                  renderPass.drawIndexed(quadBatch2.firstQuad() * 4, 0, quadBatch2.quadCount() * 6, 1);
               }
            } catch (Throwable failure) {
               if (renderPass != null) {
                  try {
                     renderPass.close();
                  } catch (Throwable failure2) {
                     failure.addSuppressed(failure2);
                  }
               }

               throw failure;
            }

            if (renderPass != null) {
               renderPass.close();
            }
         } finally {
            this.reset();
         }
      }
   }

   private String vertexBufferLabel() {
      return this.renderPassLabel + " vertices";
   }

   void setBatchState(TextureHandle texture, boolean scissorEnabled2, int scissorX2, int scissorY2, int scissorWidth2, int scissorHeight2) {
      boolean booleanValue = scissorEnabled2 == this.scissorEnabled && (!scissorEnabled2 || scissorX2 == this.scissorX && scissorY2 == this.scissorY && scissorWidth2 == this.scissorWidth && scissorHeight2 == this.scissorHeight);
      boolean booleanValue2 = texture == null || texture == this.currentTexture || this.currentTexture != null && texture.getView() == this.currentTexture.getView() && texture.getSampler() == this.currentTexture.getSampler();
      if (booleanValue && booleanValue2) {
         if (texture != null && !this.batchHasTexture) {
            this.batchHasTexture = true;
         }
      } else if (booleanValue && texture != null && !this.batchHasTexture) {
         this.currentTexture = texture;
         this.batchHasTexture = true;
      } else {
         this.finishBatch();
         if (texture != null) {
            this.currentTexture = texture;
            this.batchHasTexture = true;
         } else {
            this.batchHasTexture = false;
         }

         this.scissorEnabled = scissorEnabled2;
         this.scissorX = scissorX2;
         this.scissorY = scissorY2;
         this.scissorWidth = scissorWidth2;
         this.scissorHeight = scissorHeight2;
      }
   }

   private static int clampCoordinate(int coordinate, int extent) {
      return Math.max(0, Math.min(extent, coordinate));
   }

   private GpuBuffer acquireVertexBuffer(int requiredBytes) {
      this.bufferIndex = (this.bufferIndex + 1) % 3;
      GpuBuffer buffer = this.vertexBuffers[this.bufferIndex];
      if (buffer == null || buffer.isClosed() || buffer.size() < (long)requiredBytes) {
         if (buffer != null) {
            buffer.close();
         }

         long longValue = Math.max(65536L, Long.highestOneBit((long)Math.max(1, requiredBytes - 1)) << 1);
         buffer = RenderSystem.getDevice().createBuffer(() -> this.vertexBufferLabel(), 40, longValue);
         this.vertexBuffers[this.bufferIndex] = buffer;
      }

      return buffer;
   }

   private void finishBatch() {
      int intValue = this.quadCount - this.batchStartQuad;
      if (intValue > 0) {
         this.batches.add(new QuadBatch(this.currentTexture, this.scissorEnabled, this.scissorX, this.scissorY, this.scissorWidth, this.scissorHeight, this.batchStartQuad, intValue));
      }

      this.batchStartQuad = this.quadCount;
   }

   void writeVertex(
      float floatValue,
      float floatValue2,
      float floatValue3,
      int intValue,
      float floatValue4,
      float floatValue5,
      float floatValue6,
      float floatValue7,
      float floatValue8,
      float floatValue9,
      float floatValue10,
      float floatValue11,
      float floatValue12,
      float floatValue13,
      float floatValue14,
      float floatValue15,
      float floatValue16,
      float floatValue17,
      float floatValue18,
      float floatValue19
   ) {
      ByteBuffer vertexData2 = this.vertexData;
      vertexData2.putFloat(floatValue)
         .putFloat(floatValue2)
         .putFloat(floatValue3)
         .put((byte)(intValue >> 16))
         .put((byte)(intValue >> 8))
         .put((byte)intValue)
         .put((byte)(intValue >>> 24))
         .putFloat(floatValue4)
         .putFloat(floatValue5)
         .putFloat(floatValue6)
         .putFloat(floatValue7)
         .putFloat(floatValue8)
         .putFloat(floatValue9)
         .putFloat(floatValue10)
         .putFloat(floatValue11)
         .putFloat(floatValue12)
         .putFloat(floatValue13)
         .putFloat(floatValue14)
         .putFloat(floatValue15)
         .putFloat(floatValue16)
         .putFloat(floatValue17)
         .putFloat(floatValue18)
         .putFloat(floatValue19);
   }

   boolean isFull() {
      return this.quadCount >= 8192;
   }

   void reset() {
      this.vertexData.clear();
      this.quadCount = 0;
      this.batches.clear();
      this.batchStartQuad = 0;
      this.currentTexture = null;
      this.batchHasTexture = false;
      this.scissorEnabled = false;
   }

   void closeBuffers() {
      for (int intValue = 0; intValue < 3; intValue++) {
         if (this.vertexBuffers[intValue] != null) {
            this.vertexBuffers[intValue].close();
         }

         this.vertexBuffers[intValue] = null;
      }

      this.reset();
   }
}

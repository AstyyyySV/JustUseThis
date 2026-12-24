package cc.mochi;

import cc.mochi.mixin.FramebufferAccessor;
import cc.mochi.mixin.GameRendererAccessor;
import cc.mochi.utils.platform.OverlayWindowManager;
import com.mojang.blaze3d.systems.CommandEncoder;
import com.mojang.blaze3d.systems.GpuDevice;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.GpuTexture;
import com.mojang.blaze3d.textures.GpuTextureView;
import com.mojang.blaze3d.textures.TextureFormat;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.Framebuffer;
import net.minecraft.client.render.fog.FogRenderer.FogType;
import net.minecraft.client.texture.GlTexture;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;
import org.lwjgl.opengl.GL33;
import org.slf4j.Logger;
import org.slf4j.helpers.NOPLogger;

public final class StreamRenderLayers {
   private static StreamFrameShader streamFrameShader;

   private static GpuTexture gpuTexture;

   private static int height2;

   private static int counter;

   private static GpuTexture gpuTexture2;

   private static boolean booleanState;

   private static boolean booleanState2;

   private static final Logger logger = NOPLogger.NOP_LOGGER;
   private static int intState;

   private static boolean booleanState3;

   private static int intState2 = 0;

   private static int width2;

   private static GpuTextureView gpuTextureView;
   private static int intState3;
   private static StreamFrameShader streamFrameShader2;

   private static GpuTextureView gpuTextureView2;

   private static GpuTextureView gpuTextureView3;

   private static boolean booleanState4;

   private static final GpuTexture[] gpuTextureArray = new GpuTexture[4];

   private static GpuTexture gpuTexture3;

   private static final GpuTextureView[] gpuTextureViewArray = new GpuTextureView[4];

   private static int counter2;
   private static boolean booleanState5;
   private static StreamFrameShader streamFrameShader3;
   private static boolean booleanState6;

   public static void updateState() {
      while (counter > 0) {
         updateState10();
      }

      updateState15();
      if (booleanState5) {
         if (intState != 0) {
            GL30.glDeleteFramebuffers(intState);
         }

         if (intState3 != 0) {
            GL30.glDeleteVertexArrays(intState3);
         }

         for (StreamFrameShader streamFrameShader4 : new StreamFrameShader[]{streamFrameShader, streamFrameShader3, streamFrameShader2}) {
            if (streamFrameShader4 != null) {
               GL20.glDeleteProgram(streamFrameShader4.intState);
            }
         }
      }

      intState = 0;
      intState3 = 0;
      streamFrameShader = null;
      streamFrameShader3 = null;
      streamFrameShader2 = null;
      booleanState5 = false;
      booleanState6 = false;
      booleanState2 = false;
      booleanState = false;
      booleanState4 = false;
      booleanState3 = false;
      intState2 = 0;
      counter2 = 0;
   }

   public static void updateStateForRunnable(Runnable runnable, Runnable runnable2) {
      createCommandEncoder().copyTextureToTexture(computeGpuTexture(), gpuTexture, 0, 0, 0, 0, 0, width2, height2);
      runnable.run();
      updateState8();
      runnable2.run();
   }

   public static void updateState2() {
      if (booleanState4 && counter <= 0 && checkCondition4()) {
         MinecraftClient minecraftClient = MinecraftClient.getInstance();
         Framebuffer framebuffer = minecraftClient.getFramebuffer();
         if (framebuffer != null && framebuffer.getDepthAttachment() instanceof GlTexture var2 && gpuTexture3 instanceof GlTexture var3) {
            OpenGlStateSnapshot openGlStateSnapshot = OpenGlStateSnapshot.capture();
            int intValue = GL11.glGetInteger(GL11.GL_DEPTH_FUNC);

            try {
               updateState16(var3.getGlId(), var2.getGlId());
               if (GL30.glCheckFramebufferStatus(GL30.GL_FRAMEBUFFER) == 36053) {
                  updateState14(false);
                  GL11.glEnable(GL11.GL_DEPTH_TEST);
                  GL11.glDepthMask(false);
                  GL11.glDepthFunc(GL11.GL_GREATER);
                  streamFrameShader3.updateState(1.0F);
                  GL11.glDrawArrays(GL11.GL_TRIANGLES, 0, 3);
                  return;
               }
            } catch (RuntimeException failure) {
               updateStateForThrowable("hand cut-out", failure);
               return;
            } finally {
               GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, intState);
               GL30.glFramebufferTexture2D(GL30.GL_FRAMEBUFFER, GL30.GL_DEPTH_ATTACHMENT, GL11.GL_TEXTURE_2D, 0, 0);
               GL11.glDepthFunc(intValue);
               openGlStateSnapshot.restore();
            }
         }
      }
   }

   private static boolean checkCondition() {
      Framebuffer framebuffer = MinecraftClient.getInstance().getFramebuffer();
      GpuTexture gpuTexture4 = computeGpuTexture();
      if (framebuffer != null && gpuTexture4 != null) {
         int width = gpuTexture4.getWidth(0);
         int height = gpuTexture4.getHeight(0);
         if (width <= 0 || height <= 0) {
            return false;
         } else if (gpuTexture2 != null && !gpuTexture2.isClosed() && width == width2 && height == height2) {
            return true;
         } else {
            updateState15();
            GpuDevice device = RenderSystem.getDevice();
            gpuTexture2 = device.createTexture("Mochi stream frame", 15, TextureFormat.RGBA8, width, height, 1, 1);
            gpuTextureView = device.createTextureView(gpuTexture2);
            gpuTexture3 = device.createTexture("Mochi stream world layer", 15, TextureFormat.RGBA8, width, height, 1, 1);
            gpuTextureView2 = device.createTextureView(gpuTexture3);
            gpuTexture = device.createTexture("Mochi stream snapshot", 15, TextureFormat.RGBA8, width, height, 1, 1);
            gpuTextureView3 = device.createTextureView(gpuTexture);
            width2 = width;
            height2 = height;
            return true;
         }
      } else {
         return false;
      }
   }

   public static boolean checkCondition2() {
      if (counter <= 0 && checkCondition5() && GlCapabilities.returnFalse2(RenderPass.WORLD_ESP)) {
         try {
            if (!checkCondition()) {
               return false;
            } else {
               if (!booleanState4) {
                  createCommandEncoder().clearColorTexture(gpuTexture3, 0);
                  booleanState4 = true;
               }

               updateStateForGpuTexture2(gpuTexture3, gpuTextureView2);
               return true;
            }
         } catch (RuntimeException failure) {
            updateStateForThrowable("world layer", failure);
            return false;
         }
      } else {
         return false;
      }
   }

   private static void updateState3() {
      int intState22 = intState2;
      if (intState22 != 0) {
         intState2 = 0;

         try {
            if (Render2D.isFrameOpen()) {
               Render2D.updateState21();
            }

            HudBloomRenderer.updateState();
            HudBloomRenderer.updateState2();
            updateState5();
         } finally {
            if (intState22 == 2) {
               updateState10();
            } else {
               updateState8();
            }
         }
      }
   }

   public static void updateState4() {
      if (booleanState2 && counter <= 0) {
         booleanState3 = true;
         updateState6(1);
      }
   }

   private static void updateStateForGpuTexture(GpuTexture gpuTexture4) {
      if (gpuTexture2 instanceof GlTexture var1 && gpuTexture4 instanceof GlTexture var2) {
         OpenGlStateSnapshot openGlStateSnapshot = OpenGlStateSnapshot.capture();

         try {
            updateState16(var1.getGlId(), 0);
            if (GL30.glCheckFramebufferStatus(GL30.GL_FRAMEBUFFER) == 36053) {
               updateState14(true);
               GL30.glBlendFuncSeparate(GL11.GL_ONE, GL11.GL_ONE_MINUS_SRC_ALPHA, GL11.GL_ONE, GL11.GL_ONE_MINUS_SRC_ALPHA);
               streamFrameShader.updateState(0.0F);
               updateState12(0, var2.getGlId());
               GL20.glUniform1i(streamFrameShader.glGetUniformLocation("uLayer"), 0);
               GL11.glDrawArrays(GL11.GL_TRIANGLES, 0, 3);
               return;
            }
         } finally {
            openGlStateSnapshot.restore();
         }

         return;
      }
   }

   private static void updateState5() {
      MinecraftClient minecraftClient = MinecraftClient.getInstance();
      if (minecraftClient != null && minecraftClient.gameRenderer != null) {
         GameRendererAccessor gameRenderer = (GameRendererAccessor)minecraftClient.gameRenderer;
         counter2++;

         try {
            gameRenderer.getGuiRenderer().render(gameRenderer.getFogRenderer().getFogBuffer(FogType.NONE));
         } finally {
            counter2--;
         }
      }
   }

   private static void updateState6(int intState22) {
      try {
         if (intState22 == 2) {
            updateStateForGpuTexture2(gpuTexture2, gpuTextureView);
            booleanState = true;
         } else {
            createCommandEncoder().copyTextureToTexture(computeGpuTexture(), gpuTexture, 0, 0, 0, 0, 0, width2, height2);
         }

         intState2 = intState22;
      } catch (RuntimeException failure) {
         updateStateForThrowable("HUD segment", failure);
         intState2 = 0;
      }
   }

   public static boolean checkCondition3() {
      if (booleanState2) {
         return true;
      } else if (counter <= 0 && checkCondition5()) {
         try {
            if (checkCondition() && checkCondition4()) {
               GpuTexture gpuTexture4 = computeGpuTexture();
               if (gpuTexture4 == null) {
                  return false;
               } else {
                  createCommandEncoder().copyTextureToTexture(gpuTexture4, gpuTexture2, 0, 0, 0, 0, 0, width2, height2);
                  if (booleanState4) {
                     updateStateForGpuTexture(gpuTexture3);
                     booleanState = true;
                  }

                  booleanState2 = true;
                  return true;
               }
            } else {
               return false;
            }
         } catch (RuntimeException failure) {
            updateStateForThrowable("local frame", failure);
            return false;
         }
      } else {
         return false;
      }
   }

   private static void updateStateForGpuTexture2(GpuTexture gpuTexture4, GpuTextureView gpuTextureView4) {
      Framebuffer framebuffer = MinecraftClient.getInstance().getFramebuffer();
      if (counter >= gpuTextureArray.length) {
         throw new IllegalStateException("Stream frame swaps nested too deep");
      } else {
         gpuTextureArray[counter] = framebuffer.getColorAttachment();
         gpuTextureViewArray[counter] = framebuffer.getColorAttachmentView();
         counter++;
         FramebufferAccessor framebuffer2 = (FramebufferAccessor)framebuffer;
         framebuffer2.mochi$setColorAttachment(gpuTexture4);
         framebuffer2.mochi$setColorAttachmentView(gpuTextureView4);
      }
   }

   public static void updateState7() {
      while (counter > 0) {
         updateState10();
      }

      booleanState3 = false;
      intState2 = 0;
      counter2 = 0;

      try {
         if (booleanState4 && !booleanState2) {
            checkCondition3();
         }

         if (booleanState2 && booleanState && gpuTexture2 instanceof GlTexture var0) {
            OverlayWindowManager.presentTexture(var0.getGlId(), width2, height2);
         }
      } finally {
         booleanState2 = false;
         booleanState = false;
         booleanState4 = false;
      }
   }

   private static CommandEncoder createCommandEncoder() {
      return RenderSystem.getDevice().createCommandEncoder();
   }

   public static void updateStateForRunnable2(Runnable runnable) {
      runnable.run();
      if (booleanState2 && counter <= 0 && counter2 <= 0) {
         updateStateForGpuTexture2(gpuTexture2, gpuTextureView);

         try {
            runnable.run();
         } finally {
            updateState10();
         }
      }
   }

   private static boolean checkCondition4() {
      if (booleanState5) {
         return true;
      } else if (booleanState6) {
         return false;
      } else {
         try {
            streamFrameShader = new StreamFrameShader(
               "#version 330 core\nuniform sampler2D uLayer;\nout vec4 fragColor;\nvoid main() {\n    fragColor = texelFetch(uLayer, ivec2(gl_FragCoord.xy), 0);\n}\n"
            );
            streamFrameShader3 = new StreamFrameShader("#version 330 core\nout vec4 fragColor;\nvoid main() {\n    fragColor = vec4(0.0);\n}\n");
            streamFrameShader2 = new StreamFrameShader(
               "#version 330 core\nuniform sampler2D uSnapshot;\nuniform sampler2D uMain;\nout vec4 fragColor;\nvoid main() {\n    ivec2 pixel = ivec2(gl_FragCoord.xy);\n    vec4 current = texelFetch(uMain, pixel, 0);\n    if (current == texelFetch(uSnapshot, pixel, 0)) discard;\n    fragColor = current;\n}\n"
            );
            intState = GL30.glGenFramebuffers();
            intState3 = GL30.glGenVertexArrays();
            booleanState5 = true;
            return true;
         } catch (RuntimeException failure) {
            updateStateForThrowable("pass setup", failure);
            return false;
         }
      }
   }

   public static boolean getBooleanState2() {
      return booleanState2;
   }

   private static void updateState8() {
      GpuTexture gpuTexture4 = computeGpuTexture();
      if (gpuTexture2 instanceof GlTexture var1 && gpuTexture instanceof GlTexture var2 && gpuTexture4 instanceof GlTexture var3 && checkCondition4()) {
         OpenGlStateSnapshot openGlStateSnapshot = OpenGlStateSnapshot.capture();
         GL13.glActiveTexture(GL13.GL_TEXTURE1);
         int intValue = GL11.glGetInteger(GL11.GL_TEXTURE_BINDING_2D);

         try {
            updateState16(var1.getGlId(), 0);
            if (GL30.glCheckFramebufferStatus(GL30.GL_FRAMEBUFFER) == 36053) {
               updateState14(false);
               streamFrameShader2.updateState(0.0F);
               updateState12(0, var2.getGlId());
               updateState12(1, var3.getGlId());
               GL20.glUniform1i(streamFrameShader2.glGetUniformLocation("uSnapshot"), 0);
               GL20.glUniform1i(streamFrameShader2.glGetUniformLocation("uMain"), 1);
               GL11.glDrawArrays(GL11.GL_TRIANGLES, 0, 3);
               return;
            }
         } catch (RuntimeException failure) {
            updateStateForThrowable("change propagation", failure);
            return;
         } finally {
            GL13.glActiveTexture(GL13.GL_TEXTURE1);
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, intValue);
            openGlStateSnapshot.restore();
         }

         return;
      }
   }

   public static void updateState9() {
      if (booleanState3) {
         updateState3();
         booleanState3 = false;
      }
   }

   private static void updateState10() {
      if (counter != 0) {
         counter--;
         Framebuffer framebuffer = MinecraftClient.getInstance().getFramebuffer();
         FramebufferAccessor framebuffer2 = (FramebufferAccessor)framebuffer;
         framebuffer2.mochi$setColorAttachment(gpuTextureArray[counter]);
         framebuffer2.mochi$setColorAttachmentView(gpuTextureViewArray[counter]);
         gpuTextureArray[counter] = null;
         gpuTextureViewArray[counter] = null;
      }
   }

   public static void updateState11() {
      updateState10();
   }

   private static void updateState12(int intValue, int intValue2) {
      GL13.glActiveTexture(33984 + intValue);
      GL11.glBindTexture(GL11.GL_TEXTURE_2D, intValue2);
      GL33.glBindSampler(intValue, 0);
   }

   private static GpuTexture computeGpuTexture() {
      if (counter > 0) {
         return gpuTextureArray[0];
      } else {
         Framebuffer framebuffer = MinecraftClient.getInstance().getFramebuffer();
         return framebuffer == null ? null : framebuffer.getColorAttachment();
      }
   }

   public static void updateState13(boolean booleanValue) {
      if (booleanState3) {
         int intState22 = booleanValue ? 2 : 1;
         if (intState2 != intState22) {
            updateState3();
            updateState6(intState22);
         }
      }
   }

   private static void updateStateForThrowable(String string, Throwable throwable) {
      if (!booleanState6) {
         logger.warn("Streamer Mode {} failed; hidden visuals stay off", string, throwable);
      }

      booleanState6 = true;
   }

   private StreamRenderLayers() {
   }

   public static void updateStateForRunnable3(Runnable runnable, Runnable runnable2) {
      updateStateForGpuTexture2(gpuTexture2, gpuTextureView);
      booleanState = true;

      try {
         runnable.run();
         runnable2.run();
      } finally {
         updateState10();
      }
   }

   private static void updateState14(boolean booleanValue) {
      GL11.glViewport(0, 0, width2, height2);
      GL11.glDisable(GL11.GL_SCISSOR_TEST);
      GL11.glDisable(GL11.GL_STENCIL_TEST);
      GL11.glDisable(GL11.GL_CULL_FACE);
      GL11.glDisable(GL11.GL_DEPTH_TEST);
      GL11.glColorMask(true, true, true, true);
      GL30.glBlendEquation(org.lwjgl.opengl.GL14.GL_FUNC_ADD);
      if (booleanValue) {
         GL11.glEnable(GL11.GL_BLEND);
      } else {
         GL11.glDisable(GL11.GL_BLEND);
      }

      GL30.glBindVertexArray(intState3);
   }

   public static boolean checkCondition5() {
      if (!booleanState6) {
      }

      return false;
   }

   private static void updateState15() {
      for (GpuTextureView gpuTextureView4 : new GpuTextureView[]{gpuTextureView, gpuTextureView2, gpuTextureView3}) {
         if (gpuTextureView4 != null && !gpuTextureView4.isClosed()) {
            gpuTextureView4.close();
         }
      }

      for (GpuTexture gpuTexture4 : new GpuTexture[]{gpuTexture2, gpuTexture3, gpuTexture}) {
         if (gpuTexture4 != null && !gpuTexture4.isClosed()) {
            gpuTexture4.close();
         }
      }

      gpuTexture2 = null;
      gpuTextureView = null;
      gpuTexture3 = null;
      gpuTextureView2 = null;
      gpuTexture = null;
      gpuTextureView3 = null;
      width2 = 0;
      height2 = 0;
   }

   private static void updateState16(int intValue, int intValue2) {
      GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, intState);
      GL30.glFramebufferTexture2D(GL30.GL_FRAMEBUFFER, GL30.GL_COLOR_ATTACHMENT0, GL11.GL_TEXTURE_2D, intValue, 0);
      GL30.glFramebufferTexture2D(GL30.GL_FRAMEBUFFER, GL30.GL_DEPTH_ATTACHMENT, GL11.GL_TEXTURE_2D, intValue2, 0);
   }
}

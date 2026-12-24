package cc.mochi;

import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.CompiledRenderPipeline;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.RenderPipeline.Builder;
import com.mojang.blaze3d.pipeline.RenderPipeline.Snippet;
import com.mojang.blaze3d.platform.DepthTestFunction;
import com.mojang.blaze3d.shaders.ShaderType;
import com.mojang.blaze3d.systems.GpuDevice;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexFormatElement;
import com.mojang.blaze3d.vertex.VertexFormat.DrawMode;
import com.mojang.blaze3d.vertex.VertexFormatElement.Type;
import com.mojang.blaze3d.vertex.VertexFormatElement.Usage;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.gl.UniformType;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.util.Identifier;

final class UiRenderPipelines {
   static final VertexFormatElement SHAPE_ELEMENT = registerVertexElement();
   static final VertexFormatElement RADII_ELEMENT = registerVertexElement();
   static final VertexFormatElement STYLE_ELEMENT = registerVertexElement();
   static final VertexFormatElement TEXTURE_COORDINATE_ELEMENT = registerVertexElement();
   static final VertexFormat UI_VERTEX_FORMAT = VertexFormat.builder()
      .add("Position", VertexFormatElement.POSITION)
      .add("Color", VertexFormatElement.COLOR)
      .add("Shape", UiRenderPipelines.SHAPE_ELEMENT)
      .add("Radii", UiRenderPipelines.RADII_ELEMENT)
      .add("Style", STYLE_ELEMENT)
      .add("TexCoord", UiRenderPipelines.TEXTURE_COORDINATE_ELEMENT)
      .build();

   static final RenderPipeline UI = createUiPipeline("pipeline/ui", false);

   static final RenderPipeline UI_EMISSIVE = createUiPipeline("pipeline/ui_emissive", true);

   static final RenderPipeline BLOOM_PREFILTER = fullscreenPipelineBuilder("pipeline/bloom_prefilter", "bloom/downsample")
      .withShaderDefine("MOCHI_PREFILTER")
      .withUniform("MochiBloom", UniformType.UNIFORM_BUFFER)
      .withSampler("Source")
      .withoutBlend()
      .build();

   static final RenderPipeline BLOOM_DOWNSAMPLE = fullscreenPipelineBuilder("pipeline/bloom_downsample", "bloom/downsample")
      .withUniform("MochiBloom", UniformType.UNIFORM_BUFFER)
      .withSampler("Source")
      .withoutBlend()
      .build();

   static final RenderPipeline BLOOM_UPSAMPLE = fullscreenPipelineBuilder("pipeline/bloom_upsample", "bloom/upsample")
      .withUniform("MochiBloom", UniformType.UNIFORM_BUFFER)
      .withSampler("Source")
      .withBlend(BlendFunction.ADDITIVE)
      .build();

   static final RenderPipeline BLOOM_COMPOSITE = fullscreenPipelineBuilder("pipeline/bloom_composite", "bloom/composite")
      .withUniform("MochiBloom", UniformType.UNIFORM_BUFFER)
      .withSampler("Source")
      .withSampler("Core")
      .withBlend(BlendFunction.ADDITIVE)
      .withColorWrite(true, false)
      .build();

   static final RenderPipeline AURORA_BACKDROP = fullscreenPipelineBuilder("pipeline/aurora_backdrop", "backdrop/aurora")
      .withUniform("MochiBackdrop", UniformType.UNIFORM_BUFFER)
      .withBlend(BlendFunction.TRANSLUCENT_PREMULTIPLIED_ALPHA)
      .withColorWrite(true, false)
      .build();

   private static final List<RenderPipeline> ALL_PIPELINES = List.of(UiRenderPipelines.UI, UiRenderPipelines.UI_EMISSIVE, UiRenderPipelines.BLOOM_PREFILTER, UiRenderPipelines.BLOOM_DOWNSAMPLE, UiRenderPipelines.BLOOM_UPSAMPLE, UiRenderPipelines.BLOOM_COMPOSITE, AURORA_BACKDROP);

   private static final Map<String, String> SHADER_SOURCE_CACHE = new ConcurrentHashMap<>();

   private static Builder fullscreenPipelineBuilder(String pipelinePath, String fragmentShaderPath) {
      return RenderPipeline.builder(new Snippet[0])
         .withLocation(Identifier.of("mochi", pipelinePath))
         .withVertexShader(Identifier.of("mochi", "bloom/fullscreen"))
         .withFragmentShader(Identifier.of("mochi", fragmentShaderPath))
         .withDepthWrite(false)
         .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
         .withCull(false)
         .withVertexFormat(VertexFormats.EMPTY, DrawMode.TRIANGLES);
   }

   private static String loadShaderSource(Identifier shaderId, ShaderType shaderType) {
      if (!"mochi".equals(shaderId.getNamespace())) {
         return null;
      } else {
         String string = "assets/mochi/shaders/" + shaderId.getPath() + (shaderType == ShaderType.VERTEX ? ".vsh" : ".fsh");
         return SHADER_SOURCE_CACHE.computeIfAbsent(string, resourcePath -> readResourceUtf8(resourcePath));
      }
   }

   private static VertexFormatElement registerVertexElement() {
      for (int intValue = 31; intValue > 6; intValue--) {
         if (VertexFormatElement.byId(intValue) == null) {
            return VertexFormatElement.register(intValue, 0, Type.FLOAT, Usage.GENERIC, 4);
         }
      }

      throw new IllegalStateException("No free vertex element id left for the 2D renderer");
   }

   private static String readResourceUtf8(String resourcePath) {
      InputStream resourceAsStream = UiRenderPipelines.class.getClassLoader().getResourceAsStream(resourcePath);
      if (resourceAsStream == null) {
         resourceAsStream = Thread.currentThread().getContextClassLoader().getResourceAsStream(resourcePath);
      }

      if (resourceAsStream == null) {
         return null;
      } else {
         try {
            InputStream resourceAsStream2 = resourceAsStream;

            String string;
            try {
               string = new String(resourceAsStream2.readAllBytes(), StandardCharsets.UTF_8);
            } catch (Throwable failure) {
               if (resourceAsStream != null) {
                  try {
                     resourceAsStream2.close();
                  } catch (Throwable failure2) {
                     failure.addSuppressed(failure2);
                  }
               }

               throw failure;
            }

            if (resourceAsStream != null) {
               resourceAsStream.close();
            }

            return string;
         } catch (IOException failure3) {
            return null;
         }
      }
   }

   static void precompileAll() {
      GpuDevice device = RenderSystem.getDevice();

      for (RenderPipeline renderPipeline : ALL_PIPELINES) {
         CompiledRenderPipeline compiledRenderPipeline = device.precompilePipeline(renderPipeline, (shaderId, shaderType) -> loadShaderSource(shaderId, shaderType));
         if (!compiledRenderPipeline.isValid()) {
            throw new IllegalStateException("2D pipeline " + renderPipeline.getLocation() + " failed to compile");
         }
      }
   }

   private UiRenderPipelines() {
   }

   private static RenderPipeline createUiPipeline(String pipelinePath, boolean emissive) {
      Builder builder = RenderPipeline.builder(new Snippet[0])
         .withLocation(Identifier.of("mochi", pipelinePath))
         .withVertexShader(Identifier.of("mochi", "ui/ui"))
         .withFragmentShader(Identifier.of("mochi", "ui/ui"))
         .withUniform("MochiUi", UniformType.UNIFORM_BUFFER)
         .withSampler("Sampler0")
         .withBlend(BlendFunction.TRANSLUCENT_PREMULTIPLIED_ALPHA)
         .withDepthWrite(false)
         .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
         .withCull(false)
         .withVertexFormat(UI_VERTEX_FORMAT, DrawMode.QUADS);
      if (emissive) {
         builder.withShaderDefine("MOCHI_EMISSIVE");
      }

      return builder.build();
   }
}

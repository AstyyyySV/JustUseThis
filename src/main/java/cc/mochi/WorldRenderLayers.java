package cc.mochi;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.RenderPipeline.Snippet;
import com.mojang.blaze3d.platform.DepthTestFunction;
import com.mojang.blaze3d.vertex.VertexFormat.DrawMode;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.render.LayeringTransform;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.RenderSetup;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.util.Identifier;

final class WorldRenderLayers {
   static final RenderPipeline renderPipeline2 = RenderPipeline.builder(new Snippet[]{RenderPipelines.POSITION_COLOR_SNIPPET})
      .withLocation(Identifier.of("mochi", "pipeline/world_fill"))
      .withCull(false)
      .withVertexFormat(VertexFormats.POSITION_COLOR, DrawMode.TRIANGLES)
      .build();
   static final RenderPipeline renderPipeline = RenderPipeline.builder(new Snippet[]{RenderPipelines.POSITION_COLOR_SNIPPET})
      .withLocation(Identifier.of("mochi", "pipeline/world_fill_through_walls"))
      .withCull(false)
      .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
      .withVertexFormat(VertexFormats.POSITION_COLOR, DrawMode.TRIANGLES)
      .build();
   static final RenderPipeline renderPipeline3 = RenderPipeline.builder(new Snippet[]{RenderPipelines.RENDERTYPE_LINES_SNIPPET})
      .withLocation(Identifier.of("mochi", "pipeline/world_lines"))
      .withDepthWrite(false)
      .build();

   static final RenderPipeline renderPipeline4 = RenderPipeline.builder(new Snippet[]{RenderPipelines.RENDERTYPE_LINES_SNIPPET})
      .withLocation(Identifier.of("mochi", "pipeline/world_lines_through_walls"))
      .withDepthWrite(false)
      .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
      .build();

   static final RenderLayer renderLayer3 = RenderLayer.of("mochi_world_fill", RenderSetup.builder(WorldRenderLayers.renderPipeline2).translucent().expectedBufferSize(65536).build());
   static final RenderLayer renderLayer = RenderLayer.of("mochi_world_fill_through_walls", RenderSetup.builder(WorldRenderLayers.renderPipeline).translucent().expectedBufferSize(65536).build());
   static final RenderLayer renderLayer4 = RenderLayer.of(
      "mochi_world_lines",
      RenderSetup.builder(WorldRenderLayers.renderPipeline3).layeringTransform(LayeringTransform.VIEW_OFFSET_Z_LAYERING).translucent().expectedBufferSize(65536).build()
   );
   static final RenderLayer renderLayer2 = RenderLayer.of("mochi_world_lines_through_walls", RenderSetup.builder(WorldRenderLayers.renderPipeline4).translucent().expectedBufferSize(65536).build());

   private WorldRenderLayers() {
   }
}

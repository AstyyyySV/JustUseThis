package cc.jtu.mixin;

import cc.jtu.ItemMeshRenderer;
import cc.jtu.StreamRenderLayers;
import cc.jtu.JtuClient;
import cc.jtu.Render3D;
import cc.jtu.event.impl.render.Render3DEvent;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.client.render.WorldRenderer;
import net.minecraft.client.util.ObjectAllocator;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;
import org.joml.Vector4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.At.Shift;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({WorldRenderer.class})
public class WorldRendererMixin {
   @Inject(
      method = {"Lnet/minecraft/class_761;method_62214(Lcom/mojang/blaze3d/buffers/GpuBufferSlice;Lnet/minecraft/class_11658;Lnet/minecraft/class_3695;Lorg/joml/Matrix4f;Lnet/minecraft/class_9925;Lnet/minecraft/class_9925;ZLnet/minecraft/class_9925;Lnet/minecraft/class_9925;)V"},
      at = {@At(
         value = "INVOKE:LAST",
         target = "Lnet/minecraft/class_4597$class_4598;method_22993()V",
         shift = Shift.AFTER
      )}
   )
   private void jtu$renderWorldVisuals(CallbackInfo ci) {
      MinecraftClient minecraftClient = MinecraftClient.getInstance();
      if (JtuClient.INSTANCE != null && minecraftClient.world != null && minecraftClient.gameRenderer != null) {
         Vec3d cameraPos = minecraftClient.gameRenderer.getCamera().getCameraPos();
         float tickProgress = minecraftClient.getRenderTickCounter().getTickProgress(true);
         boolean booleanValue = StreamRenderLayers.checkCondition2();
         Render3D.updateStateForVec3d2(cameraPos, tickProgress);

         try {
            JtuClient.INSTANCE.getJtuEventBus().post(new Render3DEvent(new MatrixStack(), cameraPos, tickProgress));
            dev.koth.combat.Port.renderWorld(tickProgress);
         } finally {
            try {
               Render3D.updateState11();
            } finally {
               if (booleanValue) {
                  StreamRenderLayers.updateState11();
               }
            }
         }
      }
   }

   @Inject(
      method = {"Lnet/minecraft/class_761;method_22710(Lnet/minecraft/class_9922;Lnet/minecraft/class_9779;ZLnet/minecraft/class_4184;Lorg/joml/Matrix4f;Lorg/joml/Matrix4f;Lorg/joml/Matrix4f;Lcom/mojang/blaze3d/buffers/GpuBufferSlice;Lorg/joml/Vector4f;Z)V"},
      at = {@At("HEAD")}
   )
   private void jtu$beginOutlineFrame(
      ObjectAllocator allocator,
      RenderTickCounter tickCounter,
      boolean renderBlockOutline,
      Camera camera,
      Matrix4f positionMatrix,
      Matrix4f basicProjectionMatrix,
      Matrix4f projectionMatrix,
      GpuBufferSlice fogBuffer,
      Vector4f fogColor,
      boolean renderSky,
      CallbackInfo ci
   ) {
      ItemMeshRenderer.updateStateForMatrix4fc2(positionMatrix, basicProjectionMatrix);
      Render3D.mul(positionMatrix, basicProjectionMatrix);
   }

   @Inject(
      method = {"Lnet/minecraft/class_761;method_22710(Lnet/minecraft/class_9922;Lnet/minecraft/class_9779;ZLnet/minecraft/class_4184;Lorg/joml/Matrix4f;Lorg/joml/Matrix4f;Lorg/joml/Matrix4f;Lcom/mojang/blaze3d/buffers/GpuBufferSlice;Lorg/joml/Vector4f;Z)V"},
      at = {@At("RETURN")}
   )
   private void jtu$endOutlineFrame(
      ObjectAllocator allocator,
      RenderTickCounter tickCounter,
      boolean renderBlockOutline,
      Camera camera,
      Matrix4f positionMatrix,
      Matrix4f basicProjectionMatrix,
      Matrix4f projectionMatrix,
      GpuBufferSlice fogBuffer,
      Vector4f fogColor,
      boolean renderSky,
      CallbackInfo ci
   ) {
      ItemMeshRenderer.updateState3();
   }
}

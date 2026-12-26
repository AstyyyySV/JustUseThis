package cc.jtu.mixin;

import cc.jtu.StreamRenderLayers;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import net.minecraft.client.gui.render.GuiRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin({GuiRenderer.class})
public class GuiRendererMixin {
   private static void callback$jtu$replayIntoStreamFrame$0(Operation original, GuiRenderer renderer, GpuBufferSlice fogBuffer) {
      original.call(new Object[]{renderer, fogBuffer});
   }

   @WrapOperation(
      method = {"Lnet/minecraft/class_11228;method_70890(Lcom/mojang/blaze3d/buffers/GpuBufferSlice;)V"},
      at = {@At(
         value = "INVOKE",
         target = "Lnet/minecraft/class_11228;method_71291(Lcom/mojang/blaze3d/buffers/GpuBufferSlice;)V"
      )}
   )
   private void jtu$replayIntoStreamFrame(GuiRenderer renderer, GpuBufferSlice fogBuffer, Operation<Void> original) {
      StreamRenderLayers.updateStateForRunnable2(() -> callback$jtu$replayIntoStreamFrame$0(original, renderer, fogBuffer));
   }
}

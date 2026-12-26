package cc.jtu.mixin;

import cc.jtu.ItemMeshRenderer;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.item.ItemRenderState;
import net.minecraft.client.util.math.MatrixStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({ItemRenderState.class})
public class ItemRenderStateMixin {
   @Inject(
      method = {"Lnet/minecraft/class_10444;method_65604(Lnet/minecraft/class_4587;Lnet/minecraft/class_11659;III)V"},
      at = {@At("RETURN")}
   )
   private void jtu$exitItem(MatrixStack matrices, OrderedRenderCommandQueue queue, int light, int overlay, int outlineColors, CallbackInfo ci) {
      ItemMeshRenderer.updateState4();
   }

   @Inject(
      method = {"Lnet/minecraft/class_10444;method_65604(Lnet/minecraft/class_4587;Lnet/minecraft/class_11659;III)V"},
      at = {@At("HEAD")}
   )
   private void jtu$enterItem(MatrixStack matrices, OrderedRenderCommandQueue queue, int light, int overlay, int outlineColors, CallbackInfo ci) {
      ItemMeshRenderer.updateState5();
   }
}

package cc.mochi.mixin;

import cc.mochi.NickModule;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.entity.Entity;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin({EntityRenderer.class})
public class EntityRendererMixin {
   @Inject(
      method = {"Lnet/minecraft/class_897;method_62426(Lnet/minecraft/class_1297;)Lnet/minecraft/class_2561;"},
      at = {@At("RETURN")},
      cancellable = true
   )
   private void mochi$nickNametag(Entity entity, CallbackInfoReturnable<Text> cir) {
      if (entity == MinecraftClient.getInstance().player) {
         cir.setReturnValue(NickModule.computeTextForText2((Text)cir.getReturnValue()));
      }
   }
}

package dev.koth.mixin;

import cc.jtu.FriendHighlight;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(MinecraftClient.class)
public class FriendOutlineMixin {
   @Inject(method = "hasOutline", at = @At("RETURN"), cancellable = true)
   private void jtu$friends(Entity entity, CallbackInfoReturnable<Boolean> info) {
      if (!info.getReturnValueZ() && FriendHighlight.shouldOutline(entity)) info.setReturnValue(true);
   }
}

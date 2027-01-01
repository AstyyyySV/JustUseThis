package com.mathelord.eclipse.mixin;

import com.mathelord.eclipse.input.ActivationClickSuppressor;
import net.minecraft.client.MinecraftClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin({MinecraftClient.class})
public abstract class MinecraftClientAttackMixin {
   @Inject(
      method = {"doAttack"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void onDoAttack(CallbackInfoReturnable<Boolean> cir) {
      if (ActivationClickSuppressor.shouldSuppressAttack()) {
         cir.setReturnValue(false);
      }
   }

   @Inject(
      method = {"handleBlockBreaking"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void onHandleBlockBreaking(boolean breaking, CallbackInfo ci) {
      if (breaking && ActivationClickSuppressor.shouldSuppressAttack()) {
         ci.cancel();
      }
   }
}

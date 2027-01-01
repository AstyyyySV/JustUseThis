package com.mathelord.eclipse.mixin;

import com.mathelord.eclipse.privacy.HidePrivacy;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.entity.player.SkinTextures;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin({AbstractClientPlayerEntity.class})
public abstract class AbstractClientPlayerEntityMixin {
   @Inject(
      method = {"getSkin"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void hide$getSkinTextures(CallbackInfoReturnable<SkinTextures> cir) {
      if (HidePrivacy.shouldHideSkins()) {
         AbstractClientPlayerEntity player = (AbstractClientPlayerEntity)(Object)this;
         cir.setReturnValue(HidePrivacy.spoofSkin(player.getUuid()));
      }
   }
}

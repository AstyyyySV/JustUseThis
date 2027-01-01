package com.mathelord.eclipse.mixin;

import com.mathelord.eclipse.privacy.HidePrivacy;
import com.mojang.authlib.GameProfile;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.entity.player.SkinTextures;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin({PlayerListEntry.class})
public abstract class PlayerListEntryMixin {
   @Shadow
   public abstract GameProfile getProfile();

   @Inject(
      method = {"getSkinTextures"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void hide$getSkinTextures(CallbackInfoReturnable<SkinTextures> cir) {
      if (HidePrivacy.shouldHideSkins() || HidePrivacy.shouldHideTabList()) {
         cir.setReturnValue(HidePrivacy.spoofSkin(this.getProfile()));
      }
   }
}

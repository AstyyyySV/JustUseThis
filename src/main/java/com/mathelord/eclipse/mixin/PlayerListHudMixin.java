package com.mathelord.eclipse.mixin;

import com.mathelord.eclipse.privacy.HidePrivacy;
import net.minecraft.text.Text;
import net.minecraft.client.gui.hud.PlayerListHud;
import net.minecraft.client.network.PlayerListEntry;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin({PlayerListHud.class})
public abstract class PlayerListHudMixin {
   @Inject(
      method = {"getPlayerName"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void hide$getPlayerName(PlayerListEntry entry, CallbackInfoReturnable<Text> cir) {
      if (HidePrivacy.shouldHideNames() || HidePrivacy.shouldHideTabList()) {
         cir.setReturnValue(Text.literal(HidePrivacy.spoofName(entry.getProfile())));
      }
   }
}

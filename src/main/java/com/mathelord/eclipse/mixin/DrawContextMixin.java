package com.mathelord.eclipse.mixin;

import com.mathelord.eclipse.privacy.HidePrivacy;
import net.minecraft.text.Text;
import net.minecraft.client.gui.DrawContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin({DrawContext.class})
public abstract class DrawContextMixin {
   @ModifyVariable(
      method = {"drawTextWithShadow(Lnet/minecraft/client/font/TextRenderer;Ljava/lang/String;III)V"},
      at = @At("HEAD"),
      argsOnly = true,
      ordinal = 0
   )
   private String hide$drawTextWithShadowString(String text) {
      return HidePrivacy.spoofString(text);
   }

   @ModifyVariable(
      method = {"drawText(Lnet/minecraft/client/font/TextRenderer;Ljava/lang/String;IIIZ)V"},
      at = @At("HEAD"),
      argsOnly = true,
      ordinal = 0
   )
   private String hide$drawTextString(String text) {
      return HidePrivacy.spoofString(text);
   }

   @ModifyVariable(
      method = {"drawTextWithShadow(Lnet/minecraft/client/font/TextRenderer;Lnet/minecraft/text/Text;III)V"},
      at = @At("HEAD"),
      argsOnly = true,
      ordinal = 0
   )
   private Text hide$drawTextWithShadowText(Text text) {
      return HidePrivacy.spoofText(text);
   }

   @ModifyVariable(
      method = {"drawText(Lnet/minecraft/client/font/TextRenderer;Lnet/minecraft/text/Text;IIIZ)V"},
      at = @At("HEAD"),
      argsOnly = true,
      ordinal = 0
   )
   private Text hide$drawTextText(Text text) {
      return HidePrivacy.spoofText(text);
   }
}

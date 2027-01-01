package com.mathelord.eclipse.mixin;

import com.mathelord.eclipse.privacy.HidePrivacy;
import net.minecraft.text.Text;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.text.StringVisitable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin({TextRenderer.class})
public abstract class TextRendererMixin {
   @ModifyVariable(
      method = {"wrapLines(Lnet/minecraft/text/StringVisitable;I)Ljava/util/List;"},
      at = @At("HEAD"),
      argsOnly = true,
      ordinal = 0
   )
   private StringVisitable hide$wrapLines(StringVisitable text) {
      if (text == null) {
         return null;
      } else {
         String spoofed = HidePrivacy.spoofString(text.getString());
         return (StringVisitable)(spoofed.equals(text.getString()) ? text : Text.literal(spoofed));
      }
   }

   @ModifyVariable(
      method = {"trimToWidth(Lnet/minecraft/text/StringVisitable;I)Lnet/minecraft/text/StringVisitable;"},
      at = @At("HEAD"),
      argsOnly = true,
      ordinal = 0
   )
   private StringVisitable hide$trimToWidth(StringVisitable text) {
      if (text == null) {
         return null;
      } else {
         String spoofed = HidePrivacy.spoofString(text.getString());
         return (StringVisitable)(spoofed.equals(text.getString()) ? text : Text.literal(spoofed));
      }
   }
}

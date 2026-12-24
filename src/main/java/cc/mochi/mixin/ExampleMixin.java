package cc.mochi.mixin;

import net.minecraft.server.MinecraftServer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({MinecraftServer.class})
public class ExampleMixin {
   @Inject(
      at = {@At("HEAD")},
      method = {"Lnet/minecraft/server/MinecraftServer;method_3735()V"}
   )
   private void init(CallbackInfo info) {
   }
}

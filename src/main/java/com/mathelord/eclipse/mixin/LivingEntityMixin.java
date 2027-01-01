package com.mathelord.eclipse.mixin;

import com.mathelord.eclipse.modules.NoJumpDelay;
import meteordevelopment.meteorclient.systems.modules.Modules;
import net.minecraft.entity.LivingEntity;
import net.minecraft.client.MinecraftClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({LivingEntity.class})
public abstract class LivingEntityMixin {
   @Shadow
   private int jumpingCooldown;

   @Inject(
      method = {"tickMovement"},
      at = {@At("TAIL")}
   )
   private void eclipse$removeJumpDelay(CallbackInfo ci) {
      MinecraftClient mc = MinecraftClient.getInstance();
      if ((Object)this == mc.player) {
         NoJumpDelay module = (NoJumpDelay)Modules.get().get(NoJumpDelay.class);
         if (module != null && module.isActive()) {
            this.jumpingCooldown = 0;
         }
      }
   }
}

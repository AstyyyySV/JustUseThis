package com.mathelord.eclipse.mixin;

import com.mathelord.eclipse.aim.DecoupledAimState;
import net.minecraft.entity.Entity;
import net.minecraft.client.MinecraftClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({Entity.class})
public abstract class LookDirectionMixin {
   @Inject(
      method = {"changeLookDirection"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void eclipse$decoupledLookDirection(double cursorDeltaX, double cursorDeltaY, CallbackInfo ci) {
      DecoupledAimState state = DecoupledAimState.get();
      if (state.isActive()) {
         MinecraftClient mc = MinecraftClient.getInstance();
         if (mc.player != null && (Object)this == mc.player) {
            float dYaw = (float)(cursorDeltaX * 0.15);
            float dPitch = (float)(cursorDeltaY * 0.15);
            state.applyMouseDelta(dYaw, dPitch);
            ci.cancel();
         }
      }
   }
}

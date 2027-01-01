package com.mathelord.eclipse.mixin;

import com.mathelord.eclipse.aim.SilentAimSystem;
import net.minecraft.entity.Entity;
import net.minecraft.client.MinecraftClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin({Entity.class})
public abstract class MovementCorrectionMixin {
   @Redirect(
      method = {"updateVelocity"},
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/entity/Entity;getYaw()F"
      )
   )
   private float eclipse$correctMovementYaw(Entity entity) {
      if (entity != MinecraftClient.getInstance().player) {
         return entity.getYaw();
      } else {
         SilentAimSystem system = SilentAimSystem.get();
         return !system.hasActiveSilentAim() ? entity.getYaw() : system.getLastSilentYaw();
      }
   }
}

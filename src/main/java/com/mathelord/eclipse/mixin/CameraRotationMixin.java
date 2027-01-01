package com.mathelord.eclipse.mixin;

import com.mathelord.eclipse.aim.DecoupledAimState;
import net.minecraft.entity.Entity;
import net.minecraft.world.World;
import net.minecraft.client.render.Camera;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({Camera.class})
public abstract class CameraRotationMixin {
   @Shadow
   protected abstract void setRotation(float var1, float var2);

   @Inject(
      method = {"update"},
      at = {@At("TAIL")}
   )
   private void eclipse$overrideVisualRotation(
      World area, Entity focusedEntity, boolean thirdPerson, boolean inverseView, float tickProgress, CallbackInfo ci
   ) {
      DecoupledAimState state = DecoupledAimState.get();
      if (state.isActive()) {
         if (!thirdPerson) {
            this.setRotation(state.getVisualYaw(), state.getVisualPitch());
         }
      }
   }
}

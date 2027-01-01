package com.mathelord.eclipse.mixin;

import com.mathelord.eclipse.aim.DecoupledMovementSteering;
import net.minecraft.client.input.KeyboardInput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({KeyboardInput.class})
public abstract class InputMovementSteeringMixin {
   @Inject(
      method = {"tick"},
      at = {@At("RETURN")}
   )
   private void eclipse$steerDecoupledMovementInput(CallbackInfo ci) {
      DecoupledMovementSteering.applyToStoredInput((KeyboardInput)(Object)this);
   }
}

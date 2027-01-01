package com.mathelord.eclipse.mixin;

import java.util.Map;
import meteordevelopment.meteorclient.systems.System;
import meteordevelopment.meteorclient.systems.Systems;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(
   value = {Systems.class},
   remap = false
)
public class SystemsSafeGetMixin {
   @Shadow
   private static Map<Class<? extends System<?>>, System<?>> systems;

   @Inject(
      method = {"get"},
      at = {@At("HEAD")},
      cancellable = true,
      remap = false
   )
   private static <T extends System<?>> void safeGet(Class<T> klass, CallbackInfoReturnable<T> cir) {
      if (systems.isEmpty()) {
         cir.setReturnValue(null);
      }
   }
}

package cc.jtu.mixin;

import cc.jtu.FullBrightModule;
import cc.jtu.JtuClient;
import java.util.Optional;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.world.dimension.DimensionType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin({LightmapTextureManager.class})
public class LightmapTextureManagerMixin {
   @Inject(
      method = {"Lnet/minecraft/class_765;method_23284(Lnet/minecraft/class_2874;I)F"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private static void setBrightness(DimensionType dimensionType, int light, CallbackInfoReturnable<Float> ci) {
      if (isFullBrightEnabled()) {
         ci.setReturnValue(1.0F);
      }
   }

   @Inject(
      method = {"Lnet/minecraft/class_765;method_62226(FI)F"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private static void setBrightnessFloat(float f, int i, CallbackInfoReturnable<Float> ci) {
      if (isFullBrightEnabled()) {
         ci.setReturnValue(1.0F);
      }
   }

   private static boolean isFullBrightEnabled() {
      if (JtuClient.INSTANCE != null && JtuClient.INSTANCE.moduleManager != null) {
         Optional optional = JtuClient.INSTANCE.moduleManager.findFirst(FullBrightModule.class);
         return optional.isPresent() && ((FullBrightModule)optional.get()).checkCondition();
      } else {
         return false;
      }
   }
}

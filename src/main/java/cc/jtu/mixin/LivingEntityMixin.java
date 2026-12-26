package cc.jtu.mixin;

import cc.jtu.SwingSpeedModule;
import cc.jtu.JtuClient;
import cc.jtu.event.impl.player.JumpEvent;
import java.util.Optional;
import net.minecraft.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin({LivingEntity.class})
public class LivingEntityMixin {
   @Inject(
      method = {"Lnet/minecraft/class_1309;method_6043()V"},
      at = {@At("TAIL")}
   )
   public void jumpInject(CallbackInfo ci) {
      if (JtuClient.INSTANCE != null && JtuClient.mc != null && JtuClient.mc.player != null) {
         if ((Object)this == JtuClient.mc.player) {
            JtuClient.INSTANCE.getJtuEventBus().post(new JumpEvent());
         }
      }
   }

   @Inject(
      method = {"Lnet/minecraft/class_1309;method_6028()I"},
      at = {@At("HEAD")},
      cancellable = true
   )
   public void getHandSwingDurationInject(CallbackInfoReturnable<Integer> cir) {
      if (JtuClient.INSTANCE != null && JtuClient.mc != null) {
         Optional optional = JtuClient.INSTANCE.getModuleManager().findFirst(SwingSpeedModule.class);
         if (optional.isPresent()) {
            SwingSpeedModule swingSpeedModule = (SwingSpeedModule)optional.get();
            if (swingSpeedModule.isEnabled()) {
               cir.setReturnValue(swingSpeedModule.intValue());
            }
         }
      }
   }
}

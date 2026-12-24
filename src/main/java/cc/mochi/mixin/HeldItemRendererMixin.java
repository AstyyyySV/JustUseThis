package cc.mochi.mixin;

import cc.mochi.HotbarSwapCoordinator;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.render.item.HeldItemRenderer;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin({HeldItemRenderer.class})
public class HeldItemRendererMixin {
   @WrapOperation(
      method = {"Lnet/minecraft/class_759;method_3220()V"},
      at = {@At(
         value = "INVOKE",
         target = "Lnet/minecraft/class_746;method_6047()Lnet/minecraft/class_1799;"
      )}
   )
   private ItemStack mochi$visualMainHand(ClientPlayerEntity player, Operation<ItemStack> original) {
      return HotbarSwapCoordinator.computeItemStackForLivingEntity(player, (ItemStack)original.call(new Object[]{player}));
   }

   @WrapOperation(
      method = {"Lnet/minecraft/class_759;method_3220()V"},
      at = {@At(
         value = "INVOKE",
         target = "Lnet/minecraft/class_746;method_75194(F)F"
      )}
   )
   private float mochi$visualEquipProgress(ClientPlayerEntity player, float baseTime, Operation<Float> original) {
      return HotbarSwapCoordinator.computeFloatForClientPlayerEntity(player, baseTime, (Float)original.call(new Object[]{player, baseTime}));
   }

   @WrapOperation(
      method = {"Lnet/minecraft/class_759;method_33303(Lnet/minecraft/class_746;)Lnet/minecraft/class_759$class_5773;"},
      at = {@At(
         value = "INVOKE",
         target = "Lnet/minecraft/class_746;method_6047()Lnet/minecraft/class_1799;"
      )}
   )
   private static ItemStack mochi$visualHandChoice(ClientPlayerEntity player, Operation<ItemStack> original) {
      return HotbarSwapCoordinator.computeItemStackForLivingEntity(player, (ItemStack)original.call(new Object[]{player}));
   }
}

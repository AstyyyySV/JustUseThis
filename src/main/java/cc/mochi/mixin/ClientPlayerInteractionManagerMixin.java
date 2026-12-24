package cc.mochi.mixin;

import cc.mochi.AutoComboModule;
import cc.mochi.AnchorModuleAccess;
import cc.mochi.HeldItemOverride;
import cc.mochi.CombatTargetTracker;
import cc.mochi.EntityMotionTracker;
import cc.mochi.ModuleLookup;
import cc.mochi.CombatTickBudget;
import cc.mochi.MochiClient;
import cc.mochi.event.impl.player.AttackEvent;
import cc.mochi.event.impl.player.BowReleaseEvent;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.network.ClientPlayerInteractionManager;
import net.minecraft.component.type.PiercingWeaponComponent;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.At.Shift;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin({ClientPlayerInteractionManager.class})
public class ClientPlayerInteractionManagerMixin {
   @Inject(
      method = {"Lnet/minecraft/class_636;method_75407(Lnet/minecraft/class_12125;)V"},
      at = {@At(
         value = "INVOKE",
         target = "Lnet/minecraft/class_636;method_2911()V",
         shift = Shift.AFTER
      )}
   )
   private void observePiercingAttack(PiercingWeaponComponent weapon, CallbackInfo ci) {
      CombatTickBudget.updateState2();
   }

   @Inject(
      method = {"Lnet/minecraft/class_636;method_2896(Lnet/minecraft/class_746;Lnet/minecraft/class_1268;Lnet/minecraft/class_3965;)Lnet/minecraft/class_1269;"},
      at = {@At("HEAD")}
   )
   private void onInteractBlock(ClientPlayerEntity player, Hand hand, BlockHitResult hitResult, CallbackInfoReturnable<ActionResult> cir) {
      CombatTickBudget.setBooleanState322();
      AnchorModuleAccess.updateStateForHitResult(hitResult);
      cc.mochi.XbowCartModule.onBlockUse(player.getStackInHand(hand).getItem());
   }

   @Inject(
      method = {"Lnet/minecraft/class_636;method_2918(Lnet/minecraft/class_1657;Lnet/minecraft/class_1297;)V"},
      at = {@At(
         value = "INVOKE",
         target = "Lnet/minecraft/class_636;method_2911()V",
         shift = Shift.AFTER
      )}
   )
   private void attackEntityInject(PlayerEntity player, Entity target, CallbackInfo callbackInfo) {
      CombatTickBudget.updateState2();
      HeldItemOverride.updateStateForPlayerEntity(player, target);
      MochiClient.INSTANCE.getMochiEventBus().post(new AttackEvent(target));
      CombatTargetTracker.updateStateForEntity(target);
      EntityMotionTracker.updateStateForEntity2(target);
      AutoComboModule autoComboModule = (AutoComboModule)ModuleLookup.computeModuleForClass(AutoComboModule.class);
      if (autoComboModule != null && autoComboModule.isEnabled()) {
         autoComboModule.updateStateForEntity(target);
      }
   }

   @Inject(
      method = {"Lnet/minecraft/class_636;method_2897(Lnet/minecraft/class_1657;)V"},
      at = {@At(
         value = "INVOKE",
         target = "Lnet/minecraft/class_1657;method_6075()V"
      )}
   )
   private void observeBowRelease(PlayerEntity player, CallbackInfo ci) {
      if (MochiClient.INSTANCE != null) {
         MochiClient.INSTANCE.getMochiEventBus().post(new BowReleaseEvent(player));
      }
   }

   @Mixin({ClientPlayerInteractionManager.class})
   public interface ClientPlayerInteractionManagerAccessor {
      @Mutable
      @Accessor("field_3716:I")
      void setBlockBreakingCooldown(int intValue);

      @Invoker("method_2911()V")
      void mochi$syncSelectedSlot();
   }
}

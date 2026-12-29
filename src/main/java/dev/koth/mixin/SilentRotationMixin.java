package dev.koth.mixin;

import cc.jtu.combat.SilentRotation;
import net.minecraft.client.world.ClientWorld;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The player and its firework rocket both tick here, so both see the silent rotation. */
@Mixin(ClientWorld.class)
public class SilentRotationMixin {
    @Inject(method = "tickEntities", at = @At("HEAD"))
    private void jtu$silentApply(CallbackInfo ci) {
        SilentRotation.apply();
    }

    @Inject(method = "tickEntities", at = @At("RETURN"))
    private void jtu$silentRestore(CallbackInfo ci) {
        SilentRotation.restore();
    }
}

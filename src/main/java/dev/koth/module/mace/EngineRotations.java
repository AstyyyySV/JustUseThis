package dev.koth.module.mace;

import dev.koth.combat.Rotation;
import dev.koth.combat.Rotations;
import net.minecraft.client.MinecraftClient;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;

/** Silent aim and item use on top of the module rotation manager. */
public final class EngineRotations {
    private EngineRotations() {}

    public static boolean aim(float yaw, float pitch) {
        if (!Rotations.canRotate()) return false;
        Rotations.set(new Rotation(yaw, pitch));
        return true;
    }

    static void check() {}

    /** Uses the held item without targeting a block. */
    public static void useItem() {
        var mc = MinecraftClient.getInstance();
        useOn(BlockHitResult.createMissed(mc.player.getEyePos(), net.minecraft.util.math.Direction.UP, mc.player.getBlockPos()));
    }

    public static void useOn(HitResult target) {
        var mc = MinecraftClient.getInstance();
        ActionResult result;
        if (target instanceof BlockHitResult block && target.getType() == HitResult.Type.BLOCK) {
            result = mc.interactionManager.interactBlock(mc.player, Hand.MAIN_HAND, block);
        } else {
            result = mc.interactionManager.interactItem(mc.player, Hand.MAIN_HAND);
        }
        if (result.isAccepted()) mc.player.swingHand(Hand.MAIN_HAND);
    }
}

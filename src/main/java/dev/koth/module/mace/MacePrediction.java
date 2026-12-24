package dev.koth.module.mace;

import dev.koth.combat.PortModule;
import dev.koth.combat.Render3D;
import dev.koth.combat.Targets;
import dev.koth.combat.World;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

/**
 * Pvp MacePrediction: while the target is airborne it draws the target's predicted air path and landing spot; on the
 * ground it draws their predicted ground path, plus range circles around the landing point.
 */
public final class MacePrediction extends PortModule {
    public MacePrediction() { super("Mace Prediction"); }

    @Override public void onRenderWorld(float tickDelta) {
        if (bool("Own Fall") && !mc.player.isOnGround() && mc.player.getVelocity().y < 0) {
            Vec3d landing = airPath(mc.player, mc.player.getVelocity(), tickDelta);
            if (landing != null && bool("Range Circles")) circles(landing);
        }
        PlayerEntity target = Targets.closestPlayer();
        if (target == null) return;
        if (World.heightAboveGround(target) < 0.3F) {
            if (!bool("Predict Ground Path")) return;
            if (bool("Range Circles")) circles(target.getLerpedPos(tickDelta));
            groundPath(target, tickDelta);
            return;
        }
        if (!bool("Predict Air Path")) return;
        // Other entities report no useful velocity on the client, so use how far they moved.
        Vec3d moved = new Vec3d(target.getX() - target.lastX, target.getY() - target.lastY, target.getZ() - target.lastZ);
        Vec3d landing = airPath(target, moved, tickDelta);
        if (landing != null && bool("Range Circles")) circles(landing);
    }

    private void circles(Vec3d at) {
        float alpha = num("Circle Alpha") / 255.0F;
        Render3D.ring(at, 3.0F, Render3D.alpha(color("Circle Inner"), 0.8F), Render3D.alpha(color("Circle Outer"), 0.2F * alpha * 5.0F));
    }

    private Vec3d airPath(Entity target, Vec3d velocity, float tickDelta) {
        Vec3d pos = target.getLerpedPos(tickDelta);
        int ticks = integer("Max Air Pred. Ticks");
        for (int i = 0; i < ticks; i++) {
            Vec3d previous = pos;
            pos = pos.add(velocity);
            BlockPos below = BlockPos.ofFloored(pos.x, pos.y - 0.1, pos.z);
            if (solid(below) || pos.y <= mc.world.getBottomY()) {
                Vec3d landing = new Vec3d(pos.x, below.getY() + 1, pos.z);
                Render3D.line(previous, landing, color("Air Path Color"), num("Line Width"));
                marker(landing, color("Air Landing Color"));
                return landing;
            }
            // The first metre is inside the body; skip it so it does not cover your view.
            if (i > 1) Render3D.line(previous, pos, color("Air Path Color"), num("Line Width"));
            velocity = velocity.subtract(0.0, 0.08, 0.0).multiply(0.91, 0.98, 0.91);
        }
        return null;
    }

    private boolean solid(BlockPos pos) { return !mc.world.getBlockState(pos).getCollisionShape(mc.world, pos).isEmpty(); }

    private void groundPath(PlayerEntity target, float tickDelta) {
        Vec3d pos = target.getLerpedPos(tickDelta);
        Vec3d velocity = new Vec3d(target.getX() - target.lastX, 0.0, target.getZ() - target.lastZ);
        if (velocity.horizontalLengthSquared() < 0.0001) return;
        int ticks = integer("Ground Pred. Ticks");
        for (int i = 0; i < ticks; i++) {
            Vec3d previous = pos;
            pos = pos.add(velocity);
            if (!solid(BlockPos.ofFloored(pos.x, pos.y - 0.1, pos.z))) break;
            Render3D.line(previous.add(0, 0.05, 0), pos.add(0, 0.05, 0), color("Ground Path Color"), num("Line Width"));
        }
    }

    private void marker(Vec3d at, int color) {
        Box box = new Box(at.x - 0.3, at.y, at.z - 0.3, at.x + 0.3, at.y + 1.8, at.z + 0.3);
        switch (mode("Mode")) {
            case "Box" -> Render3D.box(box, Render3D.alpha(color, 0.5F), 0);
            case "Outline" -> Render3D.box(box, 0, color);
            default -> Render3D.box(box, Render3D.alpha(color, 0.35F), color);
        }
    }
}

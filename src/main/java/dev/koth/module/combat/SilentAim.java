package dev.koth.module.combat;

import dev.koth.combat.Aim;
import dev.koth.combat.Inv;
import dev.koth.combat.Port;
import dev.koth.combat.PortModule;
import dev.koth.combat.Render3D;
import dev.koth.combat.Rotation;
import dev.koth.combat.Rotations;
import dev.koth.combat.Targets;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.decoration.ArmorStandEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.AxeItem;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

/**
 * When you attack and miss near a target, the attack goes to the target instead, with a server-side rotation to the
 * closest body part and without moving your camera. Continuous Tracking keeps the server aim on the target.
 */
public final class SilentAim extends PortModule implements Rotation.Source {
    private static final String[] PARTS = {"Head", "Neck", "Chest", "Waist", "Thighs", "Legs"};
    private static final double[] HEIGHTS = {0.95, 0.85, 0.7, 0.55, 0.35, 0.1};
    private Vec3d dot;

    public SilentAim() { super("Silent Aim"); }

    @Override public void onEnable() { dot = null; Rotations.add(this); }
    @Override public void onDisable() { dot = null; Rotations.remove(this); }

    private boolean active() {
        if (mc.currentScreen != null || Port.enabled("Kill Aura")) return false;
        var stack = mc.player.getMainHandStack();
        return !bool("Weapon Only") || Inv.sword(stack) || stack.getItem() instanceof AxeItem || Inv.mace(stack);
    }
    private boolean outside(Rotation rotation) {
        return Math.abs(Aim.wrap(rotation.yaw - mc.player.getYaw())) > num("Max Yaw") || Math.abs(rotation.pitch - mc.player.getPitch()) > num("Max Pitch");
    }
    private Entity target() {
        Entity best = null;
        double bestDistance = num("Range");
        for (Entity entity : mc.world.getEntities()) {
            if (entity == mc.player || !(entity instanceof LivingEntity living) || !living.isAlive() || entity instanceof ArmorStandEntity) continue;
            if (bool("Player Only") && !(entity instanceof PlayerEntity)) continue;
            if (Targets.friend(entity) || !bool("Through Walls") && !mc.player.canSee(entity)) continue;
            double distance = Math.sqrt(entity.getBoundingBox().squaredMagnitude(mc.player.getEyePos()));
            if (distance <= bestDistance && !outside(Aim.to(aimPoint(entity)))) { bestDistance = distance; best = entity; }
        }
        return best;
    }

    @Override public boolean onAttackKey() {
        if (!active()) return false;
        HitResult hit = mc.crosshairTarget;
        boolean missed = hit == null || hit.getType() == HitResult.Type.MISS
            || hit.getType() == HitResult.Type.BLOCK && Inv.sword(mc.player.getMainHandStack());
        if (!missed) return false;
        Entity entity = target();
        if (entity == null) return false;
        Rotation rotation = Aim.to(aimPoint(entity));
        Rotations.set(rotation);
        dot = aimPoint(entity);
        Port.preAttack();
        Inv.attack(entity);
        return true;
    }
    @Override public boolean onBlockBreaking() {
        if (!active() || !Inv.sword(mc.player.getMainHandStack())) return false;
        HitResult hit = mc.crosshairTarget;
        return hit != null && hit.getType() == HitResult.Type.BLOCK && target() != null;
    }

    @Override public Rotation rotation() {
        if (!bool("Continuous Tracking") || !active()) return null;
        Entity entity = target();
        if (entity == null) { dot = null; return null; }
        dot = aimPoint(entity);
        return Aim.to(dot);
    }
    private Vec3d aimPoint(Entity entity) {
        Vec3d eyes = mc.player.getEyePos();
        Box box = entity.getBoundingBox();
        double height = box.maxY - box.minY;
        if (height <= 0.0) return entity.getEyePos();
        double x = MathHelper.clamp(eyes.x, box.minX, box.maxX), z = MathHelper.clamp(eyes.z, box.minZ, box.maxZ);
        double horizontal = (eyes.x - x) * (eyes.x - x) + (eyes.z - z) * (eyes.z - z), best = Double.POSITIVE_INFINITY;
        Vec3d point = null;
        for (int i = 0; i < PARTS.length; i++) {
            if (!multi("Aim Points", PARTS[i])) continue;
            double y = box.minY + HEIGHTS[i] * height, dy = eyes.y - y, distance = horizontal + dy * dy;
            if (distance < best) { best = distance; point = new Vec3d(x, y, z); }
        }
        return point != null ? point : entity.getEyePos();
    }

    @Override public void onRenderWorld(float tickDelta) {
        if (!bool("Render Dot") || dot == null) return;
        float size = num("Dot Size");
        int color = color("Dot Color");
        int outline = (Math.min(255, ((color >>> 24) & 255) + 55) << 24) | (color & 0xFFFFFF);
        Render3D.box(new Box(dot.x - size, dot.y - size, dot.z - size, dot.x + size, dot.y + size, dot.z + size), 0, outline);
    }
}

package cc.jtu.combat;

import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

/**
 * Decides where to move around an opponent and turns that into key presses. The wanted direction is computed freely,
 * filtered over time and only then snapped to keys with hysteresis, which is what removes the jitter.
 */
public final class StrafeEngine {
   public static final String[] MODES = {"Adaptive", "Circle", "Backwards", "Random", "Target-Based", "Hybrid"};

   /** What the caller wants this tick. */
   public static final class Config {
      public String mode = "Adaptive";
      public double strength = 1.0;
      public double min = 2.3;
      public double max = 3.0;
      public double smooth = 3.0;
      public int predict = 3;
      public boolean sprint = true;
      public boolean autoJump;
      public boolean sneakJuke;
      public boolean switchWhenHit = true;
      public boolean flipOnWall = true;
      public boolean edgeSafety = true;
   }

   private static final MinecraftClient mc = MinecraftClient.getInstance();

   private LivingEntity last;
   private Vec3d velocity = Vec3d.ZERO;
   private double dirX;
   private double dirZ;
   private int side = 1;
   private int sideTicks;
   private int forwardKey;
   private int sideKey;
   private double noise;
   private int noiseTicks;
   private double noiseGoal;

   public void reset() {
      last = null;
      velocity = Vec3d.ZERO;
      dirX = dirZ = 0.0;
      forwardKey = sideKey = 0;
   }

   public void tick(LivingEntity target, Config config) {
      if (target != last) {
         reset();
         last = target;
         side = ThreadLocalRandom.current().nextBoolean() ? 1 : -1;
      }
      sideTicks++;
      Vec3d moved = new Vec3d(target.getX() - target.lastX, 0.0, target.getZ() - target.lastZ);
      velocity = velocity.multiply(0.6).add(moved.multiply(0.4));

      double px = target.getX() + velocity.x * config.predict - mc.player.getX();
      double pz = target.getZ() + velocity.z * config.predict - mc.player.getZ();
      double distance = Math.max(0.05, Math.hypot(px, pz));
      double ux = px / distance, uz = pz / distance;
      // Left of the line to the target.
      double lx = uz, lz = -ux;
      double closing = -(velocity.x * ux + velocity.z * uz);
      double drifting = velocity.x * lx + velocity.z * lz;

      double middle = (config.min + config.max) / 2.0;
      double half = Math.max(0.25, (config.max - config.min) / 2.0);
      double radial = MathHelper.clamp((distance - middle) / half, -1.0, 1.0);
      if (Math.abs(radial) < 0.5) radial *= 0.4;
      // Give ground when they rush, follow when they back away.
      radial = MathHelper.clamp(radial - MathHelper.clamp(closing * 4.0, -0.6, 0.6), -1.0, 1.0);

      int minHold = 6 + (int) Math.round(config.smooth * 2.0);
      if (config.switchWhenHit && mc.player.hurtTime == 9 && sideTicks > 6) flip(config);

      String mode = config.mode;
      if (mode.equals("Adaptive")) {
         boolean retreat = distance < middle && (closing > 0.1 || CombatTracker.comboTaken() >= 2
               || mc.player.getAttackCooldownProgress(0.5F) < 0.35F);
         mode = retreat ? "Backwards" : "Circle";
         if (sideTicks > minHold * 2 + 8) side = awayFromAim(target, lx, lz);
      }

      double tangent = side * config.strength;
      double extraX = 0.0, extraZ = 0.0;
      switch (mode) {
         case "Backwards" -> {
            radial = distance < config.max + 0.3 ? -1.0 : radial;
            tangent *= 0.6;
            if (sideTicks > minHold + 6) side = awayFromAim(target, lx, lz);
         }
         case "Random" -> {
            if (--noiseTicks <= 0) {
               noiseTicks = 5 + ThreadLocalRandom.current().nextInt(12);
               noiseGoal = ThreadLocalRandom.current().nextDouble(-0.55, 0.55);
               if (sideTicks > minHold && ThreadLocalRandom.current().nextInt(3) == 0) flip(config);
            }
            noise += (noiseGoal - noise) * 0.2;
            radial = MathHelper.clamp(radial + noise, -1.0, 1.0);
         }
         case "Target-Based" -> {
            // Cross against their strafe; when they stand still, leave their crosshair.
            int wanted = Math.abs(drifting) > 0.07 ? drifting > 0 ? -1 : 1 : awayFromAim(target, lx, lz);
            if (wanted != side && sideTicks > minHold) flip(config);
         }
         case "Hybrid" -> {
            Vec3d look = target.getRotationVector();
            double bx = target.getX() - look.x * middle - mc.player.getX();
            double bz = target.getZ() - look.z * middle - mc.player.getZ();
            double length = Math.max(0.05, Math.hypot(bx, bz));
            extraX = bx / length * 0.35;
            extraZ = bz / length * 0.35;
            if (sideTicks > minHold * 3) side = awayFromAim(target, lx, lz);
         }
         default -> {
         }
      }

      if (config.flipOnWall && mc.player.horizontalCollision && sideTicks > 5) flip(config);

      double wx = lx * tangent + ux * radial + extraX;
      double wz = lz * tangent + uz * radial + extraZ;
      double length = Math.max(1.0E-4, Math.hypot(wx, wz));
      double alpha = 1.0 / (1.0 + config.smooth * 0.45);
      dirX += (wx / length - dirX) * alpha;
      dirZ += (wz / length - dirZ) * alpha;

      double yaw = Math.toRadians(mc.player.getYaw());
      double size = Math.max(1.0E-4, Math.hypot(dirX, dirZ));
      double forward = (dirX * -Math.sin(yaw) + dirZ * Math.cos(yaw)) / size;
      double leftward = (dirX * Math.cos(yaw) + dirZ * Math.sin(yaw)) / size;
      forwardKey = snap(forward, forwardKey);
      sideKey = snap(leftward, sideKey);

      if (config.edgeSafety && mc.player.isOnGround() && drop(dirX / size, dirZ / size)) {
         flip(config);
         dirX = -dirX;
         dirZ = -dirZ;
         Move.releaseForward(2);
         return;
      }
      Move.strafe(forwardKey, sideKey, config.sprint);
      if (config.autoJump && mc.player.isOnGround() && distance < config.max + 1.0 && forwardKey >= 0) Move.jump();
   }

   private void flip(Config config) {
      side = -side;
      sideTicks = 0;
      if (config.sneakJuke) Move.sneak(0, 2);
   }

   /** The side that carries us away from where they are looking. */
   private int awayFromAim(LivingEntity target, double lx, double lz) {
      Vec3d look = target.getRotationVector();
      double toLeft = look.x * lx + look.z * lz;
      int wanted = Math.abs(toLeft) < 0.08 ? side : toLeft > 0.0 ? -1 : 1;
      if (wanted != side) sideTicks = 0;
      return wanted;
   }

   /** Hysteresis: a key is harder to start than to keep. */
   private static int snap(double value, int held) {
      if (held != 0 && Math.signum(value) == held && Math.abs(value) > 0.28) return held;
      return Math.abs(value) > 0.46 ? (int) Math.signum(value) : 0;
   }

   private static boolean drop(double x, double z) {
      BlockPos pos = BlockPos.ofFloored(mc.player.getX() + x * 0.9, mc.player.getY() - 0.5, mc.player.getZ() + z * 0.9);
      return mc.world.isAir(pos) && mc.world.isAir(pos.down()) && mc.world.isAir(pos.down(2));
   }
}

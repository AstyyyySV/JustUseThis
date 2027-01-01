package com.mathelord.eclipse.aim;

import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Predicate;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.MathHelper;
import net.minecraft.client.network.ClientPlayerEntity;

public final class BodyAimOffset {
   private final double horizontalRange;
   private final double verticalRange;
   private final double response;
   private final int minTicks;
   private final int maxTicks;
   private int entityId = Integer.MIN_VALUE;
   private int nextTick;
   private Vec3d current = Vec3d.ZERO;
   private Vec3d desired = Vec3d.ZERO;

   public BodyAimOffset(double horizontalRange, double verticalRange, double response, int minTicks, int maxTicks) {
      this.horizontalRange = Math.max(0.0, horizontalRange);
      this.verticalRange = Math.max(0.0, verticalRange);
      this.response = MathHelper.clamp(response, 0.0, 1.0);
      this.minTicks = Math.max(1, minTicks);
      this.maxTicks = Math.max(this.minTicks, maxTicks);
   }

   public Vec3d apply(ClientPlayerEntity player, Entity target, Vec3d targetPoint, Predicate<Vec3d> visiblePoint) {
      if (player != null && target != null && targetPoint != null) {
         this.update(player, target);
         this.current = this.current.lerp(this.desired, this.response);
         Vec3d offsetPoint = targetPoint.add(this.current);
         return visiblePoint != null && visiblePoint.test(offsetPoint) ? offsetPoint : targetPoint;
      } else {
         return targetPoint;
      }
   }

   public void reset() {
      this.entityId = Integer.MIN_VALUE;
      this.nextTick = 0;
      this.current = Vec3d.ZERO;
      this.desired = Vec3d.ZERO;
   }

   private void update(ClientPlayerEntity player, Entity target) {
      int tick = player.age;
      if (target.getId() != this.entityId) {
         this.entityId = target.getId();
         this.current = Vec3d.ZERO;
         this.desired = this.randomOffset(target);
         this.nextTick = tick + this.randomTicks();
      } else if (tick >= this.nextTick) {
         this.desired = this.randomOffset(target);
         this.nextTick = tick + this.randomTicks();
      }
   }

   private Vec3d randomOffset(Entity target) {
      double yaw = Math.toRadians(target.getYaw());
      Vec3d right = new Vec3d(Math.cos(yaw), 0.0, Math.sin(yaw));
      double scale = MathHelper.clamp(target.getWidth() / 0.6, 0.55, 1.35);
      double sideways = this.randomCentered(this.horizontalRange * scale);
      double vertical = this.randomCentered(this.verticalRange * MathHelper.clamp(target.getHeight() / 1.8, 0.6, 1.25));
      return right.multiply(sideways).add(0.0, vertical, 0.0);
   }

   private int randomTicks() {
      return ThreadLocalRandom.current().nextInt(this.minTicks, this.maxTicks + 1);
   }

   private double randomCentered(double range) {
      return ThreadLocalRandom.current().nextDouble(-range, range);
   }
}

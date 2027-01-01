package com.mathelord.eclipse.aim;

import meteordevelopment.meteorclient.MeteorClient;
import meteordevelopment.meteorclient.events.render.Render3DEvent;
import meteordevelopment.meteorclient.renderer.ShapeMode;
import meteordevelopment.meteorclient.utils.render.color.Color;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.MathHelper;

public final class AimIndicatorRenderer {
   private static final double INDICATOR_RANGE = 6.0;
   private static final Color CLIENT_COLOR = new Color(90, 180, 255, 190);
   private static final Color SERVER_COLOR = new Color(255, 80, 80, 220);
   private static final Color CONNECTOR_COLOR = new Color(255, 230, 110, 180);
   private static final Color TARGET_CORE_COLOR = new Color(255, 64, 112, 165);
   private static final Color TARGET_RING_COLOR = new Color(255, 92, 148, 235);
   private static final Color TARGET_TICK_COLOR = new Color(255, 230, 110, 220);
   private static final Color AIM_ARROW_COLOR = new Color(90, 180, 255, 230);
   private static final Color ARROW_BASE_COLOR = new Color(255, 255, 255, 185);
   private static final Color GAP_CURRENT_COLOR = new Color(90, 180, 255, 215);
   private static final Color GAP_TARGET_COLOR = new Color(255, 70, 105, 235);
   private static final Color GAP_CONNECTOR_COLOR = new Color(255, 230, 90, 210);
   private static final Color RADAR_RING_COLOR = new Color(120, 185, 255, 135);
   private static final Color RADAR_CROSS_COLOR = new Color(255, 255, 255, 90);
   private static final double ARROW_LENGTH = 1.45;
   private static final double ARROW_HEAD_LENGTH = 0.28;
   private static final double ARROW_HEAD_WIDTH = 0.16;
   private static final double RADAR_RADIUS = 1.05;
   private static final double FULL_CIRCLE = Math.PI * 2;
   private static final int RING_SEGMENTS = 40;

   private AimIndicatorRenderer() {
   }

   public static void renderClientAim(Render3DEvent event, AimAngles clientAngles, Vec3d targetPoint) {
      if (MeteorClient.mc.player != null && clientAngles != null && targetPoint != null) {
         Vec3d eye = MeteorClient.mc.player.getEyePos();
         Vec3d clientPoint = eye.add(clientAngles.direction().multiply(6.0));
         renderHolo(event, eye, clientPoint, targetPoint);
      }
   }

   public static void renderVelocityArrow(Render3DEvent event, AimAngles targetAngles, Vec3d movement, double boostStrength) {
      if (MeteorClient.mc.player != null && targetAngles != null) {
         Vec3d origin = MeteorClient.mc.player.getLerpedPos(1.0F).add(0.0, 0.12, 0.0);
         Vec3d horizontalMovement = new Vec3d(movement.x, 0.0, movement.z);
         double movementLength = horizontalMovement.length();
         if (movementLength > 1.0E-6) {
            Vec3d movementDirection = horizontalMovement.multiply(1.0 / movementLength);
            renderArrow(event, origin, movementDirection, 1.45, boostColor(boostStrength));
         }

         double yaw = Math.toRadians(targetAngles.yaw());
         Vec3d aimDirection = new Vec3d(-Math.sin(yaw), 0.0, Math.cos(yaw));
         renderArrow(event, origin.add(0.0, 0.08, 0.0), aimDirection, 1.1889999999999998, AIM_ARROW_COLOR);
         double core = 0.035;
         event.renderer
            .box(
               new Box(origin.add(-core, -core, -core), origin.add(core, core, core)),
               ARROW_BASE_COLOR,
               ARROW_BASE_COLOR,
               ShapeMode.Both,
               0
            );
      }
   }

   public static void renderAimGap(Render3DEvent event, AimAngles appliedAngles, AimAngles targetAngles, Vec3d targetPoint) {
      if (MeteorClient.mc.player != null && appliedAngles != null && targetAngles != null) {
         Vec3d eye = MeteorClient.mc.player.getEyePos();
         Vec3d appliedPoint = eye.add(appliedAngles.direction().multiply(6.0));
         Vec3d desiredPoint = eye.add(targetAngles.direction().multiply(6.0));
         event.renderer
            .line(eye.x, eye.y, eye.z, appliedPoint.x, appliedPoint.y, appliedPoint.z, GAP_CURRENT_COLOR);
         event.renderer
            .line(eye.x, eye.y, eye.z, desiredPoint.x, desiredPoint.y, desiredPoint.z, GAP_TARGET_COLOR);
         event.renderer
            .line(
               appliedPoint.x,
               appliedPoint.y,
               appliedPoint.z,
               desiredPoint.x,
               desiredPoint.y,
               desiredPoint.z,
               GAP_CONNECTOR_COLOR
            );
         if (targetPoint != null) {
            event.renderer
               .line(
                  desiredPoint.x,
                  desiredPoint.y,
                  desiredPoint.z,
                  targetPoint.x,
                  targetPoint.y,
                  targetPoint.z,
                  CONNECTOR_COLOR
               );
            renderTargetPulse(event, targetPoint, MathHelper.clamp(appliedPoint.distanceTo(desiredPoint) / 2.4, 0.0, 1.0));
         }
      }
   }

   public static void renderTargetPulse(Render3DEvent event, Vec3d targetPoint, double strength) {
      if (targetPoint != null) {
         double pulse = (Math.sin(System.currentTimeMillis() * 0.008) + 1.0) * 0.5;
         double boost = MathHelper.clamp(strength, 0.0, 1.0);
         Color color = boostColor(boost);
         Color soft = new Color(color);
         soft.a = (int)Math.round(120.0 + boost * 90.0);
         double core = 0.045 + boost * 0.035;
         event.renderer
            .box(new Box(targetPoint.add(-core, -core, -core), targetPoint.add(core, core, core)), soft, color, ShapeMode.Both, 0);
         Vec3d right = new Vec3d(1.0, 0.0, 0.0);
         Vec3d forward = new Vec3d(0.0, 0.0, 1.0);
         renderRing(event, targetPoint, right, forward, 0.22 + pulse * 0.09 + boost * 0.16, color);
         renderRing(event, targetPoint.add(0.0, 0.03, 0.0), right, forward, 0.42 + pulse * 0.13 + boost * 0.24, soft);
      }
   }

   public static void renderOrbitRadar(Render3DEvent event, AimAngles targetAngles, Vec3d movement, double boostStrength) {
      if (MeteorClient.mc.player != null && targetAngles != null) {
         Vec3d center = MeteorClient.mc.player.getLerpedPos(1.0F).add(0.0, 0.08, 0.0);
         Vec3d right = new Vec3d(1.0, 0.0, 0.0);
         Vec3d forward = new Vec3d(0.0, 0.0, 1.0);
         renderRing(event, center, right, forward, 1.05, RADAR_RING_COLOR);
         event.renderer
            .line(
               center.x - 1.05,
               center.y,
               center.z,
               center.x + 1.05,
               center.y,
               center.z,
               RADAR_CROSS_COLOR
            );
         event.renderer
            .line(
               center.x,
               center.y,
               center.z - 1.05,
               center.x,
               center.y,
               center.z + 1.05,
               RADAR_CROSS_COLOR
            );
         double yaw = Math.toRadians(targetAngles.yaw());
         Vec3d aimDirection = new Vec3d(-Math.sin(yaw), 0.0, Math.cos(yaw));
         renderArrow(event, center.add(0.0, 0.05, 0.0), aimDirection, 0.861, AIM_ARROW_COLOR);
         Vec3d horizontalMovement = new Vec3d(movement.x, 0.0, movement.z);
         double movementLength = horizontalMovement.length();
         if (movementLength > 1.0E-6) {
            renderArrow(
               event, center.add(0.0, 0.1, 0.0), horizontalMovement.multiply(1.0 / movementLength), 0.9974999999999999, boostColor(boostStrength)
            );
         }
      }
   }

   private static void renderHolo(Render3DEvent event, Vec3d eye, Vec3d clientPoint, Vec3d targetPoint) {
      event.renderer.line(eye.x, eye.y, eye.z, clientPoint.x, clientPoint.y, clientPoint.z, CLIENT_COLOR);
      event.renderer.line(eye.x, eye.y, eye.z, targetPoint.x, targetPoint.y, targetPoint.z, SERVER_COLOR);
      event.renderer
         .line(
            clientPoint.x,
            clientPoint.y,
            clientPoint.z,
            targetPoint.x,
            targetPoint.y,
            targetPoint.z,
            CONNECTOR_COLOR
         );
      double core = 0.055;
      event.renderer
         .box(
            new Box(targetPoint.add(-core, -core, -core), targetPoint.add(core, core, core)),
            TARGET_CORE_COLOR,
            TARGET_RING_COLOR,
            ShapeMode.Both,
            0
         );
      Vec3d normal = targetPoint.subtract(eye);
      normal = normal.lengthSquared() < 1.0E-6 ? new Vec3d(0.0, 1.0, 0.0) : normal.normalize();
      Vec3d upReference = Math.abs(normal.dotProduct(new Vec3d(0.0, 1.0, 0.0))) > 0.92 ? new Vec3d(1.0, 0.0, 0.0) : new Vec3d(0.0, 1.0, 0.0);
      Vec3d right = normal.crossProduct(upReference).normalize();
      Vec3d up = right.crossProduct(normal).normalize();
      renderRing(event, targetPoint, right, up, 0.34, TARGET_RING_COLOR);
      renderRing(event, targetPoint, right, up, 0.2, CONNECTOR_COLOR);
      renderTicks(event, targetPoint, right, up, 0.42);
   }

   private static void renderRing(Render3DEvent event, Vec3d center, Vec3d right, Vec3d up, double radius, Color color) {
      Vec3d previous = pointOnRing(center, right, up, radius, 0.0);

      for (int i = 1; i <= 40; i++) {
         double angle = (Math.PI * 2) * i / 40.0;
         Vec3d next = pointOnRing(center, right, up, radius, angle);
         event.renderer.line(previous.x, previous.y, previous.z, next.x, next.y, next.z, color);
         previous = next;
      }
   }

   private static void renderTicks(Render3DEvent event, Vec3d center, Vec3d right, Vec3d up, double radius) {
      for (int i = 0; i < 4; i++) {
         double angle = (Math.PI * 2) * i / 4.0;
         Vec3d inner = pointOnRing(center, right, up, radius - 0.08, angle);
         Vec3d outer = pointOnRing(center, right, up, radius, angle);
         event.renderer.line(inner.x, inner.y, inner.z, outer.x, outer.y, outer.z, TARGET_TICK_COLOR);
      }
   }

   private static Vec3d pointOnRing(Vec3d center, Vec3d right, Vec3d up, double radius, double angle) {
      double x = Math.cos(angle) * radius;
      double y = Math.sin(angle) * radius;
      return center.add(right.multiply(x)).add(up.multiply(y));
   }

   private static void renderArrow(Render3DEvent event, Vec3d origin, Vec3d direction, double length, Color color) {
      Vec3d end = origin.add(direction.multiply(length));
      event.renderer.line(origin.x, origin.y, origin.z, end.x, end.y, end.z, color);
      Vec3d back = direction.multiply(-0.28);
      Vec3d side = new Vec3d(-direction.z, 0.0, direction.x).multiply(0.16);
      Vec3d left = end.add(back).add(side);
      Vec3d right = end.add(back).subtract(side);
      event.renderer.line(end.x, end.y, end.z, left.x, left.y, left.z, color);
      event.renderer.line(end.x, end.y, end.z, right.x, right.y, right.z, color);
   }

   private static Color boostColor(double boostStrength) {
      double t = MathHelper.clamp(boostStrength, 0.0, 1.0);
      if (t < 0.5) {
         double local = t / 0.5;
         return blend(new Color(80, 240, 150, 230), new Color(255, 230, 85, 235), local);
      } else {
         return blend(new Color(255, 230, 85, 235), new Color(255, 75, 75, 245), (t - 0.5) / 0.5);
      }
   }

   private static Color blend(Color from, Color to, double progress) {
      double t = MathHelper.clamp(progress, 0.0, 1.0);
      return new Color(
         (int)Math.round(from.r + (to.r - from.r) * t),
         (int)Math.round(from.g + (to.g - from.g) * t),
         (int)Math.round(from.b + (to.b - from.b) * t),
         (int)Math.round(from.a + (to.a - from.a) * t)
      );
   }
}

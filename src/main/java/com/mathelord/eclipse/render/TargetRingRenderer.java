package com.mathelord.eclipse.render;

import com.mathelord.eclipse.gui.EclipseManager;
import com.mathelord.eclipse.modules.SilentAura;
import com.mathelord.eclipse.modules.TheDestroyer;
import meteordevelopment.meteorclient.MeteorClient;
import meteordevelopment.meteorclient.events.render.Render3DEvent;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.systems.modules.Modules;
import meteordevelopment.meteorclient.utils.render.color.Color;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.MathHelper;

public final class TargetRingRenderer {
   private static final TargetRingRenderer INSTANCE = new TargetRingRenderer();
   private static final double TWO_PI = Math.PI * 2;
   private static final int SEGMENTS = 96;
   private static final double RADIUS_PADDING = 0.28;
   private static final double FEET_OFFSET = 0.02;
   private static final double HEIGHT_SCALE = 0.6;
   private static final double WALL_TOP_ALPHA = 0.0;
   private static final int FLOOR_BANDS = 5;
   private static final int FLOOR_ALPHA = 92;
   private static final double RADIUS_RESPONSE = 11.0;
   private static final double HEIGHT_RESPONSE = 11.0;
   private static final double MIN_FRAME_TIME = 0.004166666666666667;
   private static final double MAX_FRAME_TIME = 0.05;
   private static final double HUE_SPEED = 0.16;
   private static final double HUE_SPREAD = 1.0;
   private static final float SATURATION = 0.85F;
   private static final float BRIGHTNESS = 1.0F;
   private static final int BASE_ALPHA = 205;
   private Entity currentTarget;
   private boolean hasCenter;
   private double centerX;
   private double centerY;
   private double centerZ;
   private double renderedRadius;
   private double renderedHeight;
   private double hue;

   private TargetRingRenderer() {
   }

   public static TargetRingRenderer get() {
      return INSTANCE;
   }

   public boolean isShowing() {
      return this.hasCenter;
   }

   @EventHandler
   private void onRender(Render3DEvent event) {
      if (MeteorClient.mc.player != null && MeteorClient.mc.world != null && EclipseManager.ringEnabled()) {
         double dt = MathHelper.clamp(event.frameTime, 0.004166666666666667, 0.05);
         this.hue = (this.hue + 0.16 * dt) % 1.0;
         Entity target = this.resolveTarget();
         if (target == null) {
            this.reset();
         } else {
            Vec3d pos = target.getLerpedPos(event.tickDelta);
            double feetY = pos.y + 0.02;
            double targetRadius = target.getWidth() * 0.5 + 0.28;
            double targetHeight = target.getHeight() * 0.6;
            this.centerX = pos.x;
            this.centerY = feetY;
            this.centerZ = pos.z;
            if (target == this.currentTarget && this.hasCenter) {
               this.renderedRadius = this.renderedRadius + (targetRadius - this.renderedRadius) * smoothing(11.0, dt);
               this.renderedHeight = this.renderedHeight + (targetHeight - this.renderedHeight) * smoothing(11.0, dt);
            } else {
               this.currentTarget = target;
               this.renderedRadius = targetRadius;
               this.renderedHeight = targetHeight;
               this.hasCenter = true;
            }

            this.renderRing(event);
         }
      } else {
         this.reset();
      }
   }

   private void renderRing(Render3DEvent event) {
      double radius = this.renderedRadius;
      if (!(radius <= 0.05)) {
         int topAlpha = (int)Math.round(205.0 * MathHelper.clamp(0.0, 0.0, 1.0));
         double bottomY = this.centerY;
         double topY = this.centerY + Math.max(0.1, this.renderedHeight);
         if (EclipseManager.ringFloor()) {
            this.renderFloor(event, radius, bottomY);
         }

         if (EclipseManager.ringWall()) {
            double prevX = this.centerX + radius;
            double prevZ = this.centerZ;
            Color prevBottom = this.colorAt(0.0, 205);
            Color prevTop = this.colorAt(0.0, topAlpha);

            for (int i = 1; i <= 96; i++) {
               double t = i / 96.0;
               double angle = (Math.PI * 2) * t;
               double x = this.centerX + Math.cos(angle) * radius;
               double z = this.centerZ + Math.sin(angle) * radius;
               Color bottom = this.colorAt(t, 205);
               Color top = this.colorAt(t, topAlpha);
               event.renderer.quad(prevX, bottomY, prevZ, prevX, topY, prevZ, x, topY, z, x, bottomY, z, prevTop, top, bottom, prevBottom);
               event.renderer.line(prevX, bottomY, prevZ, x, bottomY, z, prevBottom, bottom);
               prevX = x;
               prevZ = z;
               prevBottom = bottom;
               prevTop = top;
            }
         }
      }
   }

   private void renderFloor(Render3DEvent event, double radius, double y) {
      for (int band = 0; band < 5; band++) {
         double innerT = band / 5.0;
         double outerT = (band + 1) / 5.0;
         double innerRadius = radius * innerT;
         double outerRadius = radius * outerT;
         double prevAngle = 0.0;
         double prevInnerX = this.centerX + Math.cos(prevAngle) * innerRadius;
         double prevInnerZ = this.centerZ + Math.sin(prevAngle) * innerRadius;
         double prevOuterX = this.centerX + Math.cos(prevAngle) * outerRadius;
         double prevOuterZ = this.centerZ + Math.sin(prevAngle) * outerRadius;
         Color prevInner = this.colorAt(0.0, 92);
         Color prevOuter = this.colorAt(0.0, 92);

         for (int i = 1; i <= 96; i++) {
            double t = i / 96.0;
            double angle = (Math.PI * 2) * t;
            double innerX = this.centerX + Math.cos(angle) * innerRadius;
            double innerZ = this.centerZ + Math.sin(angle) * innerRadius;
            double outerX = this.centerX + Math.cos(angle) * outerRadius;
            double outerZ = this.centerZ + Math.sin(angle) * outerRadius;
            Color inner = this.colorAt(t, 92);
            Color outer = this.colorAt(t, 92);
            event.renderer.quad(prevInnerX, y, prevInnerZ, prevOuterX, y, prevOuterZ, outerX, y, outerZ, innerX, y, innerZ, prevOuter, outer, inner, prevInner);
            prevInnerX = innerX;
            prevInnerZ = innerZ;
            prevOuterX = outerX;
            prevOuterZ = outerZ;
            prevInner = inner;
            prevOuter = outer;
         }
      }
   }

   private Color colorAt(double t, int alpha) {
      if (!EclipseManager.ringRainbow()) {
         return EclipseManager.ringColorPreset().colorAt(t, alpha);
      } else {
         double h = (this.hue + 1.0 * t) % 1.0;
         Color color = Color.fromHsv(h * 360.0, 0.85F, 1.0);
         color.a = MathHelper.clamp(alpha, 0, 255);
         return color;
      }
   }

   private Entity resolveTarget() {
      TheDestroyer destroyer = (TheDestroyer)Modules.get().get(TheDestroyer.class);
      if (this.active(destroyer)) {
         Entity t = destroyer.getCurrentLivingTarget();
         if (this.valid(t)) {
            return t;
         }
      }

      SilentAura silentAura = (SilentAura)Modules.get().get(SilentAura.class);
      if (this.active(silentAura)) {
         Entity t = silentAura.getCurrentAimTarget();
         if (this.valid(t)) {
            return t;
         }
      }

      return null;
   }

   private boolean active(Module module) {
      return module != null && module.isActive();
   }

   private boolean valid(Entity entity) {
      return entity != null && entity != MeteorClient.mc.player && !entity.isRemoved()
         ? !(entity instanceof LivingEntity living && !living.isAlive())
         : false;
   }

   private static double smoothing(double response, double dt) {
      return 1.0 - Math.exp(-response * dt);
   }

   private void reset() {
      this.currentTarget = null;
      this.hasCenter = false;
   }
}

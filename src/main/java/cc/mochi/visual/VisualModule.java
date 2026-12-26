package cc.mochi.visual;

import cc.mochi.Module;
import cc.mochi.ModuleCategory;
import cc.mochi.Render3D;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.util.math.Vec3d;

/** Base for the small visual modules. */
abstract class VisualModule extends Module {
   VisualModule(String name, String description) {
      super(name, description, ModuleCategory.RENDER);
   }

   /** True for your own sword hit that can actually damage the target (not during its hurt flash). */
   static boolean swordHit(Entity target) {
      return mc.player != null && target instanceof LivingEntity living && living.hurtTime == 0
            && mc.player.getMainHandStack().isIn(ItemTags.SWORDS);
   }

   static boolean critical() {
      return !mc.player.isOnGround() && mc.player.fallDistance > 0.0 && !mc.player.isClimbing() && !mc.player.isTouchingWater()
            && !mc.player.isSprinting() && mc.player.getAttackCooldownProgress(0.5F) > 0.9F;
   }

   static int argb(int alpha, int rgb) {
      return alpha << 24 | rgb & 0xFFFFFF;
   }

   static void line(Vec3d from, Vec3d to, float width, int color, boolean throughWalls) {
      Render3D.updateState9(from.x, from.y, from.z, to.x, to.y, to.z, Render3D.computeFloat(width), color, throughWalls);
   }

   static void circle(Vec3d center, double radius, float width, int color) {
      Vec3d previous = center.add(radius, 0.0, 0.0);
      for (int i = 1; i <= 36; i++) {
         double angle = i * Math.PI / 18.0;
         Vec3d next = center.add(Math.cos(angle) * radius, 0.0, Math.sin(angle) * radius);
         line(previous, next, width, color, false);
         previous = next;
      }
   }
}

package cc.mochi.visual;

import cc.mochi.BooleanSetting;
import cc.mochi.ColorSetting;
import cc.mochi.DoubleSetting;
import cc.mochi.combat.Access;
import cc.mochi.event.impl.render.Render3DEvent;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

/** Lines and hitboxes for players and mobs, where the combat modules are allowed. */
public final class TracersModule extends VisualModule {
   private final ColorSetting color = new ColorSetting("Color", 0xFF7A45);
   private final DoubleSetting range = new DoubleSetting("Range", 8.0, 128.0, 48.0, 4.0);
   private final BooleanSetting lines = new BooleanSetting("Lines", true);
   private final BooleanSetting hitboxes = new BooleanSetting("Hitboxes", true);
   private final BooleanSetting mobs = new BooleanSetting("Mobs", true);

   public TracersModule() {
      super("Tracers", "Lines and hitboxes to targets (singleplayer / your server).");
      addSettings(color, range, lines, hitboxes, mobs);
   }

   @EventHandler
   private void onRender(Render3DEvent event) {
      if (mc.player == null || mc.world == null || !Access.allowed()) return;
      float delta = event.getTickDelta();
      Vec3d start = mc.player.getCameraPosVec(delta).add(mc.player.getRotationVec(delta));
      for (Entity entity : mc.world.getEntities()) {
         if (entity == mc.player || !(entity instanceof LivingEntity) || mc.player.distanceTo(entity) > range.getValue()) continue;
         if (!(entity instanceof PlayerEntity || mobs.isOn() && entity instanceof MobEntity)) continue;
         Vec3d position = entity.getLerpedPos(delta);
         if (lines.isOn()) line(start, position.add(0.0, entity.getHeight() / 2.0, 0.0), 1.5F, argb(200, color.getRgb()), true);
         if (hitboxes.isOn()) {
            Box box = entity.getBoundingBox().offset(position.subtract(entity.getEntityPos()));
            cc.mochi.Render3D.updateStateForBox(box, cc.mochi.Render3D.computeFloat(1.5F), argb(255, color.getRgb()), true);
         }
      }
   }
}

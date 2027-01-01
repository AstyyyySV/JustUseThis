package com.mathelord.eclipse.modules;

import com.mathelord.eclipse.combat.Access;
import com.mathelord.eclipse.EclipseAddon;
import java.lang.reflect.Method;
import meteordevelopment.meteorclient.events.entity.player.PlayerMoveEvent;
import meteordevelopment.meteorclient.mixininterface.IVec3d;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.settings.DoubleSetting.Builder;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.utils.entity.SortPriority;
import meteordevelopment.meteorclient.utils.entity.TargetUtils;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.entity.MovementType;
import net.minecraft.entity.player.PlayerEntity;

public class TargetStrafe extends Module {
   private final SettingGroup sgGeneral = this.settings.getDefaultGroup();
   private final Setting<Double> range = this.sgGeneral
      .add(
         ((Builder)((Builder)new Builder().name("range")).description("Maximum distance for acquiring a target to circle."))
            .defaultValue(5.0)
            .range(2.0, 12.0)
            .sliderRange(2.0, 10.0)
            .build()
      );
   private final Setting<Double> radius = this.sgGeneral
      .add(
         ((Builder)((Builder)new Builder().name("radius")).description("Distance to keep from the target while circling."))
            .defaultValue(2.5)
            .range(1.0, 6.0)
            .sliderRange(1.0, 5.0)
            .build()
      );
   private final Setting<Double> speed = this.sgGeneral
      .add(
         ((Builder)((Builder)new Builder().name("speed")).description("Horizontal speed of the orbit."))
            .defaultValue(0.45)
            .range(0.1, 1.0)
            .sliderRange(0.2, 0.8)
            .build()
      );
   private final Setting<TargetStrafe.Direction> direction = this.sgGeneral
      .add(
         ((meteordevelopment.meteorclient.settings.EnumSetting.Builder)((meteordevelopment.meteorclient.settings.EnumSetting.Builder)((meteordevelopment.meteorclient.settings.EnumSetting.Builder)new meteordevelopment.meteorclient.settings.EnumSetting.Builder()
                     .name("direction"))
                  .description("Which way to circle the target."))
               .defaultValue(TargetStrafe.Direction.Right))
            .build()
      );
   private PlayerEntity target;
   private Method setXZSetter;

   public TargetStrafe() {
      super(EclipseAddon.ECLIPSE_CATEGORY, "target-strafe", "Circles a nearby enemy at high speed.", new String[]{"strafe"});
   }

   public void onDeactivate() {
      this.target = null;
   }

   @EventHandler
   private void onMove(PlayerMoveEvent event) {
      if (!Access.allowed()) { return; }
      if (this.mc.player != null && this.mc.world != null) {
         if (event.type == MovementType.SELF && event.movement instanceof IVec3d movement) {
            this.target = TargetUtils.getPlayerTarget((Double)this.range.get(), SortPriority.LowestDistance);
            if (this.target != null && !TargetUtils.isBadTarget(this.target, (Double)this.range.get())) {
               double dx = this.mc.player.getX() - this.target.getX();
               double dz = this.mc.player.getZ() - this.target.getZ();
               double distance = Math.sqrt(dx * dx + dz * dz);
               if (!(distance < 1.0E-4)) {
                  double outX = dx / distance;
                  double outZ = dz / distance;
                  double sign = this.direction.get() == TargetStrafe.Direction.Right ? 1.0 : -1.0;
                  double tangentX = -outZ * sign;
                  double tangentZ = outX * sign;
                  double radial = distance - (Double)this.radius.get();
                  double moveX = tangentX - outX * radial;
                  double moveZ = tangentZ - outZ * radial;
                  double length = Math.sqrt(moveX * moveX + moveZ * moveZ);
                  if (!(length < 1.0E-4)) {
                     double velX = moveX / length * (Double)this.speed.get();
                     double velZ = moveZ / length * (Double)this.speed.get();
                     this.setHorizontalMovement(movement, velX, velZ);
                  }
               }
            } else {
               this.target = null;
            }
         }
      }
   }

   private void setHorizontalMovement(IVec3d movement, double x, double z) {
      if (this.setXZSetter == null) {
         for (String name : new String[]{"meteor$setXZ", "setXZ"}) {
            try {
               this.setXZSetter = movement.getClass().getMethod(name, double.class, double.class);
               this.setXZSetter.setAccessible(true);
               break;
            } catch (NoSuchMethodException var12) {
            }
         }
      }

      if (this.setXZSetter != null) {
         try {
            this.setXZSetter.invoke(movement, x, z);
         } catch (ReflectiveOperationException var11) {
         }
      }
   }

   public static enum Direction {
      Left,
      Right;
   }
}

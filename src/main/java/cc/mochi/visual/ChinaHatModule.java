package cc.mochi.visual;

import cc.mochi.ColorSetting;
import cc.mochi.DoubleSetting;
import cc.mochi.event.impl.render.Render3DEvent;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.util.math.Vec3d;

/** A cone hat, seen in third person. */
public final class ChinaHatModule extends VisualModule {
   private final ColorSetting color = new ColorSetting("Color", 0xC86CFF);
   private final DoubleSetting radius = new DoubleSetting("Radius", 0.3, 1.2, 0.6, 0.05);
   private final DoubleSetting height = new DoubleSetting("Height", 0.1, 0.8, 0.3, 0.05);

   public ChinaHatModule() {
      super("China Hat", "A cone hat (third person).");
      addSettings(color, radius, height);
   }

   @EventHandler
   private void onRender(Render3DEvent event) {
      if (mc.player == null || mc.options.getPerspective().isFirstPerson()) return;
      Vec3d head = mc.player.getLerpedPos(event.getTickDelta()).add(0.0, mc.player.getHeight() + 0.05, 0.0);
      Vec3d tip = head.add(0.0, height.getValue(), 0.0);
      Vec3d previous = head.add(radius.getValue(), 0.0, 0.0);
      for (int i = 1; i <= 40; i++) {
         double angle = i * Math.PI / 20.0;
         Vec3d next = head.add(Math.cos(angle) * radius.getValue(), 0.0, Math.sin(angle) * radius.getValue());
         line(previous, next, 2.5F, argb(255, color.getRgb()), false);
         line(next, tip, 1.5F, argb(150, color.getRgb()), false);
         previous = next;
      }
   }
}

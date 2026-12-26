package cc.mochi.visual;

import cc.mochi.ColorSetting;
import cc.mochi.DoubleSetting;
import cc.mochi.event.impl.render.Render2DEvent;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.registry.tag.ItemTags;

/** A thin sword charge bar under the crosshair that flashes when the hit is full. */
public final class CooldownBarModule extends VisualModule {
   private final ColorSetting color = new ColorSetting("Color", 0x8B6CFF);
   private final ColorSetting readyColor = new ColorSetting("Ready Color", 0x5CFFB0);
   private final DoubleSetting width = new DoubleSetting("Width", 10.0, 80.0, 28.0, 2.0);
   private final DoubleSetting offset = new DoubleSetting("Offset Y", 6.0, 60.0, 11.0, 1.0);
   private float shown = 1.0F;
   private long readySince;

   public CooldownBarModule() {
      super("Sword Cooldown", "Sword charge bar under the crosshair.");
      addSettings(color, readyColor, width, offset);
   }

   @EventHandler
   private void onRender(Render2DEvent event) {
      if (mc.player == null || mc.options.hudHidden || mc.currentScreen != null
            || !mc.player.getMainHandStack().isIn(ItemTags.SWORDS)) return;
      float charge = mc.player.getAttackCooldownProgress(0.0F);
      shown = charge < shown ? charge : shown + (charge - shown) * 0.4F;
      boolean ready = charge >= 1.0F;
      long now = System.currentTimeMillis();
      if (!ready) readySince = 0L;
      else if (readySince == 0L) readySince = now;
      int alpha = ready ? (int) Math.max(90, 255 - (now - readySince) / 3) : 255;
      DrawContext context = event.getContext();
      int half = width.intValue() / 2;
      int x = mc.getWindow().getScaledWidth() / 2, y = mc.getWindow().getScaledHeight() / 2 + offset.intValue();
      context.fill(x - half - 1, y - 1, x + half + 1, y + 3, argb(alpha / 2, 0x0E0F17));
      int fill = Math.round(half * Math.min(1.0F, shown));
      context.fill(x - fill, y, x + fill, y + 2, argb(alpha, ready ? readyColor.getRgb() : color.getRgb()));
   }
}

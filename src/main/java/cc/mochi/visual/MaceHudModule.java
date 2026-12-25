package cc.mochi.visual;

import cc.mochi.BooleanSetting;
import cc.mochi.ColorSetting;
import cc.mochi.DoubleSetting;
import cc.mochi.AutoMaceModule;
import cc.mochi.MochiClient;
import cc.mochi.event.impl.render.Render2DEvent;
import dev.koth.combat.Inv;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.enchantment.Enchantments;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;

/** A small card under the crosshair: fall height, estimated smash damage and what Auto Mace is doing. */
public final class MaceHudModule extends VisualModule {
   private final ColorSetting color = new ColorSetting("Color", 0x8B6CFF);
   private final DoubleSetting scale = new DoubleSetting("Scale", 0.4, 1.5, 0.7, 0.05);
   private final DoubleSetting offset = new DoubleSetting("Offset Y", 8.0, 120.0, 16.0, 1.0);
   private final DoubleSetting fullAt = new DoubleSetting("Bar Full At (blocks)", 5.0, 80.0, 25.0, 1.0);
   private final BooleanSetting onlyFalling = new BooleanSetting("Only While Falling", true);
   private final BooleanSetting status = new BooleanSetting("Auto Mace Status", true);
   private float shown;

   public MaceHudModule() {
      super("Mace HUD", "Compact smash damage preview.");
      addSettings(color, scale, offset, fullAt, onlyFalling, status);
   }

   @EventHandler
   private void onRender(Render2DEvent event) {
      if (mc.player == null || mc.options.hudHidden || mc.currentScreen != null) return;
      ItemStack mace = null;
      for (int slot = 0; slot < 9 && mace == null; slot++) {
         ItemStack stack = mc.player.getInventory().getStack(slot);
         if (stack.isOf(Items.MACE)) mace = stack;
      }
      String state = null;
      for (Object module : MochiClient.INSTANCE.getModuleManager().getModules()) {
         if (status.isOn() && module instanceof AutoMaceModule auto && auto.isEnabled() && !auto.status().isEmpty()) state = auto.status();
      }
      double fall = mc.player.isOnGround() ? 0.0 : mc.player.fallDistance;
      boolean falling = mace != null && fall >= 0.5;
      if (onlyFalling.isOn() && !falling && state == null) return;
      boolean ready = mace != null && fall > 1.5;
      // Vanilla smash bonus: 4 per block up to 3, then 2 up to 8, then 1. Density adds 0.5 per level per block.
      double damage = 0.0;
      if (ready) {
         damage = 6 + (fall <= 3 ? 4 * fall : fall <= 8 ? 12 + 2 * (fall - 3) : 22 + (fall - 8))
               + 0.5 * Inv.level(mace, Enchantments.DENSITY) * fall;
      }
      shown += (float) ((Math.min(1.0, fall / fullAt.getValue()) - shown) * 0.25);

      DrawContext context = event.getContext();
      float size = scale.floatValue();
      context.getMatrices().pushMatrix();
      context.getMatrices().translate(mc.getWindow().getScaledWidth() / 2.0F, mc.getWindow().getScaledHeight() / 2.0F + offset.floatValue());
      context.getMatrices().scale(size, size);
      int accent = color.getRgb() & 0xFFFFFF;
      int top = 0;
      if (!onlyFalling.isOn() || falling) {
         String height = String.format(java.util.Locale.ROOT, "%.1f blocks", fall);
         String hit = ready ? String.format(java.util.Locale.ROOT, "%.0f dmg", damage) : "--";
         card(context, -48, 0, 96, 22);
         context.drawText(mc.textRenderer, height, -43, 5, 0xFFB9BDD1, false);
         context.drawText(mc.textRenderer, hit, 43 - mc.textRenderer.getWidth(hit), 5, ready ? 0xFFFFFFFF : 0xFF6F748D, true);
         context.fill(-43, 16, 43, 18, 0xFF2A2D3D);
         int fill = (int) (86 * shown);
         for (int i = 0; i < fill; i += 2) {
            context.fill(-43 + i, 16, -43 + Math.min(fill, i + 2), 18, argb(255, blend(accent, 0x4FC3FF, i / 86.0F)));
         }
         top = 25;
      }
      if (state != null) {
         int half = mc.textRenderer.getWidth(state) / 2 + 5;
         card(context, -half, top, half * 2, 13);
         context.drawText(mc.textRenderer, state, -half + 5, top + 3, state.equals("Ready") ? argb(255, accent) : 0xFF9A9FB5, false);
      }
      context.getMatrices().popMatrix();
   }

   private static void card(DrawContext context, int x, int y, int width, int height) {
      context.fill(x + 2, y, x + width - 2, y + 1, 0xC00E0F17);
      context.fill(x + 1, y + 1, x + width - 1, y + 2, 0xC00E0F17);
      context.fill(x, y + 2, x + width, y + height - 2, 0xC00E0F17);
      context.fill(x + 1, y + height - 2, x + width - 1, y + height - 1, 0xC00E0F17);
      context.fill(x + 2, y + height - 1, x + width - 2, y + height, 0xC00E0F17);
   }

   private static int blend(int from, int to, float part) {
      int result = 0;
      for (int shift = 0; shift <= 16; shift += 8) {
         int a = from >> shift & 255, b = to >> shift & 255;
         result |= (int) (a + (b - a) * part) << shift;
      }
      return result;
   }
}

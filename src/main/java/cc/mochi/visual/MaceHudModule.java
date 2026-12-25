package cc.mochi.visual;

import cc.mochi.BooleanSetting;
import cc.mochi.ColorSetting;
import cc.mochi.DoubleSetting;
import cc.mochi.event.impl.render.Render2DEvent;
import dev.koth.combat.Inv;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.enchantment.Enchantments;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;

/** Fall distance and estimated smash damage under the crosshair. */
public final class MaceHudModule extends VisualModule {
   private final ColorSetting color = new ColorSetting("Color", 0x8B6CFF);
   private final DoubleSetting offset = new DoubleSetting("Offset Y", 10.0, 120.0, 22.0, 1.0);
   private final DoubleSetting fullAt = new DoubleSetting("Bar Full At (blocks)", 5.0, 80.0, 25.0, 1.0);
   private final BooleanSetting onlyFalling = new BooleanSetting("Only While Falling", true);
   private final BooleanSetting damage = new BooleanSetting("Show Damage", true);

   public MaceHudModule() {
      super("Mace HUD", "Smash charge and damage under the crosshair.");
      addSettings(color, offset, fullAt, onlyFalling, damage);
   }

   @EventHandler
   private void onRender(Render2DEvent event) {
      if (mc.player == null || mc.options.hudHidden) return;
      ItemStack mace = null;
      for (int slot = 0; slot < 9 && mace == null; slot++) {
         ItemStack stack = mc.player.getInventory().getStack(slot);
         if (stack.isOf(Items.MACE)) mace = stack;
      }
      double fall = mc.player.isOnGround() ? 0.0 : mc.player.fallDistance;
      if (mace == null || onlyFalling.isOn() && fall < 0.5) return;
      DrawContext context = event.getContext();
      int cx = mc.getWindow().getScaledWidth() / 2, y = mc.getWindow().getScaledHeight() / 2 + offset.intValue();
      boolean ready = fall > 1.5;
      int fill = (int) (60 * Math.min(1.0, fall / fullAt.getValue()));
      int main = ready ? argb(255, color.getRgb()) : 0xFF6F748D;
      context.fill(cx - 31, y - 1, cx + 31, y + 4, 0xB0101118);
      context.fill(cx - 30, y, cx - 30 + fill, y + 3, main);
      String text = String.format(java.util.Locale.ROOT, "%.1f blocos", fall);
      if (damage.isOn() && ready) {
         // Vanilla smash bonus: 4 per block up to 3, then 2 up to 8, then 1. Density adds 0.5 per level per block.
         double bonus = fall <= 3 ? 4 * fall : fall <= 8 ? 12 + 2 * (fall - 3) : 22 + (fall - 8);
         bonus += 0.5 * Inv.level(mace, Enchantments.DENSITY) * fall;
         text += String.format(java.util.Locale.ROOT, "  ~%.0f dano", 6 + bonus);
      }
      context.drawText(mc.textRenderer, text, cx - mc.textRenderer.getWidth(text) / 2, y + 7, ready ? 0xFFFFFFFF : 0xFF9A9FB5, true);
   }
}

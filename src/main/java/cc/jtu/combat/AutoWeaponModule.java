package cc.jtu.combat;

import cc.jtu.BooleanSetting;
import cc.jtu.ChoiceSetting;
import cc.jtu.Module;
import cc.jtu.ModuleCategory;
import cc.jtu.event.impl.player.TickEvent;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.AxeItem;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.util.hit.EntityHitResult;

/** Switches to your sword or axe when you attack something. */
public final class AutoWeaponModule extends Module {
   private final ChoiceSetting prefer = new ChoiceSetting("Prefer", "Smart", "Smart", "Sword", "Axe");
   private final BooleanSetting keepWeapon = new BooleanSetting("Keep Current Weapon", true);

   public AutoWeaponModule() {
      super("Auto Weapon", "Picks a weapon when you attack.", ModuleCategory.COMBAT);
      addSettings(prefer, keepWeapon);
   }

   @EventHandler
   private void onTick(TickEvent event) {
      if (!Combat.ready() || !mc.options.attackKey.isPressed()
            || !(mc.crosshairTarget instanceof EntityHitResult hit) || !(hit.getEntity() instanceof LivingEntity)
            || keepWeapon.isOn() && Combat.weapon(mc.player.getMainHandStack())
            && !(prefer.equals("Smart") && ((LivingEntity) hit.getEntity()).isBlocking())) return;
      int sword = -1;
      int axe = -1;
      for (int slot = 0; slot < 9; slot++) {
         ItemStack stack = mc.player.getInventory().getStack(slot);
         if (sword < 0 && stack.isIn(ItemTags.SWORDS)) sword = slot;
         if (axe < 0 && stack.getItem() instanceof AxeItem) axe = slot;
      }
      // Smart: the axe only against a raised shield.
      boolean wantAxe = prefer.equals("Axe") || prefer.equals("Smart") && ((LivingEntity) hit.getEntity()).isBlocking();
      int first = wantAxe ? axe : sword;
      Combat.select(first >= 0 ? first : Math.max(sword, axe));
   }
}

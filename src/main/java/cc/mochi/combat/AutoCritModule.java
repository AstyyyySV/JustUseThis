package cc.mochi.combat;

import cc.mochi.BooleanSetting;
import cc.mochi.DoubleSetting;
import cc.mochi.Module;
import cc.mochi.ModuleCategory;
import cc.mochi.event.impl.player.TickEvent;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.entity.LivingEntity;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.util.hit.EntityHitResult;

/** Jumps for you while you hold attack on someone, timed so the sword is charged on the way down. */
public final class AutoCritModule extends Module {
   private final DoubleSetting charge = new DoubleSetting("Jump At Charge (%)", 0.0, 90.0, 40.0, 5.0);
   private final DoubleSetting reach = new DoubleSetting("Range", 2.0, 4.5, 3.4, 0.1);
   private final BooleanSetting clicking = new BooleanSetting("Only While Clicking", true);

   public AutoCritModule() {
      super("Auto Crit", "Jump timing for sword criticals.", ModuleCategory.COMBAT);
      addSettings(charge, reach, clicking);
   }

   @EventHandler
   private void onTick(TickEvent event) {
      if (!Combat.ready() || !mc.player.isOnGround() || !mc.player.getMainHandStack().isIn(ItemTags.SWORDS)
            || clicking.isOn() && !mc.options.attackKey.isPressed()
            || !(mc.crosshairTarget instanceof EntityHitResult hit) || !(hit.getEntity() instanceof LivingEntity living)
            || !Combat.valid(living, "Players + Mobs", true, false) || Combat.reach(living) > reach.getValue()) return;
      float now = mc.player.getAttackCooldownProgress(0.0F) * 100.0F;
      if (now >= charge.getValue() && now < charge.getValue() + 30.0) mc.player.jump();
   }
}

package cc.mochi.combat;

import cc.mochi.BooleanSetting;
import cc.mochi.ChoiceSetting;
import cc.mochi.DoubleRangeSetting;
import cc.mochi.Module;
import cc.mochi.ModuleCategory;
import cc.mochi.event.impl.player.AttackEvent;
import java.util.concurrent.ThreadLocalRandom;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.network.packet.c2s.play.PlayerMoveC2SPacket;
import net.minecraft.registry.tag.ItemTags;

/**
 * Turns your server-side view to the side for the moment of a hit, so the sprint or enchantment knockback pushes the
 * opponent that way. Your camera does not move; the next movement update puts the real view back.
 */
public final class HitFlickModule extends Module {
   private final ChoiceSetting direction = new ChoiceSetting("Direction", "Right", "Left", "Right", "Random");
   private final DoubleRangeSetting angle = new DoubleRangeSetting("Angle", 10.0, 180.0, 60.0, 75.0, 1.0);
   private final BooleanSetting requireSprint = new BooleanSetting("Require Sprint", true);
   private final BooleanSetting swordOnly = new BooleanSetting("Sword Only", true);
   private final BooleanSetting playersOnly = new BooleanSetting("Players Only", true);

   public HitFlickModule() {
      super("Hit Flick", "Sends knockback to the side.", ModuleCategory.COMBAT);
      addSettings(direction, angle, requireSprint, swordOnly, playersOnly);
   }

   @EventHandler
   private void onAttack(AttackEvent event) {
      if (!Combat.ready() || mc.getNetworkHandler() == null || !(event.getTarget() instanceof LivingEntity living)
            || living.hurtTime > 0 || playersOnly.isOn() && !(living instanceof PlayerEntity)
            || requireSprint.isOn() && !mc.player.isSprinting()
            || swordOnly.isOn() && !mc.player.getMainHandStack().isIn(ItemTags.SWORDS)) return;
      boolean left = direction.equals("Left") || direction.equals("Random") && ThreadLocalRandom.current().nextBoolean();
      double low = DoubleRangeSetting.getLowerValue(angle), high = DoubleRangeSetting.getUpperValue(angle);
      float turn = (float) (low + ThreadLocalRandom.current().nextDouble() * (high - low));
      // This event runs just before the attack itself is sent.
      mc.getNetworkHandler().sendPacket(new PlayerMoveC2SPacket.LookAndOnGround(
            mc.player.getYaw() + (left ? -turn : turn), mc.player.getPitch(), mc.player.isOnGround(), mc.player.horizontalCollision));
   }
}

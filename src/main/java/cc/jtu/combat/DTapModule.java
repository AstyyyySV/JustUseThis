package cc.jtu.combat;

import cc.jtu.BooleanSetting;
import cc.jtu.ChoiceSetting;
import cc.jtu.DoubleSetting;
import cc.jtu.Module;
import cc.jtu.ModuleCategory;
import cc.jtu.event.impl.player.AttackEvent;
import cc.jtu.event.impl.player.DoAttackEvent;
import cc.jtu.event.impl.player.TickEvent;
import cc.jtu.event.impl.render.Render2DEvent;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.Items;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

/**
 * D-tap setup: you hit with the sword for the knockback, it looks at the ground next to your opponent, places obsidian
 * and leaves the end crystal in your hand. Placing and hitting the crystal is up to you.
 */
public final class DTapModule extends Module {
   private enum Stage { IDLE, WAIT, AIM, CRYSTAL }

   private final ChoiceSetting targets = new ChoiceSetting("Targets", "Players", "Players", "Players + Mobs");
   private final BooleanSetting swapSword = new BooleanSetting("Swap To Sword On Hit", true);
   private final DoubleSetting delay = new DoubleSetting("Delay After Hit (ticks)", 0.0, 10.0, 2.0, 1.0);
   private final ChoiceSetting style = new ChoiceSetting("Aim Style", "Clean", AimController.STYLES);
   private final DoubleSetting smoothness = new DoubleSetting("Aim Smoothness", 1.0, 10.0, 2.5, 0.5);
   private final DoubleSetting speed = new DoubleSetting("Aim Max Speed", 90.0, 1440.0, 720.0, 10.0);
   private final DoubleSetting reach = new DoubleSetting("Place Range", 2.5, 4.5, 4.5, 0.1);

   private final AimController spring = new AimController();
   private Stage stage = Stage.IDLE;
   private LivingEntity target;
   private BlockPos place;
   private int ticks;
   private int total;
   private int slot;
   private boolean clicked;

   public DTapModule() {
      super("DTap Crystal", "Sword hit, then obsidian and crystal ready in hand.", ModuleCategory.COMBAT);
      addSettings(targets, swapSword, style, delay, smoothness, speed, reach);
   }

   private boolean opponent(LivingEntity living) {
      return Combat.valid(living, targets.getSelected(), true, false);
   }

   /** Runs before the click is sent, so the hit itself is already made with the sword. */
   @EventHandler
   private void onClick(DoAttackEvent event) {
      if (!cc.jtu.combat.Access.allowed()) return;
      // Only your own clicks start a setup, so hits made by other modules never chain into it.
      clicked = true;
      if (!swapSword.isOn() || !Combat.ready() || Combat.find(Items.OBSIDIAN) < 0 || Combat.find(Items.END_CRYSTAL) < 0
            || !(mc.crosshairTarget instanceof EntityHitResult hit) || !(hit.getEntity() instanceof LivingEntity living)
            || !opponent(living) || mc.player.getMainHandStack().isIn(ItemTags.SWORDS)) return;
      for (int i = 0; i < 9; i++) {
         if (mc.player.getInventory().getStack(i).isIn(ItemTags.SWORDS)) {
            Combat.select(i);
            return;
         }
      }
   }

   @EventHandler
   private void onAttack(AttackEvent event) {
      if (!cc.jtu.combat.Access.allowed()) return;
      boolean own = clicked;
      clicked = false;
      if (!own || stage != Stage.IDLE || !Combat.ready() || !(event.getTarget() instanceof LivingEntity living)
            || !opponent(living) || living.hurtTime > 0 || !mc.player.getMainHandStack().isIn(ItemTags.SWORDS)
            || Combat.find(Items.OBSIDIAN) < 0 || Combat.find(Items.END_CRYSTAL) < 0) return;
      target = living;
      slot = Combat.selected();
      ticks = total = 0;
      stage = Stage.WAIT;
   }

   @EventHandler
   private void onTick(TickEvent event) {
      if (!cc.jtu.combat.Access.allowed()) return;
      clicked = false;
      if (stage == Stage.IDLE) return;
      // Changing slot yourself cancels it, as does losing the target.
      if (!Combat.ready() || Combat.selected() != slot || ++total > 40 || !target.isAlive()) {
         stop();
         return;
      }
      ticks++;
      switch (stage) {
         case WAIT -> {
            if (ticks <= delay.intValue()) return;
            place = findPlace();
            if (place == null) {
               // The target may still be flying from the knockback; keep looking for a moment.
               if (ticks > delay.intValue() + 8) stop();
               return;
            }
            ticks = 0;
            spring.reset();
            stage = Stage.AIM;
         }
         case AIM -> {
            if (!placeable(place)) {
               ticks = 0;
               stage = Stage.WAIT;
               return;
            }
            if (angleTo(aimPoint()) > 3.0F) {
               if (ticks > 20) stop();
               return;
            }
            int obsidian = Combat.find(Items.OBSIDIAN);
            if (obsidian < 0) {
               stop();
               return;
            }
            Combat.select(obsidian);
            slot = obsidian;
            BlockHitResult hit = new BlockHitResult(aimPoint(), Direction.UP, place.down(), false);
            mc.interactionManager.interactBlock(mc.player, Hand.MAIN_HAND, hit);
            mc.player.swingHand(Hand.MAIN_HAND);
            ticks = 0;
            stage = Stage.CRYSTAL;
         }
         case CRYSTAL -> {
            if (ticks == 1) {
               int crystal = Combat.find(Items.END_CRYSTAL);
               if (crystal < 0 || !mc.world.getBlockState(place).isOf(Blocks.OBSIDIAN)) {
                  stop();
                  return;
               }
               Combat.select(crystal);
               slot = crystal;
            } else if (ticks > 4 && angleTo(aimPoint()) <= 2.0F || ticks > 14) {
               // The aim has moved up to the top of the obsidian, ready for your crystal.
               stop();
            }
         }
         default -> {}
      }
   }

   @EventHandler
   private void onFrame(Render2DEvent event) {
      if (!cc.jtu.combat.Access.allowed()) return;
      if (stage != Stage.AIM && stage != Stage.CRYSTAL || mc.player == null || mc.currentScreen != null) return;
      spring.aim(aimPoint(), style.getSelected(), speed.floatValue(), smoothness.floatValue(), true);
   }

   /** The top of the block underneath while placing, then the top of the obsidian itself (not its side). */
   private Vec3d aimPoint() {
      return new Vec3d(place.getX() + 0.5, place.getY() + (stage == Stage.CRYSTAL ? 1.0 : 0.0), place.getZ() + 0.5);
   }

   private float angleTo(Vec3d point) {
      float[] to = Combat.rotationTo(point);
      float yaw = MathHelper.wrapDegrees(to[0] - mc.player.getYaw());
      float pitch = to[1] - mc.player.getPitch();
      return (float) Math.sqrt(yaw * yaw + pitch * pitch);
   }

   /** Room for obsidian with a solid block under it and space for the crystal above. */
   private boolean placeable(BlockPos pos) {
      BlockState below = mc.world.getBlockState(pos.down());
      return mc.world.getBlockState(pos).isReplaceable()
            && below.isSideSolidFullSquare(mc.world, pos.down(), Direction.UP) && !below.hasBlockEntity()
            && mc.world.getBlockState(pos.up()).isAir()
            && mc.world.getOtherEntities(null, new Box(pos)).isEmpty()
            && mc.world.getOtherEntities(null, new Box(pos.up())).isEmpty()
            && mc.player.getEyePos().distanceTo(new Vec3d(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5)) <= reach.getValue()
            // You have to be able to see the top of the obsidian from above.
            && mc.player.getEyePos().y > pos.getY() + 1.1;
   }

   /** Ground beside the target, preferring its sides (seen from you) over in front or behind. */
   private BlockPos findPlace() {
      BlockPos feet = target.getBlockPos();
      double dx = target.getX() - mc.player.getX(), dz = target.getZ() - mc.player.getZ();
      double length = Math.max(0.001, Math.sqrt(dx * dx + dz * dz));
      BlockPos best = null;
      double bestScore = Double.MAX_VALUE;
      for (int x = -2; x <= 2; x++) {
         for (int z = -2; z <= 2; z++) {
            for (int y = 0; y >= -2; y--) {
               BlockPos pos = feet.add(x, y, z);
               if (!placeable(pos)) continue;
               double ox = pos.getX() + 0.5 - target.getX(), oz = pos.getZ() + 0.5 - target.getZ();
               double away = Math.sqrt(ox * ox + oz * oz);
               double inLine = away < 0.001 ? 1.0 : Math.abs(ox * dx + oz * dz) / (away * length);
               double score = away + inLine * 0.8 - y * 0.5;
               if (score < bestScore) {
                  bestScore = score;
                  best = pos;
               }
            }
         }
      }
      return best;
   }

   private void stop() {
      stage = Stage.IDLE;
      target = null;
      place = null;
      spring.reset();
   }

   @Override
   public void onDisable() {
      stop();
   }
}

package cc.jtu;

import cc.jtu.combat.AimController;
import cc.jtu.combat.Combat;
import cc.jtu.event.impl.player.TickEvent;
import cc.jtu.event.impl.render.Render2DEvent;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.block.Blocks;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.decoration.EndCrystalEntity;
import net.minecraft.item.Items;
import net.minecraft.network.packet.c2s.play.PlayerMoveC2SPacket;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;

/**
 * Places and breaks end crystals around your opponent, not only where you are looking. It turns the camera to each spot
 * (or only the server view with Silent) and skips anything that would hurt you too much. Same rule as the other combat
 * modules.
 */
public class AutoCrystalModule extends Module {
   /** Set while the PvP AI is running the crystal phase. */
   static boolean aiDriven;

   private final ChoiceSetting activation = new ChoiceSetting("Activation", "Hold Use", "Hold Use", "Auto");
   private final ChoiceSetting aimMode = new ChoiceSetting("Aim", "Camera", "Camera", "Silent");
   private final ChoiceSetting style = new ChoiceSetting("Aim Style", "Clean", AimController.STYLES);
   private final DoubleSetting speed = new DoubleSetting("Aim Speed (deg/s)", 90.0, 1440.0, 720.0, 10.0);
   private final DoubleSetting smoothness = new DoubleSetting("Aim Smoothness", 1.0, 10.0, 2.0, 0.5);
   private final DoubleSetting targetRange = new DoubleSetting("Target Range", 3.0, 12.0, 7.0, 0.5);
   private final DoubleSetting placeRange = new DoubleSetting("Place Range", 2.5, 4.5, 4.5, 0.1);
   private final DoubleSetting placeDelay = new DoubleSetting("Place Delay (ticks)", 0.0, 20.0, 1.0, 1.0);
   private final DoubleSetting breakDelay = new DoubleSetting("Break Delay (ticks)", 0.0, 20.0, 1.0, 1.0);
   private final BooleanSetting obsidian = new BooleanSetting("Place Obsidian", true);
   private final DoubleSetting maxSelf = new DoubleSetting("Max Self Damage", 0.0, 30.0, 10.0, 0.5);
   private final DoubleSetting minTarget = new DoubleSetting("Min Target Damage", 0.0, 30.0, 5.0, 0.5);
   private final BooleanSetting visibleOnly = new BooleanSetting("Visible Spots Only", true);

   private final AimController aim = new AimController();
   private Vec3d look;
   private int placeWait;
   private int breakWait;
   private int previousSlot = -1;

   public AutoCrystalModule() {
      super("Auto Crystal", "Crystals around your opponent.", ModuleCategory.COMBAT);
      addSettings(activation, aimMode, style, speed, smoothness, targetRange, placeRange, placeDelay, breakDelay, obsidian,
            maxSelf, minTarget, visibleOnly);
   }

   @EventHandler
   private void onTick(TickEvent event) {
      if (!cc.jtu.combat.Access.allowed()) return;
      if (placeWait > 0) placeWait--;
      if (breakWait > 0) breakWait--;
      LivingEntity target = Combat.ready() && !mc.player.isUsingItem()
            && (aiDriven || activation.equals("Auto") || mc.options.useKey.isPressed()) ? target() : null;
      if (target == null) {
         idle();
         return;
      }
      EndCrystalEntity crystal = crystal(target);
      if (crystal != null) {
         Vec3d centre = crystal.getBoundingBox().getCenter();
         if (face(centre) && breakWait == 0) {
            Combat.attack(crystal);
            breakWait = breakDelay.intValue() + 1;
         }
         return;
      }
      if (Combat.find(Items.END_CRYSTAL) < 0) {
         idle();
         return;
      }
      BlockPos base = best(target, false);
      if (base != null) {
         Vec3d top = top(base);
         if (face(top) && placeWait == 0) use(Combat.find(Items.END_CRYSTAL), top, base);
         return;
      }
      int slot = Combat.find(Items.OBSIDIAN);
      BlockPos spot = obsidian.isOn() && slot >= 0 ? best(target, true) : null;
      if (spot == null) {
         idle();
         return;
      }
      Vec3d under = top(spot.down());
      if (face(under) && placeWait == 0) use(slot, under, spot.down());
   }

   private void use(int slot, Vec3d point, BlockPos on) {
      if (previousSlot < 0) previousSlot = Combat.selected();
      Combat.select(slot);
      mc.interactionManager.interactBlock(mc.player, Hand.MAIN_HAND, new BlockHitResult(point, Direction.UP, on, false));
      mc.player.swingHand(Hand.MAIN_HAND);
      placeWait = placeDelay.intValue() + 1;
   }

   private static Vec3d top(BlockPos pos) {
      return new Vec3d(pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5);
   }

   /** True once the view is on the point. */
   private boolean face(Vec3d point) {
      if (aimMode.equals("Silent")) {
         float[] to = Combat.rotationTo(point);
         mc.getNetworkHandler().sendPacket(new PlayerMoveC2SPacket.LookAndOnGround(to[0], to[1], mc.player.isOnGround(),
               mc.player.horizontalCollision));
         look = null;
         return true;
      }
      look = point;
      return AimController.angleTo(point) <= 6.0F;
   }

   @EventHandler
   private void onFrame(Render2DEvent event) {
      if (!cc.jtu.combat.Access.allowed()) return;
      if (look == null || mc.player == null || mc.currentScreen != null) {
         aim.reset();
         return;
      }
      aim.aim(look, style.getSelected(), speed.floatValue(), smoothness.floatValue(), true);
   }

   private LivingEntity target() {
      LivingEntity best = null;
      for (var entity : mc.world.getEntities()) {
         if (entity instanceof LivingEntity living && Combat.valid(living, "Players", true, false)
               && mc.player.distanceTo(living) <= targetRange.getValue()
               && (best == null || mc.player.distanceTo(living) < mc.player.distanceTo(best))) best = living;
      }
      return best;
   }

   /** The crystal worth breaking now. */
   private EndCrystalEntity crystal(LivingEntity target) {
      EndCrystalEntity best = null;
      double bestDamage = 1.0;
      for (var entity : mc.world.getEntities()) {
         if (!(entity instanceof EndCrystalEntity crystal) || !crystal.isAlive() || Combat.reach(crystal) > 3.0) continue;
         double damage = damage(crystal.getEntityPos(), target);
         if (damage > bestDamage && safe(crystal.getEntityPos())) {
            bestDamage = damage;
            best = crystal;
         }
      }
      return best;
   }

   private boolean safe(Vec3d blast) {
      double self = damage(blast, mc.player);
      return self <= maxSelf.getValue() && self < mc.player.getHealth() + mc.player.getAbsorptionAmount() - 2.0F;
   }

   /** Explosion damage after armor (enchantments are not counted, so it errs on the careful side). */
   private static double damage(Vec3d blast, LivingEntity entity) {
      double impact = 1.0 - entity.getEntityPos().distanceTo(blast) / 12.0;
      if (impact <= 0.0) return 0.0;
      double raw = (impact * impact + impact) / 2.0 * 7.0 * 12.0 + 1.0;
      double armor = entity.getArmor();
      double toughness = entity.getAttributeValue(EntityAttributes.ARMOR_TOUGHNESS);
      double protection = Math.min(20.0, Math.max(armor / 5.0, armor - raw / (2.0 + toughness / 4.0)));
      return raw * (1.0 - protection / 25.0);
   }

   /** Best block to put a crystal on; with fresh, best free spot for new obsidian. */
   private BlockPos best(LivingEntity target, boolean fresh) {
      BlockPos feet = target.getBlockPos();
      BlockPos best = null;
      double bestScore = -Double.MAX_VALUE;
      for (BlockPos scan : BlockPos.iterate(feet.add(-3, -3, -3), feet.add(3, 0, 3))) {
         BlockPos pos = scan.toImmutable();
         if (fresh) {
            if (!mc.world.getBlockState(pos).isReplaceable()
                  || !mc.world.getBlockState(pos.down()).isSideSolidFullSquare(mc.world, pos.down(), Direction.UP)
                  || mc.world.getBlockState(pos.down()).hasBlockEntity()
                  || !mc.world.getOtherEntities(null, new Box(pos)).isEmpty()) continue;
         } else if (!mc.world.getBlockState(pos).isOf(Blocks.OBSIDIAN) && !mc.world.getBlockState(pos).isOf(Blocks.BEDROCK)) {
            continue;
         }
         BlockPos above = pos.up();
         if (!mc.world.getBlockState(above).isAir()) continue;
         Box room = new Box(above.getX(), above.getY(), above.getZ(), above.getX() + 1.0, above.getY() + 2.0, above.getZ() + 1.0);
         if (!mc.world.getOtherEntities(null, room).isEmpty()) continue;
         Vec3d aimAt = fresh ? top(pos.down()) : top(pos);
         if (mc.player.getEyePos().distanceTo(aimAt) > placeRange.getValue()) continue;
         if (visibleOnly.isOn()) {
            BlockHitResult hit = mc.world.raycast(new RaycastContext(mc.player.getEyePos(), aimAt,
                  RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.NONE, mc.player));
            if (hit.getType() == HitResult.Type.BLOCK && !hit.getBlockPos().equals(fresh ? pos.down() : pos)) continue;
         }
         Vec3d blast = top(pos);
         double dealt = damage(blast, target);
         if (dealt < minTarget.getValue() || !safe(blast)) continue;
         double score = dealt - damage(blast, mc.player) * 0.5;
         if (score > bestScore) {
            bestScore = score;
            best = pos;
         }
      }
      return best;
   }

   private void idle() {
      look = null;
      if (previousSlot >= 0 && mc.player != null) Combat.select(previousSlot);
      previousSlot = -1;
   }

   @Override
   public void onDisable() {
      idle();
      aim.reset();
   }
}

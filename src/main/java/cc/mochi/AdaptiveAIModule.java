package cc.mochi;

import cc.mochi.event.impl.player.TickEvent;
import java.util.Comparator;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.PersistentProjectileEntity;
import net.minecraft.item.AxeItem;
import net.minecraft.item.ItemStack;
import net.minecraft.item.MaceItem;
import net.minecraft.item.ShieldItem;
import net.minecraft.item.TridentItem;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.util.Hand;
import net.minecraft.util.math.Vec3d;

/** Local adaptive combat controller. All decisions stay client-side. */
public final class AdaptiveAIModule extends Module implements AttackInputBlocker {
   private final DoubleSetting rangeSetting;
   private final DoubleSetting aimSpeedSetting;
   private final DoubleSetting predictionSetting;
   private final DoubleSetting attackRangeSetting;
   private final DoubleSetting attackThresholdSetting;
   private final BooleanSetting silentAimSetting;
   private final BooleanSetting weaponOnlySetting;
   private final BooleanSetting movementSetting;
   private final ChoiceSetting aimModeSetting;
   private final ChoiceSetting strategySetting;
   private final ChoiceSetting critSetting;
   private final BooleanSetting projectileGuardSetting;
   private final DoubleSetting projectileThreatRangeSetting;
   private final DoubleSetting projectileLookaheadSetting;
   private final BooleanSetting shieldUseSetting;
   private final BooleanSetting shieldBreakSetting;

   private PlayerEntity target;
   private long lastAttackMillis;
   private boolean jumpHeld;
   private boolean movementHeld;
   private boolean shieldHeld;
   private double rememberedAimY;
   private int lastAxeSlot = -1;

   public AdaptiveAIModule() {
      super("Adaptive AI", "Local adaptive combat controller with smooth aim, projectile guard and shield decisions.", ModuleCategory.COMBAT);
      rangeSetting = new DoubleSetting("Target Range", 2.0, 32.0, 16.0, 0.1);
      aimSpeedSetting = new DoubleSetting("Aim Speed", 1.0, 300.0, 55.0, 0.5);
      predictionSetting = new DoubleSetting("Prediction (ticks)", 0.0, 10.0, 2.0, 0.1);
      attackRangeSetting = new DoubleSetting("Attack Range", 2.0, 6.0, 3.1, 0.05);
      attackThresholdSetting = new DoubleSetting("Attack Charge", 0.0, 1.0, 0.92, 0.01);
      silentAimSetting = new BooleanSetting("Silent Aim", true);
      weaponOnlySetting = new BooleanSetting("Weapon Only", true);
      movementSetting = new BooleanSetting("Movement Assist", true);
      aimModeSetting = new ChoiceSetting("Aim Mode", "Smart", "Smart", "Chest", "Neck", "Head");
      strategySetting = new ChoiceSetting("Strategy", "Adaptive", "Adaptive", "Pressure", "Defensive", "Spacing", "Projectile Guard");
      critSetting = new ChoiceSetting("Crits", "Adaptive", "Adaptive", "Always", "Off");
      projectileGuardSetting = new BooleanSetting("Projectile Guard", true);
      projectileThreatRangeSetting = new DoubleSetting("Projectile Threat Range", 1.5, 12.0, 5.0, 0.25);
      projectileLookaheadSetting = new DoubleSetting("Projectile Lookahead", 2.0, 20.0, 8.0, 0.5);
      shieldUseSetting = new BooleanSetting("Use Shield Under Threat", true);
      shieldBreakSetting = new BooleanSetting("Break Blocking Shields", true);
      addSetting(rangeSetting); addSetting(aimSpeedSetting); addSetting(predictionSetting);
      addSetting(attackRangeSetting); addSetting(attackThresholdSetting); addSetting(silentAimSetting);
      addSetting(weaponOnlySetting); addSetting(movementSetting); addSetting(aimModeSetting);
      addSetting(strategySetting); addSetting(critSetting); addSetting(projectileGuardSetting);
      addSetting(projectileThreatRangeSetting); addSetting(projectileLookaheadSetting);
      addSetting(shieldUseSetting); addSetting(shieldBreakSetting);
   }

   @EventHandler
   private void onTick(TickEvent event) {
      if (mc.player == null || mc.world == null || mc.currentScreen != null) { releaseInputs(); return; }
      boolean threat = projectileGuardSetting.isOn() && projectileThreat();
      if (threat) {
         updateThreatMovement();
         if (shieldUseSetting.isOn() && hasShield(mc.player)) {
            mc.options.useKey.setPressed(true); shieldHeld = true;
         }
      } else if (shieldHeld) { mc.options.useKey.setPressed(false); shieldHeld = false; }
      if (weaponOnlySetting.isOn() && !isCombatWeapon(mc.player.getMainHandStack())) { releaseInputs(); return; }
      target = selectTarget();
      if (target == null) { releaseInputs(); return; }
      Vec3d point = computeAimPoint(target);
      RotationProfile profile = RotationProfile.createRotationProfile()
         .withMaxRotationSpeed(aimSpeedSetting.getValue() * 60.0)
         .computeRotationProfile10(strategySetting.equals("Defensive") ? 0.68 : 0.82)
         .withSilentAim(silentAimSetting.isOn());
      RotationManager.updateStateForActionPriority(this, ActionPriority.HIGH, () -> point, profile);
      if (!threat) updateMovement(mc.player.distanceTo(target));
      updateJumpCrit(mc.player.distanceTo(target));
      tryShieldBreakOrAttack(mc.player.distanceTo(target));
   }

   private PlayerEntity selectTarget() {
      return mc.world.getPlayers().stream().filter(p -> p != mc.player && p.isAlive())
         .filter(p -> !FriendManager.testPlayerEntity(p) && mc.player.distanceTo(p) <= rangeSetting.getValue())
         .min(Comparator.comparingDouble(this::targetScore)).orElse(null);
   }

   private double targetScore(PlayerEntity p) {
      double score = mc.player.distanceTo(p) + p.getVelocity().horizontalLength() * 0.12;
      if (p == target) score -= 0.7;
      if (p.hurtTime > 0) score -= 0.25;
      return score;
   }

   private Vec3d computeAimPoint(PlayerEntity p) {
      Vec3d lead = p.getVelocity().multiply(predictionSetting.getValue());
      double desired;
      if (aimModeSetting.equals("Chest")) desired = 0.52;
      else if (aimModeSetting.equals("Neck")) desired = 0.72;
      else if (aimModeSetting.equals("Head")) desired = 0.88;
      else desired = !mc.player.isOnGround() && mc.player.getVelocity().y > 0.02 ? 0.56 : 0.70;
      double targetY = p.getY() + p.getHeight() * desired + lead.y;
      if (rememberedAimY == 0.0) rememberedAimY = targetY;
      double blend = mc.player.isOnGround() ? 0.18 : 0.12;
      rememberedAimY += (targetY - rememberedAimY) * blend;
      return new Vec3d(p.getX() + lead.x, rememberedAimY, p.getZ() + lead.z);
   }

   private void tryShieldBreakOrAttack(double distance) {
      if (distance > attackRangeSetting.getValue() || mc.player.getAttackCooldownProgress(0.0F) < attackThresholdSetting.getValue()) return;
      if (target.isBlocking() && shieldBreakSetting.isOn()) {
         int axe = findAxe();
         if (axe >= 0 && !(mc.player.getMainHandStack().getItem() instanceof AxeItem)) {
            lastAxeSlot = mc.player.getInventory().getSelectedSlot();
            selectHotbar(axe);
         }
      }
      if (System.currentTimeMillis() - lastAttackMillis < 55L) return;
      if (AttackActions.testMinecraftClient2(mc, target, "combat.attack.adaptive_ai", attackRangeSetting.getValue())) {
         lastAttackMillis = System.currentTimeMillis();
         if (lastAxeSlot >= 0 && !target.isBlocking()) { selectHotbar(lastAxeSlot); lastAxeSlot = -1; }
      }
   }

   private boolean projectileThreat() {
      Vec3d player = new Vec3d(mc.player.getX(), mc.player.getY(), mc.player.getZ());
      double radius = projectileThreatRangeSetting.getValue();
      return mc.world.getEntitiesByClass(PersistentProjectileEntity.class, mc.player.getBoundingBox().expand(radius), e -> {
         Vec3d velocity = e.getVelocity();
         Vec3d projectilePosition = new Vec3d(e.getX(), e.getY(), e.getZ());
         Vec3d toPlayer = mc.player.getEyePos().subtract(projectilePosition);
         return velocity.lengthSquared() > 0.0004 && velocity.dotProduct(toPlayer) > 0.0
            && projectilePosition.distanceTo(player) <= radius + velocity.length() * projectileLookaheadSetting.getValue();
      }).stream().findFirst().isPresent();
   }

   private void updateThreatMovement() {
      mc.options.forwardKey.setPressed(false);
      mc.options.sprintKey.setPressed(false);
      mc.options.leftKey.setPressed(true);
      movementHeld = true;
   }

   private void updateMovement(double distance) {
      if (!movementSetting.isOn()) { releaseMovement(); return; }
      boolean defensive = strategySetting.equals("Defensive") || (strategySetting.equals("Spacing") && distance < 3.0);
      mc.options.sprintKey.setPressed(!defensive);
      mc.options.forwardKey.setPressed(!defensive || distance > 3.0);
      movementHeld = true;
   }

   private void updateJumpCrit(double distance) {
      if (!mc.player.isOnGround() || distance > attackRangeSetting.getValue() + 0.4) { if (jumpHeld) mc.options.jumpKey.setPressed(false); jumpHeld = false; return; }
      boolean jump = critSetting.equals("Always") || (critSetting.equals("Adaptive") && mc.player.getAttackCooldownProgress(0.0F) >= 0.8F);
      if (jump) { mc.options.jumpKey.setPressed(true); jumpHeld = true; }
   }

   private int findAxe() { for (int i = 0; i < 9; i++) if (mc.player.getInventory().getStack(i).getItem() instanceof AxeItem) return i; return -1; }
   private void selectHotbar(int slot) { mc.player.getInventory().setSelectedSlot(slot); if (mc.interactionManager instanceof cc.mochi.mixin.ClientPlayerInteractionManagerMixin.ClientPlayerInteractionManagerAccessor a) a.mochi$syncSelectedSlot(); }
   private static boolean hasShield(PlayerEntity p) { return p.getMainHandStack().getItem() instanceof ShieldItem || p.getOffHandStack().getItem() instanceof ShieldItem; }
   private static boolean isCombatWeapon(ItemStack s) { return s.isIn(MinecraftClientAccess20.getSWORDS()) || s.isIn(ItemTags.AXES) || s.getItem() instanceof AxeItem || s.getItem() instanceof MaceItem || s.getItem() instanceof TridentItem; }
   private void releaseMovement() { if (movementHeld) { mc.options.forwardKey.setPressed(false); mc.options.sprintKey.setPressed(false); mc.options.leftKey.setPressed(false); mc.options.rightKey.setPressed(false); movementHeld = false; } }
   private void releaseInputs() { releaseMovement(); if (jumpHeld) mc.options.jumpKey.setPressed(false); if (shieldHeld) mc.options.useKey.setPressed(false); jumpHeld = false; shieldHeld = false; RotationManager.updateState9(this); }
   @Override public void onDisable() { if (lastAxeSlot >= 0 && mc.player != null) selectHotbar(lastAxeSlot); lastAxeSlot = -1; target = null; rememberedAimY = 0.0; releaseInputs(); }
   @Override public boolean shouldBlockAttackInput() { return isEnabled() && target != null && target.isAlive(); }
}

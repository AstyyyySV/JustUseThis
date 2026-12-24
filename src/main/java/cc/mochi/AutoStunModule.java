package cc.mochi;

import cc.mochi.event.impl.player.TickEvent;
import java.util.Comparator;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.AxeItem;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.math.Vec3d;

/** Reliable sword-to-axe shield breaker. It never requires a pre-existing crosshair hit. */
public class AutoStunModule extends Module implements AttackInputBlocker, PlayerStatusListener, AttackTargetBlocker {
   public static boolean booleanState;
   private StunState stunState = StunState.IDLE;
   private final DoubleRangeSetting reactionTimeTicksSetting = new DoubleRangeSetting("Reaction Time (Ticks)", 0.0, 8.0, 0.0, 1.0, 1.0);
   private final DoubleSetting breakChanceSetting = new DoubleSetting("Break Chance (%)", 0.0, 100.0, 100.0, 1.0);
   private final DoubleSetting stunChanceSetting = new DoubleSetting("Stun Chance (%)", 0.0, 100.0, 100.0, 1.0);
   private final ChoiceSetting modeSetting = new ChoiceSetting("Mode", "Auto", "Auto", "On Hit");
   private final BooleanSetting onlyWeaponSetting = new BooleanSetting("Only Weapon", true);
   private final BooleanSetting swapBackSetting = new BooleanSetting("Swap Back", true);
   private final BooleanSetting autoStunSetting = new BooleanSetting("Auto Stun", true);
   private PlayerEntity target;
   private UUID targetId;
   private int previousSlot = -1;
   private int axeSlot = -1;
   private int waitTicks;
   private int restoreTicks;
   private long nextAction;

   public AutoStunModule() {
      super("Auto Stun", "Automatically swaps to an axe and breaks active shields.", ModuleCategory.COMBAT);
      addSetting(modeSetting); addSetting(reactionTimeTicksSetting); addSetting(breakChanceSetting);
      addSetting(stunChanceSetting); addSetting(onlyWeaponSetting); addSetting(swapBackSetting); addSetting(autoStunSetting);
   }

   @EventHandler
   private void onTick(TickEvent event) {
      if (mc.player == null || mc.world == null || mc.currentScreen != null || CombatActionCoordinator.checkCondition()) { reset(true); return; }
      if (restoreTicks > 0) { restoreTicks--; if (restoreTicks == 0) restoreSlot(); return; }
      if (target == null || !isValidShieldTarget(target)) target = findTarget();
      if (target == null) { reset(false); return; }
      targetId = target.getUuid();
      Vec3d point = target.getBoundingBox().getCenter().add(0.0, target.getHeight() * 0.12, 0.0);
      RotationProfile profile = RotationProfile.createRotationProfile().withMaxRotationSpeed(38.0).computeRotationProfile10(0.72).withSilentAim(false);
      RotationManager.updateStateForActionPriority(this, ActionPriority.HIGH, () -> point, profile);
      if (onlyWeaponSetting.isOn() && !isWeapon(mc.player.getMainHandStack()) && axeSlot < 0) { reset(false); return; }
      if (waitTicks > 0) { waitTicks--; return; }
      if (System.currentTimeMillis() < nextAction) return;
      if (axeSlot < 0) {
         axeSlot = findAxe();
         if (axeSlot < 0) { reset(false); return; }
         previousSlot = mc.player.getInventory().getSelectedSlot();
         selectHotbar(axeSlot);
         waitTicks = 1;
         booleanState = true;
         stunState = StunState.WAITING_ATTACK;
         return;
      }
      if (!(mc.player.getMainHandStack().getItem() instanceof AxeItem)) { selectHotbar(axeSlot); waitTicks = 1; return; }
      if (!isValidShieldTarget(target)) { reset(true); return; }
      if (ThreadLocalRandom.current().nextDouble(100.0) > breakChanceSetting.getValue()) { nextAction = System.currentTimeMillis() + 120L; return; }
      if (mc.player.getAttackCooldownProgress(0.0F) < 0.92F) return;
      boolean attacked = AttackActions.testMinecraftClient2(mc, target, "combat.attack.autoshieldbreak", 3.6);
      if (attacked) {
         stunState = StunState.WAITING_SWAP_BACK;
         restoreTicks = swapBackSetting.isOn() ? 2 : 0;
         nextAction = System.currentTimeMillis() + 80L;
         if (!swapBackSetting.isOn()) { axeSlot = -1; previousSlot = -1; booleanState = false; }
      }
   }

   private PlayerEntity findTarget() {
      if (modeSetting.equals("On Hit") && mc.crosshairTarget instanceof EntityHitResult hit && hit.getEntity() instanceof PlayerEntity p && isValidShieldTarget(p)) return p;
      if (modeSetting.equals("On Hit")) return null;
      double range = 4.5;
      return mc.world.getPlayers().stream().filter(p -> p != mc.player && isValidShieldTarget(p) && mc.player.distanceTo(p) <= range)
         .min(Comparator.comparingDouble(p -> mc.player.distanceTo(p))).orElse(null);
   }

   private boolean isValidShieldTarget(PlayerEntity p) { return p != null && p.isAlive() && !FriendManager.testPlayerEntity(p) && p.isBlocking() && mc.player != null && mc.player.distanceTo(p) <= 5.0; }
   private static boolean isWeapon(net.minecraft.item.ItemStack stack) { return stack.getItem() instanceof AxeItem || stack.isIn(MinecraftClientAccess20.getSWORDS()); }
   private int findAxe() { for (int i = 0; i < 9; i++) if (mc.player.getInventory().getStack(i).getItem() instanceof AxeItem) return i; return -1; }
   private void selectHotbar(int slot) { mc.player.getInventory().setSelectedSlot(slot); if (mc.interactionManager instanceof cc.mochi.mixin.ClientPlayerInteractionManagerMixin.ClientPlayerInteractionManagerAccessor a) a.mochi$syncSelectedSlot(); }
   private void restoreSlot() { if (mc.player != null && previousSlot >= 0) selectHotbar(previousSlot); axeSlot = -1; previousSlot = -1; booleanState = false; stunState = StunState.IDLE; target = null; targetId = null; RotationManager.updateState9(this); }
   private void reset(boolean clearTarget) { if (restoreTicks > 0) restoreTicks = 0; if (previousSlot >= 0 && mc.player != null) restoreSlot(); else { booleanState = false; stunState = StunState.IDLE; if (clearTarget) target = null; RotationManager.updateState9(this); } }

   @Override public void onDisable() { reset(true); }
   @Override public boolean shouldBlockAttackInput() { return isEnabled() && target != null && isValidShieldTarget(target); }
   @Override public boolean shouldBlockAttackTarget(Entity entity) { return shouldBlockAttackInput() && entity == target; }
   @Override public void onPlayerStatus(PlayerEntity player) { if (player == target && !isValidShieldTarget(player)) reset(false); }
   public boolean returnFalse() { return false; }
   public static StunState getStunState(AutoStunModule module) { return module.stunState; }
   public static BooleanSetting getOnlyWeaponSetting(AutoStunModule module) { return module.onlyWeaponSetting; }
   public static ChoiceSetting getModeSetting(AutoStunModule module) { return module.modeSetting; }
   public static DoubleSetting getStunChanceSetting(AutoStunModule module) { return module.stunChanceSetting; }
   public static BooleanSetting getSwapBackSetting(AutoStunModule module) { return module.swapBackSetting; }
   public static boolean getBooleanState2(AutoStunModule module) { return module.previousSlot >= 0; }
   public static long getLongState(AutoStunModule module) { return module.nextAction; }
   public static int getIntState(AutoStunModule module) { return module.previousSlot; }
}

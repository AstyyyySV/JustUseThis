package cc.jtu;

import cc.jtu.combat.AimController;
import cc.jtu.combat.Combat;
import cc.jtu.combat.Keys;
import cc.jtu.event.impl.player.TickEvent;
import cc.jtu.event.impl.render.Render2DEvent;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.block.Blocks;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.FoodComponent;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

/**
 * A rule based PvP player for your world and your bots: it reads the hotbar to know the game mode, moves, strafes,
 * aims and attacks, and switches the mace and crystal modules on when the situation calls for them.
 */
public final class PvpAiModule extends Module {
   private enum Plan { COMBO, PROTECTION, DAMAGE }

   private final ChoiceSetting mode = new ChoiceSetting("Mode", "Auto", "Auto", "Combo", "Protection", "Damage");
   private final ChoiceSetting targets = new ChoiceSetting("Targets", "Players", "Players", "Players + Mobs");
   private final DoubleSetting range = new DoubleSetting("Target Range", 4.0, 48.0, 24.0, 1.0);
   private final ChoiceSetting style = new ChoiceSetting("Aim Style", "Cinematic", AimController.STYLES);
   private final DoubleSetting speed = new DoubleSetting("Aim Speed (deg/s)", 90.0, 1440.0, 600.0, 10.0);
   private final DoubleSetting smoothness = new DoubleSetting("Aim Smoothness", 1.0, 10.0, 3.0, 0.5);
   private final DoubleSetting reach = new DoubleSetting("Attack Reach", 2.5, 3.0, 3.0, 0.05);
   private final BooleanSetting movement = new BooleanSetting("Control Movement", true);
   private final BooleanSetting strafe = new BooleanSetting("Strafe", true);
   private final BooleanSetting shield = new BooleanSetting("Use Shield", true);
   private final BooleanSetting heal = new BooleanSetting("Eat Food", true);
   private final BooleanSetting breakShields = new BooleanSetting("Break Shields With Axe", true);
   private final BooleanSetting useModules = new BooleanSetting("Use Mace And Crystal Modules", true);
   private final BooleanSetting hud = new BooleanSetting("Show HUD", true);
   private final BooleanSetting windCharges = new BooleanSetting("Use Wind Charges", true);
   private final BooleanSetting pearls = new BooleanSetting("Use Ender Pearls", true);
   private final DoubleSetting pearlDistance = new DoubleSetting("Pearl Distance", 10.0, 40.0, 14.0, 1.0);
   private int windWait;
   private int pearlWait;
   private boolean launching;

   private final AimController aim = new AimController();
   private final List<Module> enabledByAi = new ArrayList<>();
   private final List<Module> pausedByAi = new ArrayList<>();
   private final ArrayDeque<Long> hitsTaken = new ArrayDeque<>();
   private final List<KeyBinding> pressed = new ArrayList<>();

   private LivingEntity target;
   private Plan plan = Plan.COMBO;
   private boolean aiming;
   private boolean left;
   private int strafeTicks;
   private int tapTicks;
   private int planTicks;
   private int eatTicks;
   private int eatSlot = -1;
   private int eatCount;
   private final ArrayDeque<Long> hitsDealt = new ArrayDeque<>();
   private Plan wanted = Plan.COMBO;
   private String reason = "";
   private int counterTicks;
   private int lastHurt;
   private String kit = "";
   private String action = "";

   public PvpAiModule() {
      super("PvP AI", "Plays the fight for you: sword, mace and crystal.", ModuleCategory.COMBAT);
      addSettings(mode, targets, range, style, speed, smoothness, reach, movement, strafe, shield, heal, breakShields,
            useModules, hud, windCharges, pearls, pearlDistance);
   }

   @Override
   public void onEnable() {
      lastHurt = 0;
      hitsTaken.clear();
      hitsDealt.clear();
      // These would fight the AI over the camera, the clicks and the strafe keys.
      pause("Aim Assist");
      pause("Trigger Bot");
      pause("Target Strafe");
      pause("W Tap");
   }

   @Override
   public void onDisable() {
      stopAll();
      for (Module module : pausedByAi) module.setEnabled(true);
      pausedByAi.clear();
   }

   @EventHandler
   private void onTick(TickEvent event) {
      if (!Combat.ready()) {
         stopAll();
         return;
      }
      int hurt = mc.player.hurtTime;
      long now = System.currentTimeMillis();
      if (hurt > lastHurt) {
         hitsTaken.add(now);
         left = !left;
         counterTicks = 30;
      } else if (counterTicks > 0) {
         counterTicks--;
      }
      lastHurt = hurt;
      while (!hitsTaken.isEmpty() && now - hitsTaken.peekFirst() > 4000L) hitsTaken.removeFirst();
      while (!hitsDealt.isEmpty() && now - hitsDealt.peekFirst() > 4000L) hitsDealt.removeFirst();

      target = pickTarget();
      if (target == null) {
         stopAll();
         action = "No target";
         return;
      }
      int sword = findSword();
      int axe = Combat.findAxe();
      boolean mace = Combat.find(Items.MACE) >= 0;
      boolean crystals = Combat.find(Items.END_CRYSTAL) >= 0 && Combat.find(Items.OBSIDIAN) >= 0;
      kit = crystals ? mace ? "Crystal + Mace" : "Crystal" : mace ? "Mace" : sword >= 0 ? "Sword" : axe >= 0 ? "Axe" : "Fists";
      if (planTicks-- <= 0) {
         updatePlan();
         planTicks = 8;
      }

      double distance = Combat.reach(target);
      release();
      boolean userMoving = Keys.held(mc.options.forwardKey) || Keys.held(mc.options.backKey)
            || Keys.held(mc.options.leftKey) || Keys.held(mc.options.rightKey);
      boolean move = movement.isOn() && !userMoving;

      // Mace phase: a fall onto the target belongs to Auto Mace.
      boolean diving = mace && !mc.player.isOnGround() && !mc.player.isGliding()
            && (mc.player.fallDistance > 2.0 || mc.player.getY() - target.getY() > 3.0);
      // Crystal phase: close enough, with obsidian down or room to put it.
      boolean crystalPhase = !diving && crystals && distance <= 5.0 && (obsidianNear() || plan == Plan.DAMAGE);
      if (useModules.isOn()) {
         // Stays on while you stand near them so it can counter a hit.
         module("Auto Mace", mace && (diving || counterTicks > 0));
         module("Auto Crystal", crystalPhase);
         AutoCrystalModule.aiDriven = crystalPhase;
      }
      // In the air after a hit, the camera and the clicks belong to the Auto Mace counter.
      boolean countering = useModules.isOn() && mace && counterTicks > 0 && !mc.player.isOnGround();
      aiming = !(useModules.isOn() && (diving || crystalPhase || countering));
      if (diving) {
         action = "Mace dive";
         if (move && distance > 1.0) press(mc.options.forwardKey);
         return;
      }
      if (countering) {
         action = "Mace counter";
         return;
      }
      // The wind charge goes under your feet on the tick after the jump.
      if (launching) {
         launching = false;
         if (Combat.useItem(Items.WIND_CHARGE, 90.0F)) action = "Wind charge jump";
         return;
      }
      if (heal.isOn() && eat(distance, move)) return;
      if (windWait > 0) windWait--;
      if (pearlWait > 0) pearlWait--;
      if (windCharges.isOn() && mace && windLaunch(distance)) return;
      if (pearls.isOn() && pearl(distance)) return;
      if (move) moveAround(distance);
      if (crystalPhase) {
         action = "Crystals";
         return;
      }
      fight(distance, sword, axe);
   }

   /** A fixed mode is used at once. Auto only switches after seeing the same answer twice, so it does not flicker. */
   private void updatePlan() {
      switch (mode.getSelected()) {
         case "Combo" -> plan = Plan.COMBO;
         case "Protection" -> plan = Plan.PROTECTION;
         case "Damage" -> plan = Plan.DAMAGE;
         default -> {
            Plan next = choosePlan();
            float mine = mc.player.getHealth() + mc.player.getAbsorptionAmount();
            if (next == wanted || next == Plan.PROTECTION && mine <= 7.0F) plan = next;
            wanted = next;
            return;
         }
      }
      reason = "";
   }

   private Plan choosePlan() {
      float mine = mc.player.getHealth() + mc.player.getAbsorptionAmount();
      float theirs = target.getHealth() + target.getAbsorptionAmount();
      int taken = hitsTaken.size(), dealt = hitsDealt.size();
      // One or two hits from the end: finish them.
      if (theirs <= 6.0F && mine >= theirs - 2.0F) return why(Plan.DAMAGE, "finishing");
      if (mine <= 8.0F && theirs > mine) return why(Plan.PROTECTION, "low health");
      if (taken >= dealt + 3 && mine + 4.0F < theirs) return why(Plan.PROTECTION, "losing the trade");
      if (taken >= 1) return why(Plan.COMBO, "they are hitting");
      if (dealt >= 2) return why(Plan.COMBO, "keeping the combo");
      if (target.isBlocking()) return why(Plan.COMBO, "they are blocking");
      // Nobody has hit you for a while and they are barely moving: crits are free.
      double speed = Math.hypot(target.getX() - target.lastX, target.getZ() - target.lastZ);
      if (speed < 0.08 && Combat.reach(target) < 4.0) return why(Plan.DAMAGE, "passive target");
      return why(Plan.COMBO, "pressing");
   }

   private Plan why(Plan choice, String text) {
      reason = text;
      return choice;
   }

   private void fight(double distance, int sword, int axe) {
      boolean axeNow = breakShields.isOn() && axe >= 0 && target.isBlocking() && Combat.shieldFacesUs(target);
      int slot = axeNow ? axe : sword >= 0 ? sword : axe;
      if (slot >= 0 && distance < 5.0) Combat.select(slot);
      float charge = mc.player.getAttackCooldownProgress(0.5F);
      if (shield.isOn() && plan == Plan.PROTECTION && charge < 0.75F && distance < 3.8 && !axeNow
            && mc.player.getOffHandStack().isOf(Items.SHIELD)) {
         press(mc.options.useKey);
         action = "Blocking";
         return;
      }
      action = distance > reach.getValue() ? "Closing in" : "Trading";
      boolean falling = !mc.player.isOnGround() && mc.player.getVelocity().y < 0.0 && mc.player.fallDistance > 0.0
            && !mc.player.isTouchingWater() && !mc.player.isClimbing();
      // Jump early enough that the sword is charged on the way down.
      if (plan == Plan.DAMAGE && movement.isOn() && mc.player.isOnGround() && distance < 3.6 && charge > 0.35F && charge < 0.8F) {
         mc.player.jump();
      }
      if (distance > reach.getValue() || !(mc.crosshairTarget instanceof EntityHitResult hit) || hit.getEntity() != target) return;
      if (!axeNow) {
         if (charge < 0.95F) return;
         // Going up, wait for the fall: that hit is a critical.
         if (plan == Plan.DAMAGE && !mc.player.isOnGround() && !falling) return;
      }
      Combat.attack(target);
      hitsDealt.add(System.currentTimeMillis());
      action = axeNow ? "Breaking shield" : falling && !mc.player.isSprinting() ? "Critical" : "Hit";
      // Let go of sprint right after the hit, so the next one knocks back again.
      tapTicks = plan == Plan.PROTECTION ? 4 : 1 + ThreadLocalRandom.current().nextInt(2);
   }

   private void moveAround(double distance) {
      // Protection steps in only when the sword is ready, then steps back out.
      boolean ready = mc.player.getAttackCooldownProgress(0.5F) >= 0.9F;
      double ideal = plan == Plan.PROTECTION ? ready ? 2.7 : 3.6 : plan == Plan.COMBO ? 2.7 : 2.4;
      boolean falling = !mc.player.isOnGround() && mc.player.getVelocity().y < 0.1;
      if (tapTicks > 0) {
         tapTicks--;
         if (plan == Plan.PROTECTION) press(mc.options.backKey);
      } else if (plan == Plan.DAMAGE && falling && distance < 3.5) {
         // A sprinting hit cannot be a critical, so drift down without forward.
         mc.player.setSprinting(false);
      } else if (distance > ideal) {
         press(mc.options.forwardKey);
         press(mc.options.sprintKey);
      } else if (distance < ideal - 0.8) {
         press(mc.options.backKey);
      }
      if (strafe.isOn() && distance < 5.0) {
         if (--strafeTicks <= 0) {
            left = awayFromTheirView();
            strafeTicks = 7 + ThreadLocalRandom.current().nextInt(plan == Plan.COMBO ? 10 : 7);
         }
         if (mc.player.horizontalCollision || edge(left)) left = !left;
         if (!edge(left)) press(left ? mc.options.leftKey : mc.options.rightKey);
      }
      if (mc.player.horizontalCollision && mc.player.isOnGround()) mc.player.jump();
   }

   private boolean awayFromTheirView() {
      var look = target.getRotationVector();
      double yaw = Math.toRadians(mc.player.getYaw());
      double towardsLeft = look.x * Math.cos(yaw) + look.z * Math.sin(yaw);
      return Math.abs(towardsLeft) < 0.1 ? ThreadLocalRandom.current().nextBoolean() : towardsLeft < 0.0;
   }

   private boolean edge(boolean toLeft) {
      if (!mc.player.isOnGround()) return false;
      double yaw = Math.toRadians(mc.player.getYaw()), side = toLeft ? 0.9 : -0.9;
      BlockPos pos = BlockPos.ofFloored(mc.player.getX() + Math.cos(yaw) * side, mc.player.getY() - 0.5,
            mc.player.getZ() + Math.sin(yaw) * side);
      return mc.world.isAir(pos) && mc.world.isAir(pos.down()) && mc.world.isAir(pos.down(2));
   }

   /** Eats the best food in the hotbar when it is worth it. Returns true while eating. */
   private boolean eat(double distance, boolean move) {
      if (eatSlot >= 0) {
         ItemStack stack = mc.player.getInventory().getStack(eatSlot);
         if (--eatTicks <= 0 || stack.isEmpty() || stack.getCount() < eatCount) {
            stopEating();
            return false;
         }
      } else {
         float health = mc.player.getHealth() + mc.player.getAbsorptionAmount();
         int hunger = mc.player.getHungerManager().getFoodLevel();
         int slot = bestFood(health, hunger);
         if (slot < 0) return false;
         ItemStack stack = mc.player.getInventory().getStack(slot);
         boolean apple = golden(stack);
         // Golden apples are for low health. Other food keeps hunger high enough to sprint and regenerate.
         boolean needed = apple ? health <= 12.0F : hunger <= 6 || hunger < 18 && health < 18.0F;
         // Do not start in their face unless it is the only way to live.
         if (!needed || distance < 3.5 && !(apple && health <= 8.0F)) return false;
         eatSlot = slot;
         eatCount = stack.getCount();
         eatTicks = 50;
      }
      Combat.select(eatSlot);
      press(mc.options.useKey);
      if (move) press(mc.options.backKey);
      if (useModules.isOn()) {
         module("Auto Mace", false);
         module("Auto Crystal", false);
         AutoCrystalModule.aiDriven = false;
      }
      aiming = true;
      action = "Eating " + mc.player.getInventory().getStack(eatSlot).getName().getString();
      return true;
   }

   private void stopEating() {
      eatSlot = -1;
      eatTicks = 0;
   }

   private static boolean golden(ItemStack stack) {
      return stack.isOf(Items.GOLDEN_APPLE) || stack.isOf(Items.ENCHANTED_GOLDEN_APPLE);
   }

   /** Enchanted apple, then golden apple, then whatever food restores the most. Harmful food is never picked. */
   private int bestFood(float health, int hunger) {
      int best = -1;
      double bestScore = 0.0;
      for (int slot = 0; slot < 9; slot++) {
         ItemStack stack = mc.player.getInventory().getStack(slot);
         FoodComponent food = stack.get(DataComponentTypes.FOOD);
         if (food == null || stack.isOf(Items.ROTTEN_FLESH) || stack.isOf(Items.SPIDER_EYE) || stack.isOf(Items.POISONOUS_POTATO)
               || stack.isOf(Items.PUFFERFISH) || stack.isOf(Items.CHICKEN) || stack.isOf(Items.CHORUS_FRUIT)
               || stack.isOf(Items.SUSPICIOUS_STEW)) continue;
         // Normal food cannot be eaten on a full hunger bar.
         if (!golden(stack) && hunger >= 20) continue;
         double score = stack.isOf(Items.ENCHANTED_GOLDEN_APPLE) ? 1000.0 : stack.isOf(Items.GOLDEN_APPLE) ? 500.0
               : food.nutrition() + food.saturation();
         // Apples are kept for a fight that needs them; a hungry player at good health eats normal food.
         if (golden(stack) && health > 12.0F) continue;
         if (score > bestScore) {
            bestScore = score;
            best = slot;
         }
      }
      return best;
   }

   /** Jumps on a wind charge to open a mace fight from the ground. */
   private boolean windLaunch(double distance) {
      int slot = Combat.find(Items.WIND_CHARGE);
      if (slot < 0 || windWait > 0 || !mc.player.isOnGround() || mc.player.hurtTime > 0 || plan == Plan.PROTECTION
            || distance < 1.5 || distance > 5.0 || cooling(slot)) return false;
      // A roof would stop the jump and waste the charge.
      for (int up = 2; up <= 6; up++) {
         if (!mc.world.getBlockState(mc.player.getBlockPos().up(up)).isAir()) return false;
      }
      mc.player.jump();
      launching = true;
      windWait = 80;
      action = "Wind charge jump";
      return true;
   }

   /** Throws a pearl at an opponent who is far away, aiming the arc so it lands next to them. */
   private boolean pearl(double distance) {
      int slot = Combat.find(Items.ENDER_PEARL);
      if (slot < 0 || pearlWait > 0 || distance < pearlDistance.getValue() || !mc.player.isOnGround()
            || !mc.player.canSee(target) || cooling(slot)) return false;
      Vec3d eyes = mc.player.getEyePos();
      double dx = target.getX() - eyes.x, dz = target.getZ() - eyes.z;
      double flat = Math.hypot(dx, dz), rise = target.getY() + 0.5 - eyes.y;
      float pitch = pearlPitch(flat, rise);
      if (Float.isNaN(pitch)) return false;
      int previous = Combat.selected();
      float oldYaw = mc.player.getYaw(), oldPitch = mc.player.getPitch();
      mc.player.setYaw((float) (Math.toDegrees(Math.atan2(dz, dx)) - 90.0));
      mc.player.setPitch(pitch);
      Combat.select(slot);
      mc.interactionManager.interactItem(mc.player, Hand.MAIN_HAND);
      mc.player.swingHand(Hand.MAIN_HAND);
      Combat.select(previous);
      mc.player.setYaw(oldYaw);
      mc.player.setPitch(oldPitch);
      pearlWait = 60;
      action = "Pearl grapple";
      return true;
   }

   /** The flattest throw that reaches the point, or NaN when it is out of range. Pearl: 1.5 speed, 0.03 gravity. */
   private static float pearlPitch(double flat, double rise) {
      for (float pitch = 20.0F; pitch >= -45.0F; pitch -= 1.0F) {
         double radians = Math.toRadians(pitch);
         double forward = Math.cos(radians) * 1.5, up = -Math.sin(radians) * 1.5, x = 0.0, y = 0.0;
         for (int tick = 0; tick < 100 && x < flat; tick++) {
            x += forward;
            y += up;
            forward *= 0.99;
            up = up * 0.99 - 0.03;
         }
         if (x >= flat && y >= rise) return pitch;
      }
      return Float.NaN;
   }

   private boolean cooling(int slot) {
      return mc.player.getItemCooldownManager().isCoolingDown(mc.player.getInventory().getStack(slot));
   }

   private boolean obsidianNear() {
      BlockPos feet = target.getBlockPos();
      for (BlockPos pos : BlockPos.iterate(feet.add(-3, -2, -3), feet.add(3, 0, 3))) {
         if (mc.world.getBlockState(pos).isOf(Blocks.OBSIDIAN) || mc.world.getBlockState(pos).isOf(Blocks.BEDROCK)) return true;
      }
      return false;
   }

   private int findSword() {
      for (int slot = 0; slot < 9; slot++) {
         if (mc.player.getInventory().getStack(slot).isIn(ItemTags.SWORDS)) return slot;
      }
      return -1;
   }

   private LivingEntity pickTarget() {
      if (target != null && mc.world.getEntityById(target.getId()) == target && fits(target)) return target;
      LivingEntity best = null;
      for (var entity : mc.world.getEntities()) {
         if (entity instanceof LivingEntity living && fits(living)
               && (best == null || mc.player.distanceTo(living) < mc.player.distanceTo(best))) best = living;
      }
      return best;
   }

   private boolean fits(LivingEntity living) {
      return Combat.valid(living, targets.getSelected(), true, false) && mc.player.distanceTo(living) <= range.getValue();
   }

   @EventHandler
   private void onFrame(Render2DEvent event) {
      if (mc.player == null || mc.currentScreen != null || target == null || !target.isAlive()) {
         aim.reset();
         return;
      }
      if (aiming) {
         Vec3d point = target.getLerpedPos(mc.getRenderTickCounter().getTickProgress(true)).add(0.0, target.getHeight() * 0.65, 0.0);
         aim.aim(point, style.getSelected(), speed.floatValue(), smoothness.floatValue(), true);
      } else {
         aim.reset();
      }
      if (hud.isOn() && !mc.options.hudHidden) {
         String title = "PvP AI  " + (mode.equals("Auto") ? "Auto: " : "") + plan.name().charAt(0)
               + plan.name().substring(1).toLowerCase(java.util.Locale.ROOT) + (reason.isEmpty() ? "" : " (" + reason + ")");
         String detail = kit + "  -  " + action;
         int width = Math.max(mc.textRenderer.getWidth(title), mc.textRenderer.getWidth(detail)) + 10;
         var context = event.getContext();
         context.fill(4, 40, 4 + width, 64, 0xC00E0F17);
         context.fill(4, 40, 6, 64, 0xFF8B6CFF);
         context.drawText(mc.textRenderer, title, 10, 43, 0xFFF2F3FA, true);
         context.drawText(mc.textRenderer, detail, 10, 53, 0xFF9A9FB5, false);
      }
   }

   private void press(KeyBinding key) {
      key.setPressed(true);
      pressed.add(key);
   }

   private void release() {
      for (KeyBinding key : pressed) Keys.release(key);
      pressed.clear();
   }

   private void stopAll() {
      release();
      for (Module module : enabledByAi) module.setEnabled(false);
      enabledByAi.clear();
      AutoCrystalModule.aiDriven = false;
      stopEating();
      launching = false;
      counterTicks = 0;
      aim.reset();
   }

   private void module(String name, boolean wanted) {
      Module module = named(name);
      if (module == null) return;
      if (wanted && !module.isEnabled()) {
         module.setEnabled(true);
         enabledByAi.add(module);
      } else if (!wanted && enabledByAi.remove(module)) {
         module.setEnabled(false);
      }
   }

   private void pause(String name) {
      Module module = named(name);
      if (module != null && module.isEnabled()) {
         module.setEnabled(false);
         pausedByAi.add(module);
      }
   }

   private static Module named(String name) {
      for (Object module : JtuClient.INSTANCE.getModuleManager().getModules()) {
         if (((Module) module).getName().equals(name)) return (Module) module;
      }
      return null;
   }
}

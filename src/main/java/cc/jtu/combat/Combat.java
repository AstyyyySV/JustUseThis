package cc.jtu.combat;

import cc.jtu.FriendManager;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.decoration.ArmorStandEntity;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.AxeItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.HitResult;
import net.minecraft.world.RaycastContext;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

/** Small helpers shared by the combat modules. */
public final class Combat {
   private static final MinecraftClient mc = MinecraftClient.getInstance();

   private Combat() {}

   /** In a world, alive, no screen open, and on a world or server where the modules are allowed. */
   public static boolean ready() {
      return mc.player != null && mc.world != null && mc.interactionManager != null && mc.currentScreen == null
            && Access.allowed() && mc.player.isAlive() && !mc.player.isSpectator();
   }

   public static boolean weapon(ItemStack stack) {
      return stack.isIn(ItemTags.SWORDS) || stack.getItem() instanceof AxeItem || stack.isOf(Items.MACE);
   }

   /** First hotbar slot with the item, or -1. */
   public static int find(Item item) {
      for (int slot = 0; slot < 9; slot++) {
         if (mc.player.getInventory().getStack(slot).isOf(item)) return slot;
      }
      return -1;
   }

   public static int findAxe() {
      for (int slot = 0; slot < 9; slot++) {
         if (mc.player.getInventory().getStack(slot).getItem() instanceof AxeItem) return slot;
      }
      return -1;
   }

   public static int selected() {
      return mc.player.getInventory().getSelectedSlot();
   }

   public static void select(int slot) {
      if (slot >= 0 && slot < 9) mc.player.getInventory().setSelectedSlot(slot);
   }

   /** One hit right now. Combos such as the stun slam call it more than once in a tick. */
   public static void attack(Entity target) {
      if (!Access.allowed()) return;
      mc.interactionManager.attackEntity(mc.player, target);
      mc.player.swingHand(Hand.MAIN_HAND);
   }

   /** A sword hit: waits for Hit Select and never doubles the hit of another module in the same tick. */
   public static boolean swordAttack(LivingEntity target) {
      if (!Access.allowed() || CombatTracker.attackedThisTick() || !HitSelectModule.allows(target)) return false;
      attack(target);
      return true;
   }

   /** The entity the player's current rotation points at, tested against real hitboxes this tick. */
   public static LivingEntity lookingAt(double range, boolean throughWalls) {
      Vec3d eyes = mc.player.getEyePos();
      Vec3d end = eyes.add(mc.player.getRotationVector().multiply(range));
      LivingEntity best = null;
      double bestDistance = range * range + 0.001;
      for (Entity entity : mc.world.getEntities()) {
         if (entity == mc.player || !(entity instanceof LivingEntity living) || !living.isAlive()) continue;
         var box = entity.getBoundingBox().expand(entity.getTargetingMargin());
         Vec3d hit = box.contains(eyes) ? eyes : box.raycast(eyes, end).orElse(null);
         if (hit == null || eyes.squaredDistanceTo(hit) >= bestDistance) continue;
         if (!throughWalls && mc.world.raycast(new RaycastContext(eyes, hit, RaycastContext.ShapeType.COLLIDER,
               RaycastContext.FluidHandling.NONE, mc.player)).getType() != HitResult.Type.MISS) continue;
         best = living;
         bestDistance = eyes.squaredDistanceTo(hit);
      }
      return best;
   }

   public static boolean holdingSword() {
      return mc.player.getMainHandStack().isIn(ItemTags.SWORDS);
   }

   public static int findSword() {
      for (int slot = 0; slot < 9; slot++) {
         if (mc.player.getInventory().getStack(slot).isIn(ItemTags.SWORDS)) return slot;
      }
      return -1;
   }

   /** True while falling in a state where a hit counts as critical (sprint not considered). */
   public static boolean critFall() {
      return !mc.player.isOnGround() && mc.player.getVelocity().y < 0.0 && mc.player.fallDistance > 0.0 && canCrit();
   }

   public static boolean canCrit() {
      return !mc.player.isTouchingWater() && !mc.player.isClimbing() && !mc.player.hasVehicle()
            && !mc.player.getAbilities().flying && !mc.player.hasStatusEffect(StatusEffects.BLINDNESS);
   }

   /** Ticks until the attack bar is full again. */
   public static float chargeTicksLeft() {
      return (1.0F - mc.player.getAttackCooldownProgress(0.0F)) * mc.player.getAttackCooldownProgressPerTick();
   }

   /** Uses a hotbar item with the given pitch and goes back to the previous slot. */
   public static boolean useItem(Item item, float pitch) {
      int slot = find(item);
      if (slot < 0) return false;
      int previous = selected();
      float old = mc.player.getPitch();
      select(slot);
      mc.player.setPitch(pitch);
      mc.interactionManager.interactItem(mc.player, Hand.MAIN_HAND);
      mc.player.swingHand(Hand.MAIN_HAND);
      mc.player.setPitch(old);
      select(previous);
      return true;
   }

   /** Player inventory screen slot holding the item (main inventory or hotbar), or -1. */
   public static int screenSlot(Item item) {
      for (int slot = 0; slot < 36; slot++) {
         if (mc.player.getInventory().getStack(slot).isOf(item)) return slot < 9 ? 36 + slot : slot;
      }
      return -1;
   }

   /** Puts the item of that inventory screen slot on the chest (slot 6). */
   public static boolean equipChest(int screenSlot) {
      if (screenSlot < 0 || mc.player.currentScreenHandler != mc.player.playerScreenHandler) return false;
      int sync = mc.player.playerScreenHandler.syncId;
      mc.interactionManager.clickSlot(sync, screenSlot, 0, SlotActionType.PICKUP, mc.player);
      mc.interactionManager.clickSlot(sync, 6, 0, SlotActionType.PICKUP, mc.player);
      mc.interactionManager.clickSlot(sync, screenSlot, 0, SlotActionType.PICKUP, mc.player);
      return true;
   }

   /** mode: "Players", "Players + Mobs" or "All". */
   public static boolean valid(LivingEntity entity, String mode, boolean ignoreFriends, boolean ignoreInvisible) {
      if (entity == mc.player || !entity.isAlive() || !entity.isAttackable() || entity instanceof ArmorStandEntity) return false;
      if (ignoreInvisible && entity.isInvisible()) return false;
      if (entity instanceof PlayerEntity player) {
         return !player.isSpectator() && !player.isCreative() && !(ignoreFriends && FriendManager.testPlayerEntity(player));
      }
      return switch (mode) {
         case "All" -> true;
         case "Players + Mobs" -> entity instanceof MobEntity;
         default -> false;
      };
   }

   /** Distance from the eyes to the closest point of the hitbox. */
   public static double reach(Entity entity) {
      return Math.sqrt(entity.getBoundingBox().squaredMagnitude(mc.player.getEyePos()));
   }

   public static float[] rotationTo(Vec3d point) {
      Vec3d eyes = mc.player.getEyePos();
      double dx = point.x - eyes.x, dy = point.y - eyes.y, dz = point.z - eyes.z;
      float yaw = (float) (Math.toDegrees(Math.atan2(dz, dx)) - 90.0);
      float pitch = (float) -Math.toDegrees(Math.atan2(dy, Math.sqrt(dx * dx + dz * dz)));
      return new float[] {yaw, pitch};
   }

   /** Angle in degrees between the camera (horizontal) and the entity. */
   public static float yawDifference(Entity entity) {
      float[] to = rotationTo(entity.getBoundingBox().getCenter());
      return Math.abs(MathHelper.wrapDegrees(to[0] - mc.player.getYaw()));
   }

   /** Turns the camera towards the point, at most maxDegrees. */
   public static void turn(Vec3d point, float maxDegrees) {
      float[] to = rotationTo(point);
      float yaw = MathHelper.wrapDegrees(to[0] - mc.player.getYaw());
      float pitch = to[1] - mc.player.getPitch();
      mc.player.setYaw(mc.player.getYaw() + MathHelper.clamp(yaw, -maxDegrees, maxDegrees));
      mc.player.setPitch(MathHelper.clamp(mc.player.getPitch() + MathHelper.clamp(pitch, -maxDegrees, maxDegrees), -90.0F, 90.0F));
   }

   /**
    * True when the target's raised shield would stop a hit from here. Like the server: head yaw only, and someone right
    * above still counts as in front.
    */
   public static boolean shieldFacesUs(LivingEntity target) {
      double yaw = Math.toRadians(target.getHeadYaw());
      double dx = mc.player.getX() - target.getX(), dz = mc.player.getZ() - target.getZ();
      double length = Math.sqrt(dx * dx + dz * dz);
      if (length < 0.3) return true;
      return (-Math.sin(yaw) * dx + Math.cos(yaw) * dz) / length >= -0.05;
   }
}

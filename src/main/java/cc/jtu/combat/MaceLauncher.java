package cc.jtu.combat;

import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.network.packet.c2s.play.ClientCommandC2SPacket;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.util.math.MathHelper;

/**
 * ReMace: takes you back up after a smash and down onto the same opponent.
 * Elytra: the elytra goes on and opens in the same tick, rockets climb, then either a glide back down (Dive) with the
 * chestplate going on just before the hit, or the chestplate at the top and a straight fall (Drop).
 * The launcher only says where to look ({@link #yaw}/{@link #pitch}); the module turns there silently or visibly.
 */
public final class MaceLauncher {
   private enum Stage { IDLE, WIND, OPEN, CLIMB, DIVE, FALL }

   public record Options(double height, float climbAngle, int maxRockets, int rocketDelay, int timeout,
         boolean diveBoost, double hitRange) {}

   private static final MinecraftClient mc = MinecraftClient.getInstance();

   private Stage stage = Stage.IDLE;
   private LivingEntity chase;
   private boolean dive;
   private boolean boosted;
   private boolean swapped;
   private boolean steering;
   private float yaw;
   private float pitch;
   private int ticks;
   private int total;
   private int rockets;

   public boolean active() {
      return stage != Stage.IDLE;
   }

   /** On the way down without the elytra, ready to hit. */
   public boolean falling() {
      return stage == Stage.FALL;
   }

   /** True in the tick the elytra came off: the server still counts you as gliding, so a hit would be wasted. */
   public boolean justSwapped() {
      return swapped;
   }

   public LivingEntity chase() {
      return chase;
   }

   /** Whether this tick asks for a rotation. */
   public boolean steering() {
      return steering;
   }

   public float yaw() {
      return yaw;
   }

   public float pitch() {
      return pitch;
   }

   public String describe() {
      return switch (stage) {
         case WIND -> "Wind charge";
         case OPEN -> "Opening elytra";
         case CLIMB -> "Climbing";
         case DIVE -> "Diving";
         case FALL -> "Falling";
         default -> "";
      };
   }

   public static boolean canUseElytra() {
      return Combat.find(Items.FIREWORK_ROCKET) >= 0 && (wearingElytra() || Combat.screenSlot(Items.ELYTRA) >= 0);
   }

   /** method: "Auto", "Elytra", "Wind Charge" or "Wind Burst"; style: "Dive" or "Drop". */
   public void start(LivingEntity target, String method, String style, boolean hasWindBurst) {
      abort();
      boolean elytra = canUseElytra();
      if (method.equals("Auto")) method = hasWindBurst ? "Wind Burst" : elytra ? "Elytra" : "Wind Charge";
      chase = target;
      dive = style.equals("Dive");
      ticks = total = rockets = 0;
      boosted = false;
      stage = switch (method) {
         case "Wind Burst" -> Stage.FALL;
         case "Elytra" -> elytra ? Stage.OPEN : Stage.IDLE;
         default -> Combat.find(Items.WIND_CHARGE) >= 0 ? Stage.WIND : Stage.IDLE;
      };
      if (stage == Stage.IDLE) chase = null;
   }

   /** You are already gliding at someone: take over for the swap and the hit. */
   public void dive(LivingEntity target) {
      abort();
      chase = target;
      ticks = total = rockets = 0;
      boosted = true;
      stage = Stage.DIVE;
   }

   /** Stops wherever it is and puts the chestplate back if the launcher had the elytra on. */
   public void abort() {
      if (stage == Stage.CLIMB || stage == Stage.DIVE) equipChestplate();
      stage = Stage.IDLE;
      chase = null;
      swapped = false;
      steering = false;
   }

   public void tick(Options options) {
      swapped = false;
      steering = false;
      if (stage == Stage.IDLE) return;
      ticks++;
      if (++total > options.timeout() || chase == null || !chase.isAlive()) {
         abort();
         return;
      }
      float[] to = Combat.rotationTo(chase.getBoundingBox().getCenter());
      switch (stage) {
         case WIND -> {
            if (mc.player.isOnGround()) mc.player.jump();
            Combat.useItem(Items.WIND_CHARGE, 90.0F);
            next(Stage.FALL);
         }
         case OPEN -> {
            look(to[0], -options.climbAngle());
            if (mc.player.isOnGround()) {
               mc.player.jump();
               return;
            }
            if (!wearingElytra() && !equipElytra()) {
               abort();
               return;
            }
            if (mc.player.isGliding() || openElytra()) {
               next(Stage.CLIMB);
               rocket(options);
            } else if (ticks > 15) {
               equipChestplate();
               abort();
            }
         }
         case CLIMB -> {
            look(to[0], -options.climbAngle());
            if (!mc.player.isGliding() && !openElytra()) {
               abort();
               return;
            }
            boolean high = mc.player.getY() - chase.getY() >= options.height();
            boolean spent = rockets >= options.maxRockets() && ticks > 10 && mc.player.getVelocity().y < 0.1;
            if (high || spent) {
               if (dive) {
                  next(Stage.DIVE);
               } else {
                  equipChestplate();
                  swapped = true;
                  next(Stage.FALL);
               }
            } else if (rockets < options.maxRockets() && ticks >= options.rocketDelay()) {
               rocket(options);
            }
         }
         case DIVE -> {
            if (mc.player.isOnGround()) {
               abort();
               return;
            }
            look(to[0], to[1]);
            double distance = Combat.reach(chase);
            double speed = mc.player.getVelocity().length();
            if (options.diveBoost() && !boosted && distance > 18.0 && to[1] > 35.0F
                  && Math.abs(MathHelper.wrapDegrees(to[0] - SilentRotation.yaw())) < 10.0F) {
               Combat.useItem(Items.FIREWORK_ROCKET, to[1]);
               boosted = true;
            }
            // Take the elytra off early enough that the next tick is still inside hit range.
            if (distance <= options.hitRange() + speed * 1.6) {
               equipChestplate();
               swapped = true;
               next(Stage.FALL);
            }
         }
         case FALL -> {
            look(to[0], to[1]);
            if (mc.player.isOnGround() && ticks > 8) abort();
         }
         default -> {}
      }
   }

   private void rocket(Options options) {
      if (Combat.useItem(Items.FIREWORK_ROCKET, -options.climbAngle())) rockets++;
      else rockets = options.maxRockets();
      ticks = 1;
   }

   private void look(float toYaw, float toPitch) {
      yaw = toYaw;
      pitch = toPitch;
      steering = true;
   }

   private void next(Stage following) {
      stage = following;
      ticks = 0;
   }

   /** Starts gliding without going through the jump key, the same way the game does it. */
   private static boolean openElytra() {
      if (!mc.player.checkGliding()) return false;
      mc.player.networkHandler.sendPacket(new ClientCommandC2SPacket(mc.player, ClientCommandC2SPacket.Mode.START_FALL_FLYING));
      return true;
   }

   public static boolean wearingElytra() {
      return mc.player.getEquippedStack(EquipmentSlot.CHEST).isOf(Items.ELYTRA);
   }

   private static boolean equipElytra() {
      return equip(Combat.screenSlot(Items.ELYTRA));
   }

   /** Takes the elytra off: the mace only smashes when you are not gliding. */
   private static void equipChestplate() {
      if (!wearingElytra()) return;
      for (int slot = 0; slot < 36; slot++) {
         ItemStack stack = mc.player.getInventory().getStack(slot);
         if (stack.isIn(ItemTags.CHEST_ARMOR) && !stack.isOf(Items.ELYTRA)) {
            equip(slot < 9 ? 36 + slot : slot);
            return;
         }
      }
      int empty = mc.player.getInventory().getEmptySlot();
      if (empty >= 0) equip(empty < 9 ? 36 + empty : empty);
   }

   /** Swaps the chest slot with that inventory screen slot; a single click when it is in the hotbar. */
   private static boolean equip(int screenSlot) {
      if (screenSlot < 0 || mc.player.currentScreenHandler != mc.player.playerScreenHandler) return false;
      if (screenSlot >= 36) {
         mc.interactionManager.clickSlot(mc.player.playerScreenHandler.syncId, 6, screenSlot - 36, SlotActionType.SWAP, mc.player);
         return true;
      }
      return Combat.equipChest(screenSlot);
   }
}

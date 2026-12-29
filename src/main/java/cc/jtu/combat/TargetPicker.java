package cc.jtu.combat;

import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.Vec3d;

/** Chooses an opponent by priority and only changes its mind after the switch delay. */
public final class TargetPicker {
   public static final String[] PRIORITIES = {"Smart", "Closest", "Lowest Health", "Lowest Armor", "Looking At Me"};

   private static final MinecraftClient mc = MinecraftClient.getInstance();

   private LivingEntity current;
   private LivingEntity challenger;
   private int challengeTicks;
   private String listMode = "Off";
   private String names = "";

   /** listMode: "Off", "Only Listed" or "Ignore Listed"; names separated by commas. */
   public void list(String mode, String list) {
      listMode = mode;
      names = "," + list.toLowerCase(java.util.Locale.ROOT).replace(" ", "") + ",";
   }

   public void reset() {
      current = challenger = null;
   }

   public boolean fits(LivingEntity living, String targets, double range) {
      if (mc.world.getEntityById(living.getId()) != living || !Combat.valid(living, targets, true, false)
            || mc.player.distanceTo(living) > range) return false;
      if (listMode.equals("Off")) return true;
      boolean listed = names.contains("," + living.getName().getString().toLowerCase(java.util.Locale.ROOT) + ",");
      return listMode.equals("Only Listed") == listed;
   }

   public LivingEntity pick(String targets, double range, String priority, int switchDelay) {
      if (current != null && !fits(current, targets, range)) current = null;
      LivingEntity best = null;
      double bestScore = Double.MAX_VALUE;
      for (var entity : mc.world.getEntities()) {
         if (entity instanceof LivingEntity living && fits(living, targets, range)) {
            double score = score(living, priority);
            if (score < bestScore) {
               best = living;
               bestScore = score;
            }
         }
      }
      if (current == null) {
         current = best;
      } else if (best != current && bestScore < score(current, priority) - 0.75) {
         challengeTicks = best == challenger ? challengeTicks + 1 : 0;
         challenger = best;
         if (challengeTicks >= switchDelay) current = best;
      } else {
         challenger = null;
      }
      return current;
   }

   /** Lower is better. */
   private static double score(LivingEntity living, String priority) {
      double distance = mc.player.distanceTo(living);
      double health = living.getHealth() + living.getAbsorptionAmount();
      return switch (priority) {
         case "Closest" -> distance;
         case "Lowest Health" -> health + distance * 0.1;
         case "Lowest Armor" -> living.getArmor() + distance * 0.1;
         case "Looking At Me" -> facing(living) / 8.0 + distance * 0.2;
         default -> distance * 1.2 + health * 0.25 + facing(living) / 60.0 - (living instanceof PlayerEntity ? 3.0 : 0.0)
               - (living == CombatTracker.opponent() ? 2.0 : 0.0);
      };
   }

   /** Degrees between where they look and us. */
   public static double facing(LivingEntity living) {
      Vec3d to = mc.player.getEyePos().subtract(living.getEyePos()).normalize();
      return Math.toDegrees(Math.acos(Math.max(-1.0, Math.min(1.0, living.getRotationVector().dotProduct(to)))));
   }
}

package cc.mochi;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.Enchantments;
import net.minecraft.entity.attribute.EntityAttribute;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.util.math.Vec3d;

public class Vec3dAccess2 {
   public static double getX(Vec3d vec3d) {
      return vec3d.x;
   }

   public static RegistryKey<Enchantment> getKNOCKBACK() {
      return Enchantments.KNOCKBACK;
   }

   public static Vec3d getZERO() {
      return Vec3d.ZERO;
   }

   public static ClientPlayerEntity getPlayer(MinecraftClient minecraftClient) {
      return minecraftClient.player;
   }

   public static double getY(Vec3d vec3d) {
      return vec3d.y;
   }

   public static double getZ(Vec3d vec3d) {
      return vec3d.z;
   }

   public static RegistryEntry<EntityAttribute> getKNOCKBACK_RESISTANCE() {
      return EntityAttributes.KNOCKBACK_RESISTANCE;
   }

}

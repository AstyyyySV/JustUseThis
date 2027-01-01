package com.mathelord.eclipse.util;

import java.util.List;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;

public final class EntityEquipment {
   private static final List<EquipmentSlot> ARMOR_SLOTS = List.of(EquipmentSlot.FEET, EquipmentSlot.LEGS, EquipmentSlot.CHEST, EquipmentSlot.HEAD);

   private EntityEquipment() {
   }

   public static List<ItemStack> armorItems(LivingEntity entity) {
      return entity == null ? List.of() : ARMOR_SLOTS.stream().<ItemStack>map(entity::getEquippedStack).toList();
   }
}

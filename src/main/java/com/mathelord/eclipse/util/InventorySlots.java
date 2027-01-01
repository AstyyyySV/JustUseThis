package com.mathelord.eclipse.util;

import com.mathelord.eclipse.mixin.PlayerInventoryAccessor;
import net.minecraft.entity.player.PlayerInventory;

public final class InventorySlots {
   private InventorySlots() {
   }

   public static int selected(PlayerInventory inventory) {
      return ((PlayerInventoryAccessor)inventory).eclipse$getSelectedSlot();
   }

   public static void select(PlayerInventory inventory, int slot) {
      ((PlayerInventoryAccessor)inventory).eclipse$setSelectedSlot(slot);
   }
}

package com.mathelord.eclipse.mixin;

import net.minecraft.entity.player.PlayerInventory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin({PlayerInventory.class})
public interface PlayerInventoryAccessor {
   @Accessor("selectedSlot")
   int eclipse$getSelectedSlot();

   @Accessor("selectedSlot")
   void eclipse$setSelectedSlot(int var1);
}

package com.mathelord.eclipse.mixin;

import net.minecraft.screen.slot.Slot;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin({HandledScreen.class})
public interface HandledScreenAccessor {
   @Accessor("x")
   int eclipse$getX();

   @Accessor("y")
   int eclipse$getY();

   @Accessor("focusedSlot")
   Slot eclipse$getFocusedSlot();

   @Accessor("focusedSlot")
   void eclipse$setFocusedSlot(Slot var1);
}

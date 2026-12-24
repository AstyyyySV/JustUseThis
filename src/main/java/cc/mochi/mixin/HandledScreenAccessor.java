package cc.mochi.mixin;

import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.screen.slot.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin({HandledScreen.class})
public interface HandledScreenAccessor {
   @Invoker("method_64240(DD)Lnet/minecraft/class_1735;")
   Slot invokeGetSlotAt(double doubleValue, double doubleValue2);

   @Accessor("field_2787:Lnet/minecraft/class_1735;")
   Slot getFocusedSlot();

   @Accessor("field_2787:Lnet/minecraft/class_1735;")
   void setFocusedSlot(Slot slot);

   @Accessor("field_2800:I")
   int getY();

   @Accessor("field_2776:I")
   int getX();
}

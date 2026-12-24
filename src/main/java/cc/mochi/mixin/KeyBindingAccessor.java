package cc.mochi.mixin;

import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil.Key;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin({KeyBinding.class})
public interface KeyBindingAccessor {
   @Accessor("field_1661:I")
   int getTimesPressed();

   @Accessor("field_1655:Lnet/minecraft/class_3675$class_306;")
   Key getBoundKey();

   @Accessor("field_1661:I")
   void setTimesPressed(int intValue);
}

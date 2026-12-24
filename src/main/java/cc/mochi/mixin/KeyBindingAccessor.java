package cc.mochi.mixin;

import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil.Key;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin({KeyBinding.class})
public interface KeyBindingAccessor {
   @Accessor("timesPressed")
   int getTimesPressed();

   @Accessor("boundKey")
   Key getBoundKey();

   @Accessor("timesPressed")
   void setTimesPressed(int intValue);
}

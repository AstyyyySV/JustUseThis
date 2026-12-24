package cc.mochi.mixin;

import net.minecraft.block.BlockState;
import net.minecraft.block.FireBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin({FireBlock.class})
public interface FireBlockAccessor {
   @Invoker("method_10195(Lnet/minecraft/class_2680;)Z")
   boolean mochi$isFlammable(BlockState blockState);
}

package cc.mochi.mixin;

import net.minecraft.client.input.Input;
import net.minecraft.util.math.Vec2f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin({Input.class})
public interface InputAccessor {
   @Accessor("field_55868:Lnet/minecraft/class_241;")
   void setMovementVector(Vec2f vec2f);
}

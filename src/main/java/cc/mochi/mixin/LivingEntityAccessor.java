package cc.mochi.mixin;

import net.minecraft.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin({LivingEntity.class})
public interface LivingEntityAccessor {
   @Accessor("field_6273:I")
   void setTicksSinceLastAttack(int intValue);

   @Accessor("field_6228:I")
   void setJumpingCooldown(int intValue);
}

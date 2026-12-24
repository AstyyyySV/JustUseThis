package cc.mochi.mixin;

import net.minecraft.entity.projectile.PersistentProjectileEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin({PersistentProjectileEntity.class})
public interface PersistentProjectileAccessor {
   @Invoker("method_65059()Z")
   boolean mochi$isInGround();
}

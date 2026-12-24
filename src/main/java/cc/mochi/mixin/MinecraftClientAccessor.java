package cc.mochi.mixin;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.Mouse;
import net.minecraft.util.hit.HitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin({MinecraftClient.class})
public interface MinecraftClientAccessor {
   @Invoker("method_1583()V")
   void invokeDoItemUse();

   @Accessor("field_1752:I")
   void setItemUseCooldown(int intValue);

   @Invoker("method_1536()Z")
   boolean invokeDoAttack();

   @Accessor("field_1765:Lnet/minecraft/class_239;")
   void setCrosshairTarget(HitResult hitResult);

   @Accessor("field_1729:Lnet/minecraft/class_312;")
   Mouse getMouse();
}

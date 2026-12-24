package cc.mochi.mixin;

import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.RenderSetup;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin({RenderLayer.class})
public interface RenderLayerAccessor {
   @Accessor("field_64013:Lnet/minecraft/class_12247;")
   RenderSetup mochi$getRenderSetup();

   @Accessor("field_64011:Ljava/lang/String;")
   String mochi$getName();
}

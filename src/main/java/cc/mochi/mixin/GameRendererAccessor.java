package cc.mochi.mixin;

import net.minecraft.client.gui.render.GuiRenderer;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.render.fog.FogRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin({GameRenderer.class})
public interface GameRendererAccessor {
   @Accessor("field_60793:Lnet/minecraft/class_758;")
   FogRenderer getFogRenderer();

   @Accessor("field_59965:Lnet/minecraft/class_11228;")
   GuiRenderer getGuiRenderer();
}

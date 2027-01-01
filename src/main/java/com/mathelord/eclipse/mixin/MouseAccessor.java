package com.mathelord.eclipse.mixin;

import net.minecraft.client.Mouse;
import net.minecraft.client.input.MouseInput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin({Mouse.class})
public interface MouseAccessor {
   @Invoker("onMouseButton")
   void eclipse$onMouseButton(long window, MouseInput input, int action);
}

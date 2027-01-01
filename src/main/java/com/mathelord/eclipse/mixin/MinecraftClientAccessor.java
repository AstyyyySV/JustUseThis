package com.mathelord.eclipse.mixin;

import net.minecraft.client.MinecraftClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin({MinecraftClient.class})
public interface MinecraftClientAccessor {
   @Invoker("doAttack")
   boolean eclipse$doAttack();

   @Invoker("doItemUse")
   void eclipse$doItemUse();

   @Invoker("handleInputEvents")
   void eclipse$handleInputEvents();
}

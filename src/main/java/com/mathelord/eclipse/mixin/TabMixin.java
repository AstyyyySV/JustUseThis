package com.mathelord.eclipse.mixin;

import com.mathelord.eclipse.gui.EclipseManager;
import meteordevelopment.meteorclient.gui.GuiTheme;
import meteordevelopment.meteorclient.gui.tabs.Tab;
import meteordevelopment.meteorclient.gui.tabs.builtin.ModulesTab;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(
   value = {Tab.class},
   remap = false
)
public abstract class TabMixin {
   @Inject(
      method = {"openScreen"},
      at = {@At("HEAD")},
      cancellable = true,
      remap = false
   )
   private void eclipse$openModulesScreen(GuiTheme theme, CallbackInfo ci) {
      if (EclipseManager.isEnabled()) {
         if ((Object)this instanceof ModulesTab) {
            EclipseManager.openSelected(theme);
            ci.cancel();
         }
      }
   }
}

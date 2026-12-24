package dev.koth.mixin;

import cc.mochi.MenuScreen;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.GameMenuScreen;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A button in the pause menu that opens the client menu, for touch screens without a Right Shift key. */
@Mixin(GameMenuScreen.class)
public abstract class GameMenuScreenMixin extends Screen {
    protected GameMenuScreenMixin(Text title) { super(title); }

    @Inject(method = "init", at = @At("TAIL"))
    private void kothPort$menuButton(CallbackInfo ci) {
        addDrawableChild(ButtonWidget.builder(Text.literal("JustUseThis"), button -> MinecraftClient.getInstance().setScreen(new MenuScreen()))
            .dimensions(6, 6, 90, 20).build());
    }
}

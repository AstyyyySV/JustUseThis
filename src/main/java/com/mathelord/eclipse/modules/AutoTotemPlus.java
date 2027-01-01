package com.mathelord.eclipse.modules;

import com.mathelord.eclipse.EclipseAddon;
import com.mathelord.eclipse.hud.ModuleStatusReporter;
import com.mathelord.eclipse.mixin.HandledScreenAccessor;
import meteordevelopment.meteorclient.events.world.TickEvent.Pre;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.settings.BoolSetting.Builder;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.screen.slot.Slot;
import net.minecraft.item.Items;
import net.minecraft.client.gui.screen.ingame.HandledScreen;

public class AutoTotemPlus extends Module {
   private final SettingGroup sgGeneral = this.settings.getDefaultGroup();
   private final Setting<Boolean> requireEmptyOffhand = this.sgGeneral
      .add(
         ((Builder)((Builder)((Builder)new Builder().name("require-empty-offhand")).description("Only swap when offhand has no totem.")).defaultValue(true))
            .build()
      );
   private final Setting<Integer> cooldownMs = this.sgGeneral
      .add(
         ((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)new meteordevelopment.meteorclient.settings.IntSetting.Builder()
                     .name("cooldown-ms"))
                  .description("Minimum delay between swap attempts."))
               .defaultValue(300))
            .range(50, 2000)
            .sliderRange(100, 1000)
            .build()
      );
   private long nextSwapAt;

   public AutoTotemPlus() {
      super(EclipseAddon.ECLIPSE_CATEGORY, "autototem+", "Swaps a hovered totem to offhand when inventory is open.", new String[]{"auto-totem-plus"});
   }

   public void onActivate() {
      this.nextSwapAt = 0L;
      this.report("Ready", "open inventory", ModuleStatusReporter.StatusLevel.Info, 10);
   }

   public void onDeactivate() {
      ModuleStatusReporter.clear(this);
   }

   @EventHandler
   private void onTick(Pre event) {
      if (this.mc.player != null && this.mc.world != null && this.mc.interactionManager != null) {
         if (this.mc.currentScreen instanceof HandledScreen<?> screen) {
            Slot focused = ((HandledScreenAccessor)screen).eclipse$getFocusedSlot();
            if (focused == null || !focused.hasStack() || !focused.getStack().isOf(Items.TOTEM_OF_UNDYING)) {
               this.report("Hovering", "no totem", ModuleStatusReporter.StatusLevel.Waiting, 20);
            } else if ((Boolean)this.requireEmptyOffhand.get() && this.mc.player.getOffHandStack().isOf(Items.TOTEM_OF_UNDYING)) {
               this.report("Offhand", "already has totem", ModuleStatusReporter.StatusLevel.Info, 15);
            } else {
               long now = System.currentTimeMillis();
               if (now < this.nextSwapAt) {
                  this.report("Cooldown", Math.max(0L, this.nextSwapAt - now) + "ms", ModuleStatusReporter.StatusLevel.Waiting, 25);
               } else {
                  this.mc.interactionManager.clickSlot(screen.getScreenHandler().syncId, focused.id, 40, SlotActionType.SWAP, this.mc.player);
                  this.nextSwapAt = now + ((Integer)this.cooldownMs.get()).intValue();
                  this.report("Swapped", "totem -> offhand", ModuleStatusReporter.StatusLevel.Working, 70);
               }
            }
         } else {
            this.report("Ready", "open inventory", ModuleStatusReporter.StatusLevel.Info, 10);
         }
      }
   }

   private void report(String activity, String detail, ModuleStatusReporter.StatusLevel level, int priority) {
      ModuleStatusReporter.update(this, activity, detail, level, priority);
   }
}

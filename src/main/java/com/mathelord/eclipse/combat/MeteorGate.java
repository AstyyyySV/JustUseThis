package com.mathelord.eclipse.combat;

import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.systems.modules.Categories;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.systems.modules.Modules;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.client.MinecraftClient;

import java.util.ArrayList;

/** Meteor's own Combat and Movement modules (Flight, Speed, KillAura...) follow the same rule as Eclipse's combat. */
public final class MeteorGate {
   @EventHandler
   private void onTick(TickEvent.Pre event) {
      if (MinecraftClient.getInstance().player == null || Access.allowed()) return;
      for (Module module : new ArrayList<>(Modules.get().getActive())) {
         if (module.category == Categories.Combat || module.category == Categories.Movement) {
            module.warning("Blocked: only your own world, as OP, or a server without other players.");
            module.toggle();
         }
      }
   }
}

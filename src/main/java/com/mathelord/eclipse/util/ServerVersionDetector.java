package com.mathelord.eclipse.util;

import com.mathelord.eclipse.EclipseAddon;
import meteordevelopment.meteorclient.MeteorClient;
import meteordevelopment.meteorclient.events.game.GameJoinedEvent;
import meteordevelopment.meteorclient.events.world.TickEvent.Post;
import meteordevelopment.meteorclient.utils.player.ChatUtils;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.entity.attribute.EntityAttribute;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.registry.entry.RegistryEntry;

public class ServerVersionDetector {
   private static final double ATTACK_SPEED_18_THRESHOLD = 16.0;
   private static final int MAX_CHECK_TICKS = 40;
   private static final ServerVersionDetector INSTANCE = new ServerVersionDetector();
   private int ticksRemaining = 0;
   private boolean combat18 = false;

   public static void init() {
      MeteorClient.EVENT_BUS.subscribe(INSTANCE);
   }

   public static boolean is18Combat() {
      return INSTANCE.combat18;
   }

   @EventHandler
   private void onGameJoined(GameJoinedEvent event) {
      this.combat18 = false;
      this.ticksRemaining = 40;
      EclipseAddon.LOG.info("[Eclipse][debug] GameJoinedEvent received, starting combat detection.");
   }

   @EventHandler
   private void onTick(Post event) {
      if (this.ticksRemaining > 0) {
         MinecraftClient mc = MinecraftClient.getInstance();
         if (mc.player != null) {
            RegistryEntry<EntityAttribute> attackSpeedAttribute = attackSpeedAttribute();
            if (attackSpeedAttribute == null) {
               this.ticksRemaining = 0;
               EclipseAddon.LOG.warn("[Eclipse] Combat version detection skipped: attack speed attribute is unavailable.");
            } else {
               double attackSpeed = mc.player.getAttributeValue(attackSpeedAttribute);
               EclipseAddon.LOG.info("[Eclipse][debug] tick {} attack speed = {}", 40 - this.ticksRemaining, attackSpeed);
               if (attackSpeed > 16.0) {
                  this.combat18 = true;
               } else if (--this.ticksRemaining > 0) {
                  return;
               }

               this.ticksRemaining = 0;
               if (this.combat18) {
                  EclipseAddon.LOG.info("[Eclipse] Combat: 1.8 (no attack cooldown, attack speed: {})", attackSpeed);
                  ChatUtils.info("1.8 version detected. Don't use ViaFabricPlus.", new Object[0]);
               } else {
                  EclipseAddon.LOG.info("[Eclipse] Combat: 1.9+ (attack cooldown active, attack speed: {})", attackSpeed);
                  ChatUtils.info("1.9+ version detected. Don't use ViaFabricPlus.", new Object[0]);
               }
            }
         }
      }
   }

   private static RegistryEntry<EntityAttribute> attackSpeedAttribute() {
      return EntityAttributes.ATTACK_SPEED;
   }
}

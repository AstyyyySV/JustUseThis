package com.mathelord.eclipse.modules;

import com.mathelord.eclipse.EclipseAddon;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import java.util.Map.Entry;
import java.util.concurrent.ConcurrentHashMap;
import meteordevelopment.meteorclient.events.entity.player.AttackEntityEvent;
import meteordevelopment.meteorclient.events.packets.PacketEvent.Receive;
import meteordevelopment.meteorclient.events.world.TickEvent.Post;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.settings.StringSetting.Builder;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.network.packet.s2c.play.EntityStatusS2CPacket;
import net.minecraft.client.network.ClientPlayNetworkHandler;

public class AutoGG extends Module {
   private final SettingGroup sgGeneral = this.settings.getDefaultGroup();
   private final Setting<String> message = this.sgGeneral
      .add(((Builder)((Builder)((Builder)new Builder().name("message")).description("Message to send after killing a player.")).defaultValue("GG")).build());
   private final Setting<Integer> window = this.sgGeneral
      .add(
         ((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)new meteordevelopment.meteorclient.settings.IntSetting.Builder()
                     .name("window"))
                  .description("Seconds after attacking a player to react to their death."))
               .defaultValue(5))
            .min(1)
            .sliderRange(1, 15)
            .build()
      );
   private final Map<UUID, Long> recentAttacks = new ConcurrentHashMap<>();

   public AutoGG() {
      super(EclipseAddon.ECLIPSE_CATEGORY, "auto-gg", "Automatically says GG when you kill a player.");
   }

   public void onActivate() {
      this.recentAttacks.clear();
   }

   public void onDeactivate() {
      this.recentAttacks.clear();
   }

   @EventHandler
   private void onAttack(AttackEntityEvent event) {
      if (event.entity instanceof PlayerEntity player) {
         if (player != this.mc.player) {
            this.recentAttacks.put(player.getUuid(), System.currentTimeMillis());
         }
      }
   }

   @EventHandler
   private void onPacket(Receive event) {
      if (event.packet instanceof EntityStatusS2CPacket packet) {
         if (this.mc.world != null) {
            if (packet.getStatus() == 3) {
               if (packet.getEntity(this.mc.world) instanceof PlayerEntity player) {
                  if (player != this.mc.player) {
                     Long timestamp = this.recentAttacks.remove(player.getUuid());
                     if (timestamp != null) {
                        long elapsed = System.currentTimeMillis() - timestamp;
                        if (elapsed <= ((Integer)this.window.get()).intValue() * 1000L) {
                           this.sendMessage();
                        }
                     }
                  }
               }
            }
         }
      }
   }

   @EventHandler
   private void onTick(Post event) {
      if (!this.recentAttacks.isEmpty()) {
         long cutoff = System.currentTimeMillis() - ((Integer)this.window.get()).intValue() * 1000L;
         Iterator<Entry<UUID, Long>> iterator = this.recentAttacks.entrySet().iterator();

         while (iterator.hasNext()) {
            Entry<UUID, Long> entry = iterator.next();
            if (entry.getValue() < cutoff) {
               iterator.remove();
            }
         }
      }
   }

   private void sendMessage() {
      ClientPlayNetworkHandler networkHandler = this.mc.getNetworkHandler();
      if (networkHandler != null) {
         String value = ((String)this.message.get()).trim();
         if (!value.isEmpty()) {
            networkHandler.sendChatMessage(value);
         }
      }
   }
}

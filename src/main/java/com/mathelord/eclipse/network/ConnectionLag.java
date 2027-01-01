package com.mathelord.eclipse.network;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedDeque;
import meteordevelopment.meteorclient.MeteorClient;
import meteordevelopment.meteorclient.events.packets.PacketEvent.Receive;
import meteordevelopment.meteorclient.events.world.TickEvent.Post;
import meteordevelopment.meteorclient.events.world.TickEvent.Pre;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.entity.Entity;
import net.minecraft.world.World;
import net.minecraft.util.math.Vec3d;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.s2c.play.EntityS2CPacket;

public final class ConnectionLag {
   private static final ConnectionLag INSTANCE = new ConnectionLag();
   private static final long DEFAULT_TTL_MS = 1000L;
   private static final int MAX_HELD_PACKETS = 8192;
   private static final double DELTA_PER_BLOCK = 4096.0;
   private final Map<Object, ConnectionLag.Request> requests = new ConcurrentHashMap<>();
   private final ConcurrentLinkedDeque<ConnectionLag.HeldPacket> held = new ConcurrentLinkedDeque<>();
   private volatile int effectiveLatencyMs;
   private volatile boolean forceFlush;

   private ConnectionLag() {
   }

   public static ConnectionLag get() {
      return INSTANCE;
   }

   public void request(Object owner, int latencyMs) {
      this.request(owner, latencyMs, 1000L);
   }

   public void request(Object owner, int latencyMs, long ttlMs) {
      if (owner != null) {
         if (latencyMs > 0 && ttlMs > 0L) {
            this.requests.put(owner, new ConnectionLag.Request(latencyMs, System.currentTimeMillis() + ttlMs));
            this.recomputeLatency();
         } else {
            this.release(owner);
         }
      }
   }

   public void requestAndHold(Receive event, Object owner, int latencyMs, long ttlMs) {
      if (event != null) {
         if (owner != null) {
            this.request(owner, latencyMs, ttlMs);
            if (latencyMs > 0 && ttlMs > 0L && !event.isCancelled()) {
               if (MeteorClient.mc.getNetworkHandler() == null) {
                  this.held.clear();
               } else {
                  event.cancel();
                  this.enqueue(event.packet, System.currentTimeMillis() + latencyMs);
               }
            }
         }
      }
   }

   public void release(Object owner) {
      if (owner != null && this.requests.remove(owner) != null) {
         this.recomputeLatency();
      }
   }

   public boolean isLagging() {
      return this.effectiveLatencyMs > 0;
   }

   public int latencyMs() {
      return this.effectiveLatencyMs;
   }

   public Vec3d heldDisplacement(int entityId) {
      double x = 0.0;
      double y = 0.0;
      double z = 0.0;

      for (ConnectionLag.HeldPacket packet : this.held) {
         if (packet.entityId == entityId) {
            x += packet.deltaX;
            y += packet.deltaY;
            z += packet.deltaZ;
         }
      }

      return new Vec3d(x, y, z);
   }

   @EventHandler
   private void onTickPre(Pre event) {
      this.pruneExpired();
   }

   @EventHandler
   private void onPacketReceive(Receive event) {
      if (MeteorClient.mc.getNetworkHandler() == null) {
         this.held.clear();
      } else {
         int delay = this.effectiveLatencyMs;
         if (delay > 0) {
            event.cancel();
            this.enqueue(event.packet, System.currentTimeMillis() + delay);
         }
      }
   }

   @EventHandler
   private void onTickPost(Post event) {
      if (MeteorClient.mc.getNetworkHandler() == null) {
         this.flush();
      } else {
         long now = System.currentTimeMillis();
         boolean releaseEverything = this.effectiveLatencyMs <= 0 || this.forceFlush;
         this.forceFlush = false;

         ConnectionLag.HeldPacket packet;
         while ((packet = this.held.peekFirst()) != null && (releaseEverything || packet.releaseAtMs <= now)) {
            this.held.pollFirst();
            this.apply(packet.packet);
         }
      }
   }

   private void enqueue(Packet<?> packet, long releaseAtMs) {
      int entityId = -1;
      double deltaX = 0.0;
      double deltaY = 0.0;
      double deltaZ = 0.0;
      if (packet instanceof EntityS2CPacket move && move.isPositionChanged()) {
         World world = MeteorClient.mc.world;
         Entity entity = world != null ? move.getEntity(world) : null;
         if (entity != null) {
            entityId = entity.getId();
            deltaX = move.getDeltaX() / 4096.0;
            deltaY = move.getDeltaY() / 4096.0;
            deltaZ = move.getDeltaZ() / 4096.0;
         }
      }

      this.held.addLast(new ConnectionLag.HeldPacket(packet, entityId, releaseAtMs, deltaX, deltaY, deltaZ));
      if (this.held.size() > 8192) {
         this.forceFlush = true;
      }
   }

   private void pruneExpired() {
      if (!this.requests.isEmpty()) {
         long now = System.currentTimeMillis();
         if (this.requests.values().removeIf(request -> request.expiresAtMs <= now)) {
            this.recomputeLatency();
         }
      }
   }

   private void recomputeLatency() {
      int max = 0;

      for (ConnectionLag.Request request : this.requests.values()) {
         if (request.latencyMs > max) {
            max = request.latencyMs;
         }
      }

      this.effectiveLatencyMs = max;
   }

   private void flush() {
      if (MeteorClient.mc.getNetworkHandler() == null) {
         this.held.clear();
      } else {
         ConnectionLag.HeldPacket packet;
         while ((packet = this.held.pollFirst()) != null) {
            this.apply(packet.packet);
         }
      }
   }

   private void apply(Packet<?> packet) {
      if (MeteorClient.mc.getNetworkHandler() != null) {
         ((net.minecraft.network.packet.Packet<net.minecraft.network.listener.ClientPlayPacketListener>)packet).apply(MeteorClient.mc.getNetworkHandler());
      }
   }

   private record HeldPacket(Packet<?> packet, int entityId, long releaseAtMs, double deltaX, double deltaY, double deltaZ) {
   }

   private record Request(int latencyMs, long expiresAtMs) {
   }
}

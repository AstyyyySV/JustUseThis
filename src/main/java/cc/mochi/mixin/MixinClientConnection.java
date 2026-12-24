package cc.mochi.mixin;

import cc.mochi.OutgoingPacketQueue;
import cc.mochi.IncomingPacketQueue;
import cc.mochi.MochiClient;
import cc.mochi.event.impl.network.DisconnectEvent;
import cc.mochi.event.impl.network.PacketEvent;
import cc.mochi.event.types.TransferOrder;
import io.netty.channel.ChannelFutureListener;
import io.netty.channel.ChannelHandlerContext;
import net.minecraft.network.ClientConnection;
import net.minecraft.network.listener.PacketListener;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.state.NetworkState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({ClientConnection.class})
public class MixinClientConnection {
   @Inject(
      method = {"Lnet/minecraft/class_2535;method_10759(Lnet/minecraft/class_2596;Lnet/minecraft/class_2547;)V"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private static void captureHeldInbound(Packet<?> packet, PacketListener listener, CallbackInfo ci) {
      if (MochiClient.INSTANCE != null) {
         if (IncomingPacketQueue.getINSTANCE().testPacketListener(listener, packet)) {
            ci.cancel();
         }
      }
   }

   @Unique
   private static void postPacketEvent(Packet<?> packet, TransferOrder order, CallbackInfo ci) {
      if (MochiClient.INSTANCE != null) {
         PacketEvent packetEvent = new PacketEvent(packet, order);
         MochiClient.INSTANCE.getMochiEventBus().post(packetEvent);
         if (packetEvent.isCancelled()) {
            ci.cancel();
         }
      }
   }

   @Inject(
      method = {"Lnet/minecraft/class_2535;method_10770(Lio/netty/channel/ChannelHandlerContext;Lnet/minecraft/class_2596;)V"},
      at = {@At(
         value = "INVOKE",
         target = "Lnet/minecraft/class_2535;method_10759(Lnet/minecraft/class_2596;Lnet/minecraft/class_2547;)V"
      )},
      cancellable = true
   )
   private static void receivePacketEventInject(ChannelHandlerContext channelHandlerContext, Packet<?> packet, CallbackInfo ci) {
      postPacketEvent(packet, TransferOrder.RECEIVE, ci);
   }

   @Inject(
      method = {"Lnet/minecraft/class_2535;method_36942(Lnet/minecraft/class_2596;Lio/netty/channel/ChannelFutureListener;Z)V"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void sendPacketEventInject(Packet<?> packet, ChannelFutureListener callbacks, boolean flush, CallbackInfo ci) {
      postPacketEvent(packet, TransferOrder.SEND, ci);
   }

   @Inject(
      method = {"Lnet/minecraft/class_2535;method_52906(Lnet/minecraft/class_2596;Lio/netty/channel/ChannelFutureListener;Z)V"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void holdOutboundInject(Packet<?> packet, ChannelFutureListener callbacks, boolean flush, CallbackInfo ci) {
      if (OutgoingPacketQueue.getINSTANCE2().testClientConnection2((ClientConnection)(Object)this, packet, callbacks, flush)) {
         ci.cancel();
      }
   }

   @Inject(
      method = {"Lnet/minecraft/class_2535;method_56329(Lnet/minecraft/class_9127;)V"},
      at = {@At("HEAD")}
   )
   private void releaseHeldBeforeTransitionInject(NetworkState<?> state, CallbackInfo ci) {
      OutgoingPacketQueue.getINSTANCE2().updateStateForClientConnection((ClientConnection)(Object)this);
   }

   @Inject(
      method = {"Lnet/minecraft/class_2535;method_10768()V"},
      at = {@At("HEAD")}
   )
   private void handleDisconnectionInject(CallbackInfo ci) {
      OutgoingPacketQueue.getINSTANCE2().updateState3();
      if (MochiClient.INSTANCE != null) {
         MochiClient.INSTANCE.getMochiEventBus().post(new DisconnectEvent());
      }
   }
}

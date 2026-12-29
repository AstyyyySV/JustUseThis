package cc.jtu;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;

public class JtuClientAccess2 {
   public static ClientPlayerEntity getPlayer(MinecraftClient minecraftClient) {
      return minecraftClient.player;
   }

   public static JtuClient getINSTANCE() {
      return JtuClient.INSTANCE;
   }

}

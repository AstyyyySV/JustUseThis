package cc.mochi;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.component.ComponentType;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.PotionContentsComponent;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;

public class PotionItemAccess {
   public static ItemStack getEMPTY() {
      return ItemStack.EMPTY;
   }

   public static Item getSPLASH_POTION() {
      return Items.SPLASH_POTION;
   }

   public static ComponentType<PotionContentsComponent> getPOTION_CONTENTS() {
      return DataComponentTypes.POTION_CONTENTS;
   }

   public static AnchorAvailability getREADY() {
      return AnchorAvailability.READY;
   }

   public static Item getAIR() {
      return Items.AIR;
   }

   public static AnchorAvailability getEMPTY2() {
      return AnchorAvailability.EMPTY;
   }

   public static ComponentType<Boolean> getENCHANTMENT_GLINT_OVERRIDE() {
      return DataComponentTypes.ENCHANTMENT_GLINT_OVERRIDE;
   }

   public static ClientPlayerEntity getPlayer(MinecraftClient minecraftClient) {
      return minecraftClient.player;
   }

   public static Item getPOTION() {
      return Items.POTION;
   }

   public static Item getLINGERING_POTION() {
      return Items.LINGERING_POTION;
   }

   public static AnchorAvailability getMISSING() {
      return AnchorAvailability.MISSING;
   }
}

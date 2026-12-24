package cc.mochi;

import net.minecraft.item.Item;
import net.minecraft.registry.DefaultedRegistry;
import net.minecraft.registry.Registries;

public class RegistriesAccess {
   public static DefaultedRegistry<Item> getITEM() {
      return Registries.ITEM;
   }

}

package cc.jtu;

import net.minecraft.entity.Entity;

@FunctionalInterface
public interface EntityFlagProvider {
   int flags(Entity entity);
}

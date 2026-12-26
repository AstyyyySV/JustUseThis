package cc.jtu;

import net.minecraft.entity.Entity;

public interface AttackTargetBlocker {
   boolean shouldBlockAttackTarget(Entity entity);
}

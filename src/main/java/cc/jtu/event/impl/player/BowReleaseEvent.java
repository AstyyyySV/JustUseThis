package cc.jtu.event.impl.player;

import cc.jtu.event.types.Event;
import net.minecraft.entity.player.PlayerEntity;

public record BowReleaseEvent(PlayerEntity player) implements Event {
}

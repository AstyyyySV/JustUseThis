package cc.jtu.event.impl.input;

import cc.jtu.event.types.Event;

public record KeyInputEvent(int key, int action) implements Event {
}

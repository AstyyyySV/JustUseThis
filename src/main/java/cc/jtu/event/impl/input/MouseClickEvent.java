package cc.jtu.event.impl.input;

import cc.jtu.event.types.Event;

public record MouseClickEvent(int button, int action, int mods) implements Event {
}

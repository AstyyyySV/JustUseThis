package cc.jtu.event.impl.combat;

import cc.jtu.event.types.Event;

public class TriggerBotReadyEvent implements Event {
   private boolean cancelled = false;

   public void setCancelled(boolean cancelled2) {
      this.cancelled = cancelled2;
   }

   public boolean isCancelled() {
      return this.cancelled;
   }
}

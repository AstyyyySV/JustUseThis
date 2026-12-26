package cc.jtu.event.impl.combat;

import cc.jtu.event.types.Event;

public class ShieldDrainEvent implements Event {
   private boolean active = false;

   public void setActive(boolean active2) {
      this.active = active2;
   }

   public boolean isActive() {
      return this.active;
   }
}

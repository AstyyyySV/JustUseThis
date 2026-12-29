package cc.jtu.event.impl.combat;

import cc.jtu.event.types.Event;

public class TriggerBotCooldownEvent implements Event {
   private double threshold;

   public TriggerBotCooldownEvent(double threshold2) {
      this.threshold = threshold2;
   }

   public void setThreshold(double threshold2) {
      this.threshold = threshold2;
   }

   public double getThreshold() {
      return this.threshold;
   }
}

package cc.mochi;

class WidgetAnimation {
   float current;
   EasingType easing;
   long startedAtMillis;

   float start;
   float target;

   WidgetAnimation(float floatValue, float target2, EasingType easing2) {
      this.current = floatValue;
      this.start = floatValue;
      this.target = target2;
      this.startedAtMillis = System.currentTimeMillis();
      this.easing = easing2;
   }
}

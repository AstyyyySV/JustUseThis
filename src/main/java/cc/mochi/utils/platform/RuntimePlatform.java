package cc.mochi.utils.platform;

public enum RuntimePlatform {
   DESKTOP,

   MOBILE;

   private static RuntimePlatform[] $values() {
      return new RuntimePlatform[]{DESKTOP, MOBILE};
   }
}

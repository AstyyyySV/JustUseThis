package cc.mochi.utils.platform;

import java.util.Locale;

public final class PlatformDetector {
   public static final String OVERRIDE_PROPERTY = "mochi.platform";

   private PlatformDetector() {
   }

   private static PlatformDecision mobile(String string) {
      return new PlatformDecision(RuntimePlatform.MOBILE, string);
   }

   private static String lower(String string) {
      return string == null ? "" : string.toLowerCase(Locale.ROOT);
   }

   public static PlatformDecision detect(PlatformSnapshot platformSnapshot) {
      String string = lower(platformSnapshot.property("mochi.platform").trim());
      if ("mobile".equals(string)) {
         return new PlatformDecision(RuntimePlatform.MOBILE, "forced by -Dmochi.platform=mobile");
      } else if ("desktop".equals(string)) {
         return new PlatformDecision(RuntimePlatform.DESKTOP, "forced by -Dmochi.platform=desktop");
      } else if ("true".equalsIgnoreCase(platformSnapshot.property("cyemer.force.vanilla"))
         || platformSnapshot.existingFiles().contains("cyemer_force_vanilla")
         || platformSnapshot.existingFiles().contains("cyemer_force_vanilla.txt")) {
         return mobile("legacy vanilla-input marker");
      } else if (platformSnapshot.hasEnvironment("POJAVEXEC_EGL")) {
         return mobile("POJAVEXEC_EGL environment variable");
      } else if (platformSnapshot.hasEnvironment("POJAV_RENDERER")) {
         return mobile("POJAV_RENDERER environment variable");
      } else if (platformSnapshot.jnaAndroid()) {
         return mobile("JNA Android platform");
      } else {
         String string2 = lower(platformSnapshot.property("java.vendor") + " " + platformSnapshot.property("java.vm.vendor") + " " + platformSnapshot.property("java.runtime.name"));
         if (string2.contains("android")) {
            return mobile("Android JVM vendor");
         } else {
            String string3 = lower(platformSnapshot.property("java.vm.name"));
            if (!string3.contains("dalvik") && !string3.equals("art") && !string3.startsWith("art ")) {
               String string4 = lower(platformSnapshot.property("user.home") + " " + platformSnapshot.property("java.home") + " " + platformSnapshot.environment("HOME"));
               if (!string4.contains("/storage/emulated") && !string4.contains("/data/user") && !string4.contains("/data/data") && !string4.contains("/system/framework")) {
                  String string5 = lower(platformSnapshot.property("os.name"));
                  String string6 = lower(platformSnapshot.property("os.arch"));
                  boolean booleanValue = string5.contains("linux") && (string6.equals("aarch64") || string6.startsWith("arm"));
                  boolean booleanValue2 = platformSnapshot.hasProperty("android.os.Build.VERSION") || platformSnapshot.hasEnvironment("ANDROID_ROOT") || platformSnapshot.hasEnvironment("ANDROID_DATA");
                  if (booleanValue && booleanValue2) {
                     return mobile("Linux ARM Android marker");
                  } else {
                     String string7 = string.isEmpty() ? "" : "; ignored invalid override '" + string + "'";
                     return new PlatformDecision(RuntimePlatform.DESKTOP, "desktop runtime" + string7);
                  }
               } else {
                  return mobile("Android storage path");
               }
            } else {
               return mobile("Android virtual machine");
            }
         }
      }
   }
}

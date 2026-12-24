package cc.mochi.utils.platform;

import com.sun.jna.Platform;
import java.io.File;
import java.util.HashMap;
import java.util.HashSet;
import org.slf4j.Logger;
import org.slf4j.helpers.NOPLogger;

public final class PlatformService {
   private static final Logger LOGGER = NOPLogger.NOP_LOGGER;

   private static final PlatformDecision DECISION = detectRuntime();

   private static PlatformDecision detectRuntime() {
      HashMap hashMap = new HashMap();
      String[] stringArray = new String[]{
         "mochi.platform",
         "cyemer.force.vanilla",
         "java.vendor",
         "java.vm.vendor",
         "java.runtime.name",
         "java.vm.name",
         "user.home",
         "java.home",
         "os.name",
         "os.arch",
         "android.os.Build.VERSION"
      };

      for (String string : stringArray) {
         try {
            String property = System.getProperty(string);
            if (property != null) {
               hashMap.put(string, property);
            }
         } catch (SecurityException failure) {
         }
      }

      HashMap hashMap2 = new HashMap();

      for (String string2 : new String[]{"POJAVEXEC_EGL", "POJAV_RENDERER", "HOME", "ANDROID_ROOT", "ANDROID_DATA"}) {
         try {
            String string3 = System.getenv(string2);
            if (string3 != null) {
               hashMap2.put(string2, string3);
            }
         } catch (SecurityException failure2) {
         }
      }

      HashSet hashSet = new HashSet();

      for (String string4 : new String[]{"cyemer_force_vanilla", "cyemer_force_vanilla.txt"}) {
         try {
            if (new File(string4).isFile()) {
               hashSet.add(string4);
            }
         } catch (SecurityException failure3) {
         }
      }

      boolean android = false;

      try {
         android = Platform.isAndroid();
      } catch (Throwable failure4) {
      }

      PlatformDecision platformDecision = PlatformDetector.detect(new PlatformSnapshot(hashMap, hashMap2, hashSet, android));
      LOGGER.info("Selected {} platform ({})", platformDecision.platform().name().toLowerCase(), platformDecision.reason());
      return platformDecision;
   }

   public static RuntimePlatform platform() {
      return DECISION.platform();
   }

   private PlatformService() {
   }

   public static boolean isMobile() {
      return platform() == RuntimePlatform.MOBILE;
   }

   public static PlatformDecision decision() {
      return DECISION;
   }
}

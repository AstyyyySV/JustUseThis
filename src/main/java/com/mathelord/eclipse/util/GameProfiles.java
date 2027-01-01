package com.mathelord.eclipse.util;

import com.mojang.authlib.GameProfile;
import java.lang.reflect.Method;
import java.util.UUID;

public final class GameProfiles {
   private GameProfiles() {
   }

   public static UUID id(GameProfile profile) {
      return call(profile, "getId", "id") instanceof UUID uuid ? uuid : null;
   }

   public static String name(GameProfile profile) {
      return call(profile, "getName", "name") instanceof String name ? name : "";
   }

   private static Object call(GameProfile profile, String legacyName, String recordName) {
      if (profile == null) {
         return null;
      } else {
         try {
            Method method = profile.getClass().getMethod(legacyName);
            return method.invoke(profile);
         } catch (ReflectiveOperationException var6) {
            try {
               Method methodx = profile.getClass().getMethod(recordName);
               return methodx.invoke(profile);
            } catch (ReflectiveOperationException var5) {
               return null;
            }
         }
      }
   }
}

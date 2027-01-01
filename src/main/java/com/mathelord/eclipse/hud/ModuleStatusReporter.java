package com.mathelord.eclipse.hud;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import meteordevelopment.meteorclient.systems.modules.Module;

public final class ModuleStatusReporter {
   private static final Map<String, ModuleStatusReporter.StatusEntry> ENTRIES = new LinkedHashMap<>();

   private ModuleStatusReporter() {
   }

   public static void update(Module module, String activity) {
      update(module, activity, "", ModuleStatusReporter.StatusLevel.Info, 0);
   }

   public static void update(Module module, String activity, String detail) {
      update(module, activity, detail, ModuleStatusReporter.StatusLevel.Info, 0);
   }

   public static void update(Module module, String activity, String detail, ModuleStatusReporter.StatusLevel level, int priority) {
      if (module != null && activity != null && !activity.isBlank()) {
         String moduleName = module.name;
         String title = module.title;
         String sanitizedDetail = detail == null ? "" : detail;
         synchronized (ENTRIES) {
            ENTRIES.put(
               moduleName, new ModuleStatusReporter.StatusEntry(moduleName, title, activity, sanitizedDetail, level, priority, System.currentTimeMillis())
            );
         }
      }
   }

   public static void clear(Module module) {
      if (module != null) {
         synchronized (ENTRIES) {
            ENTRIES.remove(module.name);
         }
      }
   }

   public static List<ModuleStatusReporter.StatusEntry> snapshot(long maxAgeMs, int maxEntries) {
      long now = System.currentTimeMillis();
      long sanitizedMaxAge = Math.max(250L, maxAgeMs);
      int sanitizedMaxEntries = Math.max(1, maxEntries);
      synchronized (ENTRIES) {
         ENTRIES.values().removeIf(entry -> now - entry.updatedAtMs() > sanitizedMaxAge);
         return ENTRIES.values()
            .stream()
            .sorted(
               Comparator.comparingInt(ModuleStatusReporter.StatusEntry::priority)
                  .reversed()
                  .thenComparing(ModuleStatusReporter.StatusEntry::updatedAtMs, Comparator.reverseOrder())
            )
            .limit(sanitizedMaxEntries)
            .toList();
      }
   }

   public static boolean containsModule(String moduleName, long maxAgeMs) {
      if (moduleName == null) {
         return false;
      } else {
         long now = System.currentTimeMillis();
         synchronized (ENTRIES) {
            ModuleStatusReporter.StatusEntry entry = ENTRIES.get(moduleName);
            return entry != null && now - entry.updatedAtMs() <= Math.max(250L, maxAgeMs);
         }
      }
   }

   public static List<ModuleStatusReporter.StatusEntry> mergeFallbacks(
      List<ModuleStatusReporter.StatusEntry> entries, List<ModuleStatusReporter.StatusEntry> fallbacks, int maxEntries
   ) {
      List<ModuleStatusReporter.StatusEntry> merged = new ArrayList<>(entries);
      int sanitizedMaxEntries = Math.max(1, maxEntries);

      for (ModuleStatusReporter.StatusEntry fallback : fallbacks) {
         if (merged.size() >= sanitizedMaxEntries) {
            break;
         }

         boolean alreadyPresent = merged.stream().anyMatch(entry -> entry.moduleName().equals(fallback.moduleName()));
         if (!alreadyPresent) {
            merged.add(fallback);
         }
      }

      return merged;
   }

   public record StatusEntry(
      String moduleName, String title, String activity, String detail, ModuleStatusReporter.StatusLevel level, int priority, long updatedAtMs
   ) {
   }

   public static enum StatusLevel {
      Info,
      Working,
      Waiting,
      Warning;
   }
}

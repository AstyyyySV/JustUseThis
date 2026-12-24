package cc.mochi.utils.platform;

import java.util.Map;
import java.util.Set;

public record PlatformSnapshot(Map<String, String> properties, Map<String, String> environment, Set<String> existingFiles, boolean jnaAndroid) {
   public boolean hasEnvironment(String string) {
      return !this.environment(string).isBlank();
   }

   public PlatformSnapshot(Map<String, String> properties, Map<String, String> environment, Set<String> existingFiles, boolean jnaAndroid) {
      properties = properties == null ? Map.of() : Map.copyOf(properties);
      environment = environment == null ? Map.of() : Map.copyOf(environment);
      existingFiles = existingFiles == null ? Set.of() : Set.copyOf(existingFiles);
      this.properties = properties;
      this.environment = environment;
      this.existingFiles = existingFiles;
      this.jnaAndroid = jnaAndroid;
   }

   public String environment(String string) {
      return this.environment.getOrDefault(string, "");
   }

   public String property(String string) {
      return this.properties.getOrDefault(string, "");
   }

   public boolean hasProperty(String string) {
      return !this.property(string).isBlank();
   }
}

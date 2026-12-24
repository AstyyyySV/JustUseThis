package cc.mochi;

import java.util.HashMap;
import java.util.Map;
import org.lwjgl.opengl.GL20;

final class ShaderUniformCache {
   private final Map<String, Integer> locations = new HashMap<>();

   private final int programId;

   int computeIfAbsent(String string) {
      return this.locations.computeIfAbsent(string, string2 -> this.glGetUniformLocation(string2));
   }

   private Integer glGetUniformLocation(String string) {
      return GL20.glGetUniformLocation(this.programId, string);
   }

   void glUseProgram() {
      GL20.glUseProgram(this.programId);
   }

   ShaderUniformCache(int programId2) {
      this.programId = programId2;
   }

   void glDeleteProgram() {
      GL20.glDeleteProgram(this.programId);
   }
}

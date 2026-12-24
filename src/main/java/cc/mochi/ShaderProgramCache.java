package cc.mochi;

import com.mojang.blaze3d.systems.RenderSystem;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.MinecraftClient;
import net.minecraft.resource.Resource;
import net.minecraft.util.Identifier;
import org.lwjgl.opengl.GL20;

public class ShaderProgramCache {
   private static final Map<String, Integer> programs = new HashMap<>();
   private static final Map<String, Map<String, Integer>> uniformLocations = new HashMap<>();
   private static final Set<String> failedPrograms = new HashSet<>();

   public static Integer get(String string) {
      return programs.get(string);
   }

   public static void unbind() {
      RenderSystem.assertOnRenderThread();
      GL20.glUseProgram(0);
   }

   public static void bind(String string) {
      RenderSystem.assertOnRenderThread();
      Integer integer = programs.get(string);
      if (integer != null && GL20.glIsProgram(integer)) {
         GL20.glUseProgram(integer);
      }
   }

   public static void uniform3f(String string, String string2, float floatValue, float floatValue2, float floatValue3) {
      int uniformLocation = getUniformLocation(string, string2);
      if (uniformLocation != -1) {
         GL20.glUniform3f(uniformLocation, floatValue, floatValue2, floatValue3);
      }
   }

   public static void deleteAll() {
      RenderSystem.assertOnRenderThread();

      for (int intValue : programs.values()) {
         if (GL20.glIsProgram(intValue)) {
            GL20.glDeleteProgram(intValue);
         }
      }

      programs.clear();
      uniformLocations.clear();
      failedPrograms.clear();
   }

   private static int compileShaderResource(String string, int intValue) {
      MinecraftClient minecraftClient = MinecraftClient.getInstance();
      if (minecraftClient != null && minecraftClient.getResourceManager() != null) {
         try {
            Identifier identifier = Identifier.of("mochi", string);
            Resource resource = (Resource)minecraftClient.getResourceManager().getResource(identifier).orElse(null);
            if (resource == null) {
               return 0;
            } else {
               String string2;
               try (InputStream inputStream = resource.getInputStream()) {
                  string2 = new String(inputStream.readAllBytes(), StandardCharsets.UTF_8);
               }

               int intValue2 = GL20.glCreateShader(intValue);
               GL20.glShaderSource(intValue2, string2);
               GL20.glCompileShader(intValue2);
               if (GL20.glGetShaderi(intValue2, 35713) == 0) {
                  GL20.glDeleteShader(intValue2);
                  return 0;
               } else {
                  return intValue2;
               }
            }
         } catch (RuntimeException | IOException failure) {
            return 0;
         }
      } else {
         return 0;
      }
   }

   public static void uniform1f(String string, String string2, float floatValue) {
      int uniformLocation = getUniformLocation(string, string2);
      if (uniformLocation != -1) {
         GL20.glUniform1f(uniformLocation, floatValue);
      }
   }

   public static void deleteProgram(String string) {
      RenderSystem.assertOnRenderThread();
      Integer integer = programs.remove(string);
      if (integer != null && GL20.glIsProgram(integer)) {
         GL20.glDeleteProgram(integer);
      }

      uniformLocations.remove(string);
      failedPrograms.remove(string);
   }

   public static void uniform1i(String string, String string2, int intValue) {
      int uniformLocation = getUniformLocation(string, string2);
      if (uniformLocation != -1) {
         GL20.glUniform1i(uniformLocation, intValue);
      }
   }

   public static void uniform4f(String string, String string2, float floatValue, float floatValue2, float floatValue3, float floatValue4) {
      int uniformLocation = getUniformLocation(string, string2);
      if (uniformLocation != -1) {
         GL20.glUniform4f(uniformLocation, floatValue, floatValue2, floatValue3, floatValue4);
      }
   }

   public static void uniform2f(String string, String string2, float floatValue, float floatValue2) {
      int uniformLocation = getUniformLocation(string, string2);
      if (uniformLocation != -1) {
         GL20.glUniform2f(uniformLocation, floatValue, floatValue2);
      }
   }

   private static Map createUniformCache(String string) {
      return new HashMap();
   }

   private static Integer glGetUniformLocation(Integer integer, String string, String string2) {
      return GL20.glGetUniformLocation(integer, string);
   }

   public static int getUniformLocation(String string, String string2) {
      RenderSystem.assertOnRenderThread();
      Integer integer = programs.get(string);
      return integer != null && GL20.glIsProgram(integer) ? (Integer)uniformLocations.computeIfAbsent(string, string3 -> createUniformCache(string3)).computeIfAbsent(string2, objectValue -> glGetUniformLocation(integer, string2, (String)objectValue)) : -1;
   }

   public static int loadProgram(String string, String string2, String string3) {
      RenderSystem.assertOnRenderThread();
      Integer integer = programs.get(string);
      if (integer != null && GL20.glIsProgram(integer)) {
         return integer;
      } else {
         if (integer != null) {
            programs.remove(string);
            uniformLocations.remove(string);
         }

         if (failedPrograms.contains(string)) {
            return 0;
         } else {
            int intValue = compileShaderResource(string2, 35633);
            if (intValue == 0) {
               failedPrograms.add(string);
               return 0;
            } else {
               int intValue2 = compileShaderResource(string3, 35632);
               if (intValue2 == 0) {
                  GL20.glDeleteShader(intValue);
                  failedPrograms.add(string);
                  return 0;
               } else {
                  int intValue3 = GL20.glCreateProgram();

                  try {
                     GL20.glAttachShader(intValue3, intValue);
                     GL20.glAttachShader(intValue3, intValue2);
                     GL20.glLinkProgram(intValue3);
                     if (GL20.glGetProgrami(intValue3, 35714) != 0) {
                        GL20.glDetachShader(intValue3, intValue);
                        GL20.glDetachShader(intValue3, intValue2);
                        programs.put(string, intValue3);
                        uniformLocations.put(string, new HashMap<>());
                        return intValue3;
                     }

                     GL20.glDeleteProgram(intValue3);
                     failedPrograms.add(string);
                  } finally {
                     GL20.glDeleteShader(intValue);
                     GL20.glDeleteShader(intValue2);
                  }

                  return 0;
               }
            }
         }
      }
   }
}

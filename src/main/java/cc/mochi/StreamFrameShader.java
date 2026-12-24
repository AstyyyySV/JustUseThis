package cc.mochi;

import org.lwjgl.opengl.GL20;

final class StreamFrameShader {
   public final int intState;
   private final int intState2;

   public void updateState(float floatValue) {
      GL20.glUseProgram(this.intState);
      GL20.glUniform1f(this.intState2, floatValue);
   }

   public StreamFrameShader(String string) {
      int intValue = computeInt(
         35633,
         "#version 330 core\nuniform float uDepth;\nvoid main() {\n    vec2 corner = vec2((gl_VertexID << 1) & 2, gl_VertexID & 2);\n    gl_Position = vec4(corner * 2.0 - 1.0, uDepth, 1.0);\n}\n"
      );
      int intValue2 = computeInt(35632, string);
      this.intState = GL20.glCreateProgram();
      GL20.glAttachShader(this.intState, intValue);
      GL20.glAttachShader(this.intState, intValue2);
      GL20.glLinkProgram(this.intState);
      GL20.glDeleteShader(intValue);
      GL20.glDeleteShader(intValue2);
      if (GL20.glGetProgrami(this.intState, 35714) == 0) {
         String string2 = GL20.glGetProgramInfoLog(this.intState);
         GL20.glDeleteProgram(this.intState);
         throw new IllegalStateException("Stream frame program link failed: " + string2);
      } else {
         this.intState2 = GL20.glGetUniformLocation(this.intState, "uDepth");
      }
   }

   private static int computeInt(int intValue, String string) {
      int intValue2 = GL20.glCreateShader(intValue);
      GL20.glShaderSource(intValue2, string);
      GL20.glCompileShader(intValue2);
      if (GL20.glGetShaderi(intValue2, 35713) == 0) {
         String string2 = GL20.glGetShaderInfoLog(intValue2);
         GL20.glDeleteShader(intValue2);
         throw new IllegalStateException("Stream frame shader compile failed: " + string2);
      } else {
         return intValue2;
      }
   }

   public int glGetUniformLocation(String string) {
      return GL20.glGetUniformLocation(this.intState, string);
   }
}

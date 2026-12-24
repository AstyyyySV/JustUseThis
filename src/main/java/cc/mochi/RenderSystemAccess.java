package cc.mochi;

import com.mojang.blaze3d.systems.RenderSystem;

public final class RenderSystemAccess {
   public static void updateState() {
      try {
         Class objectValue = Class.forName("net.minecraft.client.render.ShaderProgramKeys");
         Object objectValue2 = objectValue.getField("POSITION_COLOR").get(null);
         Class objectValue3 = Class.forName("net.minecraft.client.render.ShaderProgramKey");
         RenderSystem.class.getMethod("setShader", objectValue3).invoke(null, objectValue2);
      } catch (Throwable failure) {
         try {
            Class objectValue4 = Class.forName("net.minecraft.client.render.GameRenderer");
            Object objectValue5 = objectValue4.getMethod("getPositionColorProgram").invoke(null);
            Class objectValue6 = Class.forName("net.minecraft.client.gl.ShaderProgram");
            RenderSystem.class.getMethod("setShader", objectValue6).invoke(null, objectValue5);
         } catch (Throwable failure2) {
         }
      }
   }

   private RenderSystemAccess() {
   }

   public static void updateState2() {
      try {
         Class objectValue = Class.forName("net.minecraft.client.render.ShaderProgramKeys");
         Object objectValue2 = objectValue.getField("POSITION_TEX_COLOR").get(null);
         Class objectValue3 = Class.forName("net.minecraft.client.render.ShaderProgramKey");
         RenderSystem.class.getMethod("setShader", objectValue3).invoke(null, objectValue2);
      } catch (Throwable failure) {
         try {
            Class objectValue4 = Class.forName("net.minecraft.client.render.GameRenderer");
            Object objectValue5 = objectValue4.getMethod("getPositionTexColorProgram").invoke(null);
            Class objectValue6 = Class.forName("net.minecraft.client.gl.ShaderProgram");
            RenderSystem.class.getMethod("setShader", objectValue6).invoke(null, objectValue5);
         } catch (Throwable failure2) {
         }
      }
   }
}

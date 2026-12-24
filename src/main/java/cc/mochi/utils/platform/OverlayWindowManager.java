package cc.mochi.utils.platform;

import com.sun.jna.Platform;
import com.sun.jna.Pointer;
import com.sun.jna.platform.win32.WinDef.HWND;
import java.nio.FloatBuffer;
import org.lwjgl.BufferUtils;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.glfw.GLFWNativeWin32;
import org.lwjgl.opengl.GL;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;
import org.lwjgl.opengl.GL32;
import org.lwjgl.opengl.GLCapabilities;
import org.slf4j.Logger;
import org.slf4j.helpers.NOPLogger;

public final class OverlayWindowManager {
   private static final int SWP_SHOWWINDOW = 64;

   private static final Logger LOGGER = NOPLogger.NOP_LOGGER;

   private static final int SWP_NOZORDER = 4;

   private static final String BLIT_FRAGMENT_SRC = "#version 150\nin vec2 vUV;\nout vec4 fragColor;\nuniform sampler2D uTexture;\nvoid main() {\n    fragColor = vec4(texture(uTexture, vUV).rgb, 1.0);\n}\n";

   private static boolean presentedThisFrame;

   private static int boundsX = Integer.MIN_VALUE;

   private static boolean visible;

   private static boolean warned;

   private static final int SWP_NOMOVE = 2;

   private static final int SWP_NOACTIVATE = 16;

   private static final int GWLP_HWNDPARENT = -8;

   private static final long HWND_TOPMOST = -1L;

   private static int blitVao;

   private static int blitTextureUniform;

   private static final int SWP_NOSIZE = 1;

   private static GLCapabilities overlayCaps;

   private static final long HWND_NOTOPMOST = -2L;

   private static final String BLIT_VERTEX_SRC = "#version 150\nin vec2 aPos;\nin vec2 aUV;\nout vec2 vUV;\nvoid main() {\n    vUV = aUV;\n    gl_Position = vec4(aPos, 0.0, 1.0);\n}\n";

   private static int blitVbo;

   private static boolean blitResourcesReady;

   private static final int WS_EX_TOOLWINDOW = 128;

   private static final int WS_EX_APPWINDOW = 262144;

   private static int boundsY = Integer.MIN_VALUE;

   private static final int GWL_EXSTYLE = -20;

   private static final int WS_EX_TOPMOST = 8;

   private static final int GW_HWNDPREV = 3;

   private static final long HWND_TOP = 0L;

   private static int boundsW = -1;

   private static long overlayHandle;

   private static boolean creationFailed;

   private static long mainHandle;

   private static int boundsH = -1;

   private static int blitProgram;

   public static synchronized void syncBounds() {
      if (overlayHandle != 0L && mainHandle != 0L) {
         try {
            int[] intArray = new int[1];
            int[] intArray2 = new int[1];
            int[] intArray3 = new int[1];
            int[] intArray4 = new int[1];
            GLFW.glfwGetWindowPos(mainHandle, intArray, intArray2);
            GLFW.glfwGetWindowSize(mainHandle, intArray3, intArray4);
            int boundsW2 = Math.max(1, intArray3[0]);
            int boundsH2 = Math.max(1, intArray4[0]);
            if (intArray[0] != boundsX || intArray2[0] != boundsY) {
               GLFW.glfwSetWindowPos(overlayHandle, intArray[0], intArray2[0]);
               boundsX = intArray[0];
               boundsY = intArray2[0];
            }

            if (boundsW2 != boundsW || boundsH2 != boundsH) {
               GLFW.glfwSetWindowSize(overlayHandle, boundsW2, boundsH2);
               boundsW = boundsW2;
               boundsH = boundsH2;
            }
         } catch (Throwable failure) {
            if (!warned) {
               warned = true;
               LOGGER.warn("Streamer Mode overlay window bounds sync failed", failure);
            }
         }
      }
   }

   public static boolean isSupported() {
      return Platform.isWindows();
   }

   private static void resetFrameState() {
      visible = false;
      presentedThisFrame = false;
      boundsX = Integer.MIN_VALUE;
      boundsY = Integer.MIN_VALUE;
      boundsW = -1;
      boundsH = -1;
   }

   public static synchronized void endFrame() {
      if (overlayHandle != 0L && !presentedThisFrame && visible) {
         hide();
      }

      presentedThisFrame = false;
   }

   private static void show() {
      try {
         if (GLFW.glfwGetWindowAttrib(mainHandle, 131074) == 1) {
            return;
         }

         HWND hwnd = hwnd(overlayHandle);
         HWND hwnd2 = hwnd(mainHandle);
         byte byteValue = 83;
         if (hwnd == null || hwnd2 == null) {
            GLFW.glfwShowWindow(overlayHandle);
            visible = true;
            return;
         }

         OverlayWindowManager$User32Ext objectValue = OverlayWindowManager$User32Ext.INSTANCE;
         boolean booleanValue = (objectValue.GetWindowLongW(hwnd2, -20) & 8) != 0;
         boolean booleanValue2 = (objectValue.GetWindowLongW(hwnd, -20) & 8) != 0;
         HWND hwnd42;
         if (booleanValue) {
            hwnd42 = constant(-1L);
         } else {
            if (booleanValue2) {
               objectValue.SetWindowPos(hwnd, constant(-2L), 0, 0, 0, 0, 19);
            }

            HWND hwnd4 = objectValue.GetWindow(hwnd2, 3);
            if (hwnd4 == null || Pointer.nativeValue(hwnd4.getPointer()) == 0L) {
               hwnd42 = constant(0L);
            } else if (Pointer.nativeValue(hwnd4.getPointer()) == Pointer.nativeValue(hwnd.getPointer())) {
               hwnd42 = null;
            } else {
               hwnd42 = hwnd4;
            }
         }

         if (hwnd42 == null) {
            byteValue = 87;
         }

         if (!objectValue.SetWindowPos(hwnd, hwnd42, 0, 0, 0, 0, byteValue)) {
            GLFW.glfwShowWindow(overlayHandle);
         }

         visible = true;
      } catch (Throwable failure) {
         try {
            GLFW.glfwShowWindow(overlayHandle);
            visible = true;
         } catch (Throwable failure2) {
            LOGGER.debug("Could not show the overlay window", failure);
         }
      }
   }

   private static HWND hwnd(long longValue) {
      long longValue2 = GLFWNativeWin32.glfwGetWin32Window(longValue);
      return longValue2 == 0L ? null : new HWND(Pointer.createConstant(longValue2));
   }

   private static void restoreContext(long longValue, GLCapabilities gLCapabilities) {
      try {
         GLFW.glfwMakeContextCurrent(longValue);
         GL.setCapabilities(longValue == 0L ? null : gLCapabilities);
      } catch (Throwable failure) {
         LOGGER.debug("Could not restore the main GL context", failure);
      }
   }

   private static void adoptAsOwnedWindow(long longValue, long longValue2) {
      try {
         HWND hwnd = hwnd(longValue);
         HWND hwnd2 = hwnd(longValue2);
         if (hwnd == null) {
            return;
         }

         OverlayWindowManager$User32Ext objectValue = OverlayWindowManager$User32Ext.INSTANCE;
         int intValue = objectValue.GetWindowLongW(hwnd, -20);
         intValue |= 128;
         intValue &= -262145;
         objectValue.SetWindowLongW(hwnd, -20, intValue);
         if (hwnd2 != null) {
            long longValue3 = Pointer.nativeValue(hwnd2.getPointer());

            try {
               objectValue.SetWindowLongPtrW(hwnd, -8, longValue3);
            } catch (UnsatisfiedLinkError failure) {
               objectValue.SetWindowLongW(hwnd, -8, (int)longValue3);
            }
         }
      } catch (Throwable failure2) {
         LOGGER.debug("Could not attach the overlay window to the main window", failure2);
      }
   }

   public static synchronized void destroy() {
      destroyLocked();
   }

   private OverlayWindowManager() {
   }

   private static HWND constant(long longValue) {
      return new HWND(Pointer.createConstant(longValue));
   }

   private static void destroyLocked() {
      if (overlayHandle != 0L) {
         long overlayHandle2 = overlayHandle;
         overlayHandle = 0L;
         mainHandle = 0L;
         long longValue = GLFW.glfwGetCurrentContext();
         GLCapabilities gLCapabilities = currentCaps();

         try {
            if (blitResourcesReady && overlayCaps != null) {
               GLFW.glfwMakeContextCurrent(overlayHandle2);
               GL.setCapabilities(overlayCaps);
               GL30.glDeleteVertexArrays(blitVao);
               GL15.glDeleteBuffers(blitVbo);
               GL20.glDeleteProgram(blitProgram);
            }
         } catch (Throwable failure) {
            LOGGER.debug("Overlay GL cleanup failed", failure);
         } finally {
            blitVao = 0;
            blitVbo = 0;
            blitProgram = 0;
            blitResourcesReady = false;
            overlayCaps = null;
            restoreContext(longValue == overlayHandle2 ? 0L : longValue, gLCapabilities);

            try {
               GLFW.glfwDestroyWindow(overlayHandle2);
            } catch (Throwable failure2) {
               LOGGER.debug("Overlay window destruction failed", failure2);
            }

            resetFrameState();
         }
      }
   }

   private static void hide() {
      visible = false;

      try {
         GLFW.glfwHideWindow(overlayHandle);
      } catch (Throwable failure) {
         LOGGER.debug("Could not hide the overlay window", failure);
      }
   }

   private static GLCapabilities currentCaps() {
      try {
         return GL.getCapabilities();
      } catch (Throwable failure) {
         return null;
      }
   }

   public static synchronized boolean isActive() {
      return overlayHandle != 0L;
   }

   private static void ensureBlitResources() {
      if (!blitResourcesReady) {
         int intValue = compileShader(
            35633, "#version 150\nin vec2 aPos;\nin vec2 aUV;\nout vec2 vUV;\nvoid main() {\n    vUV = aUV;\n    gl_Position = vec4(aPos, 0.0, 1.0);\n}\n"
         );
         int intValue2 = compileShader(
            35632,
            "#version 150\nin vec2 vUV;\nout vec4 fragColor;\nuniform sampler2D uTexture;\nvoid main() {\n    fragColor = vec4(texture(uTexture, vUV).rgb, 1.0);\n}\n"
         );
         int blitProgram2 = GL20.glCreateProgram();
         GL20.glAttachShader(blitProgram2, intValue);
         GL20.glAttachShader(blitProgram2, intValue2);
         GL20.glBindAttribLocation(blitProgram2, 0, "aPos");
         GL20.glBindAttribLocation(blitProgram2, 1, "aUV");
         GL20.glLinkProgram(blitProgram2);
         GL20.glDeleteShader(intValue);
         GL20.glDeleteShader(intValue2);
         if (GL20.glGetProgrami(blitProgram2, 35714) == 0) {
            String string = GL20.glGetProgramInfoLog(blitProgram2);
            GL20.glDeleteProgram(blitProgram2);
            throw new IllegalStateException("Overlay blit program link failed: " + string);
         } else {
            blitProgram = blitProgram2;
            blitTextureUniform = GL20.glGetUniformLocation(blitProgram, "uTexture");
            float[] floatArray = new float[]{
               ((-1.0F)),
               ((-1.0F)),
               0.0F,
               0.0F,
               1.0F,
               ((-1.0F)),
               1.0F,
               0.0F,
               1.0F,
               1.0F,
               1.0F,
               1.0F,
               ((-1.0F)),
               ((-1.0F)),
               0.0F,
               0.0F,
               1.0F,
               1.0F,
               1.0F,
               1.0F,
               ((-1.0F)),
               1.0F,
               0.0F,
               1.0F
            };
            blitVao = GL30.glGenVertexArrays();
            blitVbo = GL15.glGenBuffers();
            GL30.glBindVertexArray(blitVao);
            GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, blitVbo);
            FloatBuffer floatBuffer = BufferUtils.createFloatBuffer(floatArray.length);
            floatBuffer.put(floatArray).flip();
            GL15.glBufferData(GL15.GL_ARRAY_BUFFER, floatBuffer, GL15.GL_STATIC_DRAW);
            GL20.glEnableVertexAttribArray(0);
            GL20.glVertexAttribPointer(0, 2, GL11.GL_FLOAT, false, 16, 0L);
            GL20.glEnableVertexAttribArray(1);
            GL20.glVertexAttribPointer(1, 2, GL11.GL_FLOAT, false, 16, 8L);
            GL30.glBindVertexArray(0);
            GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, 0);
            blitResourcesReady = true;
         }
      }
   }

   public static synchronized void presentTexture(int intValue, int intValue2, int intValue3) {
      if (overlayHandle != 0L && overlayCaps != null && intValue != 0 && intValue2 > 0 && intValue3 > 0) {
         syncBounds();
         long longValue = GLFW.glfwGetCurrentContext();
         GLCapabilities gLCapabilities = currentCaps();

         try {
            long longValue2 = GL32.glFenceSync(37143, 0);
            GL11.glFlush();
            GLFW.glfwMakeContextCurrent(overlayHandle);
            GL.setCapabilities(overlayCaps);
            if (longValue2 != 0L) {
               GL32.glWaitSync(longValue2, 0, -1L);
               GL32.glDeleteSync(longValue2);
            }

            ensureBlitResources();
            int[] intArray = new int[1];
            int[] intArray2 = new int[1];
            GLFW.glfwGetFramebufferSize(overlayHandle, intArray, intArray2);
            GL11.glViewport(0, 0, Math.max(1, intArray[0]), Math.max(1, intArray2[0]));
            GL11.glDisable(GL11.GL_BLEND);
            GL11.glDisable(GL11.GL_SCISSOR_TEST);
            GL11.glClearColor(0.0F, 0.0F, 0.0F, 1.0F);
            GL11.glClear(16384);
            GL20.glUseProgram(blitProgram);
            GL13.glActiveTexture(GL13.GL_TEXTURE0);
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, intValue);
            GL20.glUniform1i(blitTextureUniform, 0);
            GL30.glBindVertexArray(blitVao);
            GL11.glDrawArrays(GL11.GL_TRIANGLES, 0, 6);
            GL30.glBindVertexArray(0);
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, 0);
            GL20.glUseProgram(0);
            GLFW.glfwSwapBuffers(overlayHandle);
         } catch (Throwable failure) {
            if (!warned) {
               warned = true;
               LOGGER.warn("Streamer Mode overlay texture presentation failed", failure);
            }

            return;
         } finally {
            restoreContext(longValue, gLCapabilities);
         }

         presentedThisFrame = true;
         if (!visible) {
            show();
         }
      }
   }

   public static synchronized void create(long mainHandle2) {
      if (isSupported() && overlayHandle == 0L && mainHandle2 != 0L && !creationFailed) {
         long longValue = GLFW.glfwGetCurrentContext();
         GLCapabilities gLCapabilities = currentCaps();

         try {
            GLFW.glfwDefaultWindowHints();
            GLFW.glfwWindowHint(131076, 0);
            GLFW.glfwWindowHint(131077, 0);
            GLFW.glfwWindowHint(131075, 0);
            GLFW.glfwWindowHint(131084, 0);
            GLFW.glfwWindowHint(131073, 0);
            GLFW.glfwWindowHint(131082, 1);
            GLFW.glfwWindowHint(131085, 1);
            GLFW.glfwWindowHint(139265, 196609);
            GLFW.glfwWindowHint(139275, 221185);
            GLFW.glfwWindowHint(139266, 3);
            GLFW.glfwWindowHint(139267, 3);
            GLFW.glfwWindowHint(139272, 204801);
            GLFW.glfwWindowHint(139270, 1);
            int[] intArray = new int[1];
            int[] intArray2 = new int[1];
            GLFW.glfwGetWindowSize(mainHandle2, intArray, intArray2);
            int intValue = Math.max(1, intArray[0]);
            int intValue2 = Math.max(1, intArray2[0]);
            long overlayHandle2 = GLFW.glfwCreateWindow(intValue, intValue2, "Mochi Overlay", 0L, mainHandle2);
            GLFW.glfwDefaultWindowHints();
            if (overlayHandle2 == 0L) {
               LOGGER.warn("Could not create the Streamer Mode overlay window");
               creationFailed = true;
               return;
            }

            overlayHandle = overlayHandle2;
            mainHandle = mainHandle2;
            GLFW.glfwMakeContextCurrent(overlayHandle2);
            overlayCaps = GL.createCapabilities();
            GLFW.glfwSwapInterval(0);
            restoreContext(longValue, gLCapabilities);
            if (!CaptureExclusionService.setWindowExcluded(overlayHandle2, true)) {
               LOGGER.warn("The Streamer Mode overlay could not be excluded from capture");
               creationFailed = true;
               destroyLocked();
               return;
            }

            adoptAsOwnedWindow(overlayHandle2, mainHandle2);
            resetFrameState();
         } catch (Throwable failure) {
            LOGGER.warn("Failed to create the Streamer Mode overlay window", failure);
            creationFailed = true;
            restoreContext(longValue, gLCapabilities);
            destroyLocked();
         }
      }
   }

   private static int compileShader(int intValue, String string) {
      int intValue2 = GL20.glCreateShader(intValue);
      GL20.glShaderSource(intValue2, string);
      GL20.glCompileShader(intValue2);
      if (GL20.glGetShaderi(intValue2, 35713) == 0) {
         String string2 = GL20.glGetShaderInfoLog(intValue2);
         GL20.glDeleteShader(intValue2);
         throw new IllegalStateException("Overlay blit shader compile failed: " + string2);
      } else {
         return intValue2;
      }
   }

   public static synchronized void allowRetry() {
      creationFailed = false;
   }
}

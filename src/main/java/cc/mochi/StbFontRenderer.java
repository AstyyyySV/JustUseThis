package cc.mochi;

import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.IntBuffer;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.lwjgl.stb.STBTTFontinfo;
import org.lwjgl.stb.STBTruetype;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;

final class StbFontRenderer {
   private final Map<Integer, Integer> integerByInteger;

   final int intState;

   private final Map<Integer, PositionedGlyph> positionedGlyphByInteger;

   private final Map<Integer, Integer> integerByInteger2 = new ConcurrentHashMap<>();
   private final float floatState;

   private final STBTTFontinfo sTBTTFontinfo;

   final String string;
   private final Map<Long, Integer> integerByLong;

   private final ByteBuffer byteBuffer;
   private final Map<Long, PositionedGlyph> positionedGlyphByLong;

   final int intState2;
   final int intState3;

   private StbFontRenderer(String string2, ByteBuffer byteBuffer2, STBTTFontinfo sTBTTFontinfo2) {
      this.integerByInteger = new ConcurrentHashMap<>();
      this.integerByLong = new ConcurrentHashMap<>();
      this.positionedGlyphByInteger = new HashMap<>();
      this.positionedGlyphByLong = new HashMap<>();
      this.string = string2;
      this.byteBuffer = byteBuffer2;
      this.sTBTTFontinfo = sTBTTFontinfo2;
      MemoryStack memoryStack = MemoryStack.stackPush();

      try {
         IntBuffer intBuffer = memoryStack.mallocInt(1);
         IntBuffer intBuffer2 = memoryStack.mallocInt(1);
         IntBuffer intBuffer3 = memoryStack.mallocInt(1);
         STBTruetype.stbtt_GetFontVMetrics(sTBTTFontinfo2, intBuffer, intBuffer2, intBuffer3);
         this.intState2 = intBuffer.get(0);
         this.intState = intBuffer2.get(0);
         this.intState3 = intBuffer3.get(0);
      } catch (Throwable failure) {
         if (memoryStack != null) {
            try {
               memoryStack.close();
            } catch (Throwable failure2) {
               failure.addSuppressed(failure2);
            }
         }

         throw failure;
      }

      if (memoryStack != null) {
         memoryStack.close();
      }

      this.floatState = STBTruetype.stbtt_ScaleForPixelHeight(sTBTTFontinfo2, 40.0F);
   }

   private static ByteBuffer computeByteBuffer(String string2) throws IOException {
      InputStream resourceAsStream = StbFontRenderer.class.getClassLoader().getResourceAsStream(string2);
      if (resourceAsStream == null) {
         resourceAsStream = Thread.currentThread().getContextClassLoader().getResourceAsStream(string2);
      }

      if (resourceAsStream == null) {
         throw new IOException("Missing font resource " + string2);
      } else {
         InputStream resourceAsStream2 = resourceAsStream;

         ByteBuffer byteBuffer32;
         try {
            byte[] byteArray = resourceAsStream2.readAllBytes();
            ByteBuffer byteBuffer3 = MemoryUtil.memAlloc(byteArray.length);
            byteBuffer3.put(byteArray).flip();
            byteBuffer32 = byteBuffer3;
         } catch (Throwable failure) {
            if (resourceAsStream != null) {
               try {
                  resourceAsStream2.close();
               } catch (Throwable failure2) {
                  failure.addSuppressed(failure2);
               }
            }

            throw failure;
         }

         if (resourceAsStream != null) {
            resourceAsStream.close();
         }

         return byteBuffer32;
      }
   }

   PositionedGlyph computePositionedGlyphForGlyphAtlas(int intValue, GlyphAtlas glyphAtlas) {
      PositionedGlyph positionedGlyph = this.positionedGlyphByInteger.get(intValue);
      if (positionedGlyph != null) {
         return positionedGlyph;
      } else {
         MemoryStack memoryStack = MemoryStack.stackPush();

         PositionedGlyph positionedGlyph2;
         try {
            IntBuffer intBuffer = memoryStack.mallocInt(1);
            IntBuffer intBuffer2 = memoryStack.mallocInt(1);
            IntBuffer intBuffer3 = memoryStack.mallocInt(1);
            IntBuffer intBuffer4 = memoryStack.mallocInt(1);
            ByteBuffer byteBuffer2 = STBTruetype.stbtt_GetGlyphSDF(this.sTBTTFontinfo, this.floatState, intValue, 6, (((byte)-128)), 21.333334F, intBuffer, intBuffer2, intBuffer3, intBuffer4);
            if (byteBuffer2 != null && intBuffer.get(0) > 0 && intBuffer2.get(0) > 0) {
               try {
                  TextureRegion textureRegion = glyphAtlas.computeTextureRegionForByteBuffer(byteBuffer2, intBuffer.get(0), intBuffer2.get(0));
                  positionedGlyph2 = new PositionedGlyph(textureRegion, (float)intBuffer3.get(0), (float)intBuffer4.get(0), (float)intBuffer.get(0), (float)intBuffer2.get(0));
               } finally {
                  STBTruetype.stbtt_FreeSDF(byteBuffer2);
               }
            } else {
               if (byteBuffer2 != null) {
                  STBTruetype.stbtt_FreeSDF(byteBuffer2);
               }

               positionedGlyph2 = new PositionedGlyph(null, 0.0F, 0.0F, 0.0F, 0.0F);
            }
         } catch (Throwable failure) {
            if (memoryStack != null) {
               try {
                  memoryStack.close();
               } catch (Throwable failure2) {
                  failure.addSuppressed(failure2);
               }
            }

            throw failure;
         }

         if (memoryStack != null) {
            memoryStack.close();
         }

         this.positionedGlyphByInteger.put(intValue, positionedGlyph2);
         return positionedGlyph2;
      }
   }

   private Integer stbtt_FindGlyphIndex(Integer integer) {
      return STBTruetype.stbtt_FindGlyphIndex(this.sTBTTFontinfo, integer);
   }

   static StbFontRenderer computeStbFontRenderer(String string2, String string3) throws IOException {
      ByteBuffer byteBuffer2 = computeByteBuffer(string3);
      STBTTFontinfo sTBTTFontinfo2 = STBTTFontinfo.malloc();
      if (!STBTruetype.stbtt_InitFont(sTBTTFontinfo2, byteBuffer2, STBTruetype.stbtt_GetFontOffsetForIndex(byteBuffer2, 0))) {
         sTBTTFontinfo2.free();
         MemoryUtil.memFree(byteBuffer2);
         throw new IOException("stb_truetype rejected font " + string3);
      } else {
         return new StbFontRenderer(string2, byteBuffer2, sTBTTFontinfo2);
      }
   }

   PositionedGlyph computePositionedGlyphForGlyphAtlas2(int intValue, float floatValue, GlyphAtlas glyphAtlas) {
      long longValue = (long)intValue << 32 | (long)Math.round(floatValue * 4.0F);
      PositionedGlyph positionedGlyph = this.positionedGlyphByLong.get(longValue);
      if (positionedGlyph != null) {
         return positionedGlyph;
      } else {
         float floatValue2 = STBTruetype.stbtt_ScaleForPixelHeight(this.sTBTTFontinfo, floatValue);
         MemoryStack memoryStack = MemoryStack.stackPush();

         PositionedGlyph positionedGlyph2;
         try {
            IntBuffer intBuffer = memoryStack.mallocInt(1);
            IntBuffer intBuffer2 = memoryStack.mallocInt(1);
            IntBuffer intBuffer3 = memoryStack.mallocInt(1);
            IntBuffer intBuffer4 = memoryStack.mallocInt(1);
            STBTruetype.stbtt_GetGlyphBitmapBox(this.sTBTTFontinfo, intValue, floatValue2, floatValue2, intBuffer, intBuffer2, intBuffer3, intBuffer4);
            int intValue2 = intBuffer3.get(0) - intBuffer.get(0);
            int intValue3 = intBuffer4.get(0) - intBuffer2.get(0);
            if (intValue2 > 0 && intValue3 > 0) {
               int intValue4 = intValue2 + 2;
               int intValue5 = intValue3 + 2;
               ByteBuffer byteBuffer2 = MemoryUtil.memCalloc(intValue4 * intValue5);

               try {
                  STBTruetype.stbtt_MakeGlyphBitmap(
                     this.sTBTTFontinfo, MemoryUtil.memSlice(byteBuffer2, intValue4 + 1, intValue4 * intValue5 - intValue4 - 1), intValue2, intValue3, intValue4, floatValue2, floatValue2, intValue
                  );
                  TextureRegion textureRegion = glyphAtlas.computeTextureRegionForByteBuffer(byteBuffer2, intValue4, intValue5);
                  positionedGlyph2 = new PositionedGlyph(textureRegion, (float)intBuffer.get(0) - 1.0F, (float)intBuffer2.get(0) - 1.0F, (float)intValue4, (float)intValue5);
               } finally {
                  MemoryUtil.memFree(byteBuffer2);
               }
            } else {
               positionedGlyph2 = new PositionedGlyph(null, 0.0F, 0.0F, 0.0F, 0.0F);
            }
         } catch (Throwable failure) {
            if (memoryStack != null) {
               try {
                  memoryStack.close();
               } catch (Throwable failure2) {
                  failure.addSuppressed(failure2);
               }
            }

            throw failure;
         }

         if (memoryStack != null) {
            memoryStack.close();
         }

         this.positionedGlyphByLong.put(longValue, positionedGlyph2);
         return positionedGlyph2;
      }
   }

   float computeFloat() {
      return (float)(this.intState2 - this.intState);
   }

   void updateState() {
      this.positionedGlyphByInteger.clear();
      this.positionedGlyphByLong.clear();
   }

   private Integer computeInteger(Integer integer) {
      MemoryStack memoryStack = MemoryStack.stackPush();

      Integer integer2;
      try {
         IntBuffer intBuffer = memoryStack.mallocInt(1);
         IntBuffer intBuffer2 = memoryStack.mallocInt(1);
         STBTruetype.stbtt_GetGlyphHMetrics(this.sTBTTFontinfo, integer, intBuffer, intBuffer2);
         integer2 = intBuffer.get(0);
      } catch (Throwable failure) {
         if (memoryStack != null) {
            try {
               memoryStack.close();
            } catch (Throwable failure2) {
               failure.addSuppressed(failure2);
            }
         }

         throw failure;
      }

      if (memoryStack != null) {
         memoryStack.close();
      }

      return integer2;
   }

   int computeIfAbsent(int intValue) {
      return this.integerByInteger.computeIfAbsent(intValue, integer -> this.computeInteger(integer));
   }

   int computeIfAbsent2(int intValue) {
      return this.integerByInteger2.computeIfAbsent(intValue, integer -> this.stbtt_FindGlyphIndex(integer));
   }

   int computeInt(int intValue, int intValue2) {
      long longValue = (long)intValue << 32 | (long)intValue2 & 4294967295L;
      return this.integerByLong.computeIfAbsent(longValue, objectValue -> this.stbtt_GetGlyphKernAdvance(intValue, intValue2, objectValue));
   }

   private Integer stbtt_GetGlyphKernAdvance(int intValue, int intValue2, Long objectValue) {
      return STBTruetype.stbtt_GetGlyphKernAdvance(this.sTBTTFontinfo, intValue, intValue2);
   }
}

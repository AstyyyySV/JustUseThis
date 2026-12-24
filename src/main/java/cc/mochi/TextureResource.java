package cc.mochi;

import com.mojang.blaze3d.textures.GpuTexture;
import com.mojang.blaze3d.textures.GpuTextureView;

record TextureResource(GpuTexture texture, GpuTextureView view, TextureHandle handle) {
   public TextureHandle getHandle() {
      return this.handle;
   }

   public GpuTexture getTexture() {
      return this.texture;
   }

   public GpuTextureView getView() {
      return this.view;
   }
}

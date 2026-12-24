package cc.mochi;

record RenderTarget(int framebuffer, int texture, int width, int height) {
   public int getTexture() {
      return this.texture;
   }

   public int getFramebuffer() {
      return this.framebuffer;
   }

   public int getWidth() {
      return this.width;
   }

   public int getHeight() {
      return this.height;
   }
}

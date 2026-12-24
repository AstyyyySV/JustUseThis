package cc.mochi;

import net.minecraft.client.render.VertexConsumer;

final class VertexCollector implements VertexConsumer {
   private float x2;
   private float y2;
   private float v2;
   MeshBuffer meshBuffer = ItemMeshRenderer.itemMeshContext3.mesh;
   private float z2;
   private boolean booleanState;
   private float u2;

   public VertexConsumer texture(float u, float v) {
      this.u2 = u;
      this.v2 = v;
      return this;
   }

   public VertexConsumer vertex(float x, float y, float z) {
      this.updateState();
      this.x2 = x;
      this.y2 = y;
      this.z2 = z;
      this.u2 = this.v2 = 0.0F;
      this.booleanState = true;
      return this;
   }

   public VertexConsumer light(int u, int v) {
      return this;
   }

   public VertexCollector() {
   }

   public VertexConsumer normal(float x, float y, float z) {
      return this;
   }

   void updateState() {
      if (this.booleanState) {
         this.meshBuffer.updateState4(this.x2, this.y2, this.z2, this.u2, this.v2);
      }

      this.booleanState = false;
   }

   public VertexConsumer color(int red, int green, int blue, int alpha) {
      return this;
   }

   public VertexConsumer overlay(int u, int v) {
      return this;
   }

   public VertexConsumer color(int argb) {
      return this;
   }

   public VertexConsumer lineWidth(float width) {
      return this;
   }

   void updateState2() {
      this.booleanState = false;
      this.meshBuffer.resetCounter4();
   }
}

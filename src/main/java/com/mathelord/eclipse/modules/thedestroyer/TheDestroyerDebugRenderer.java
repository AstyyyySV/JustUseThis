package com.mathelord.eclipse.modules.thedestroyer;

import java.util.List;
import meteordevelopment.meteorclient.MeteorClient;
import meteordevelopment.meteorclient.events.render.Render3DEvent;
import meteordevelopment.meteorclient.renderer.ShapeMode;
import meteordevelopment.meteorclient.utils.render.color.Color;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

public final class TheDestroyerDebugRenderer {
   private static final Color PATH_COLOR = new Color(80, 180, 255, 210);
   private static final Color NEXT_NODE_COLOR = new Color(255, 220, 70, 230);
   private static final Color TARGET_COLOR = new Color(255, 80, 110, 230);
   private static final Color STUCK_COLOR = new Color(255, 80, 65, 240);
   private static final Color MODE_COLOR = new Color(110, 255, 165, 190);

   private TheDestroyerDebugRenderer() {
   }

   public static void render(Render3DEvent event, LivingEntity target, List<BlockPos> path, int pathIndex, Enum<?> mode, boolean stuck) {
      if (target != null) {
         renderTarget(event, target, stuck);
      }

      renderPath(event, path, pathIndex, stuck);
      renderModeMarker(event, mode, stuck);
   }

   private static void renderTarget(Render3DEvent event, LivingEntity target, boolean stuck) {
      Box box = target.getBoundingBox().expand(0.04);
      event.renderer.box(box, stuck ? STUCK_COLOR : TARGET_COLOR, stuck ? STUCK_COLOR : TARGET_COLOR, ShapeMode.Lines, 0);
   }

   private static void renderPath(Render3DEvent event, List<BlockPos> path, int pathIndex, boolean stuck) {
      if (path != null && !path.isEmpty()) {
         Color color = stuck ? STUCK_COLOR : PATH_COLOR;

         for (int i = 0; i < path.size() - 1; i++) {
            Vec3d from = nodeCenter(path.get(i));
            Vec3d to = nodeCenter(path.get(i + 1));
            event.renderer.line(from.x, from.y, from.z, to.x, to.y, to.z, color);
         }

         if (pathIndex >= 0 && pathIndex < path.size()) {
            Vec3d center = nodeCenter(path.get(pathIndex));
            double size = 0.18;
            event.renderer
               .box(
                  new Box(center.add(-size, -0.02, -size), center.add(size, size * 1.8, size)),
                  NEXT_NODE_COLOR,
                  NEXT_NODE_COLOR,
                  ShapeMode.Both,
                  0
               );
         }
      }
   }

   private static void renderModeMarker(Render3DEvent event, Enum<?> mode, boolean stuck) {
      if (mode != null && MeteorClient.mc.player != null) {
         Vec3d origin = MeteorClient.mc.player.getLerpedPos(1.0F).add(0.0, 0.08, 0.0);
         double size = stuck ? 0.18 : 0.12;
         Color color = stuck ? STUCK_COLOR : MODE_COLOR;
         event.renderer.box(new Box(origin.add(-size, 0.0, -size), origin.add(size, size, size)), color, color, ShapeMode.Both, 0);
      }
   }

   private static Vec3d nodeCenter(BlockPos pos) {
      return Vec3d.ofBottomCenter(pos).add(0.0, 0.08, 0.0);
   }
}

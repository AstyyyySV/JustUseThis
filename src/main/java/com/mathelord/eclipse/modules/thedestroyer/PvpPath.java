package com.mathelord.eclipse.modules.thedestroyer;

import java.util.List;
import net.minecraft.util.math.BlockPos;

public record PvpPath(List<BlockPos> nodes, double cost) {
   public PvpPath(List<BlockPos> nodes, double cost) {
      nodes = nodes == null ? List.of() : List.copyOf(nodes);
      cost = Math.max(0.0, cost);
      this.nodes = nodes;
      this.cost = cost;
   }

   public boolean isEmpty() {
      return this.nodes.isEmpty();
   }
}

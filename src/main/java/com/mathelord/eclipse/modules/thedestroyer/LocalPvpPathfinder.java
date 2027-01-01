package com.mathelord.eclipse.modules.thedestroyer;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.PriorityQueue;
import java.util.Set;
import net.minecraft.world.World;
import net.minecraft.block.Blocks;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.block.BlockState;
import net.minecraft.world.RaycastContext;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.util.hit.HitResult.Type;
import net.minecraft.world.RaycastContext.FluidHandling;
import net.minecraft.world.RaycastContext.ShapeType;

public final class LocalPvpPathfinder {
   private static final double PLAYER_HALF_WIDTH = 0.31;
   private static final double PLAYER_HEIGHT = 1.82;
   private static final int GOAL_REACH_BLOCKS = 2;
   private static final int PATH_SMOOTH_MAX_LOOKAHEAD = 8;
   private static final int[][] DIRECTIONS = new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}, {1, 1}, {1, -1}, {-1, 1}, {-1, -1}};
   private final World world;
   private final ClientPlayerEntity player;
   private final Map<BlockPos, Boolean> walkableCache = new HashMap<>();
   private final Map<BlockPos, Boolean> passableAirspaceCache = new HashMap<>();
   private final Map<BlockPos, Boolean> bodySpaceCache = new HashMap<>();
   private final Map<BlockPos, Boolean> jumpFromCache = new HashMap<>();

   public LocalPvpPathfinder(World world, ClientPlayerEntity player) {
      this.world = world;
      this.player = player;
   }

   public void clearCache() {
      this.walkableCache.clear();
      this.passableAirspaceCache.clear();
      this.bodySpaceCache.clear();
      this.jumpFromCache.clear();
   }

   public Optional<PvpPath> findPath(BlockPos targetBlock, int searchRadius, int maxNodes) {
      return this.findPath(List.of(targetBlock), searchRadius, maxNodes, 2);
   }

   public Optional<PvpPath> findPathToAny(Collection<BlockPos> targetBlocks, int searchRadius, int maxNodes) {
      return this.findPath(targetBlocks, searchRadius, maxNodes, 0);
   }

   private Optional<PvpPath> findPath(Collection<BlockPos> targetBlocks, int searchRadius, int maxNodes, int goalReachBlocks) {
      BlockPos start = this.nearestWalkable(BlockPos.ofFloored(this.player.getX(), this.player.getY(), this.player.getZ()));
      if (start == null) {
         return Optional.empty();
      } else {
         List<BlockPos> goals = this.normalizedGoals(targetBlocks);
         if (goals.isEmpty()) {
            return Optional.empty();
         } else {
            PriorityQueue<LocalPvpPathfinder.PathNode> open = new PriorityQueue<>(Comparator.comparingDouble(LocalPvpPathfinder.PathNode::estimatedTotalCost));
            Map<BlockPos, LocalPvpPathfinder.PathRecord> records = new HashMap<>();
            LocalPvpPathfinder.PathRecord startRecord = new LocalPvpPathfinder.PathRecord(start, null, 0.0);
            records.put(start, startRecord);
            open.add(new LocalPvpPathfinder.PathNode(start, 0.0, this.heuristic(start, goals)));
            int visited = 0;

            while (!open.isEmpty() && visited++ < maxNodes) {
               LocalPvpPathfinder.PathNode current = open.poll();
               LocalPvpPathfinder.PathRecord currentRecord = records.get(current.pos());
               if (currentRecord != null && !(current.cost() > currentRecord.cost())) {
                  if (this.isPathGoal(current.pos(), goals, goalReachBlocks)) {
                     List<BlockPos> path = this.smoothPath(this.buildPath(currentRecord));
                     return Optional.of(new PvpPath(path, currentRecord.cost()));
                  }

                  for (BlockPos next : this.pathNeighbors(current.pos())) {
                     if (this.withinPathBounds(start, next, goals, searchRadius, goalReachBlocks)) {
                        double nextCost = currentRecord.cost() + this.movementCost(current.pos(), next);
                        LocalPvpPathfinder.PathRecord known = records.get(next);
                        if (known == null || !(nextCost >= known.cost())) {
                           LocalPvpPathfinder.PathRecord nextRecord = new LocalPvpPathfinder.PathRecord(next, currentRecord, nextCost);
                           records.put(next, nextRecord);
                           open.add(new LocalPvpPathfinder.PathNode(next, nextCost, nextCost + this.heuristic(next, goals)));
                        }
                     }
                  }
               }
            }

            return Optional.empty();
         }
      }
   }

   public Optional<BlockPos> nearestWalkableNear(BlockPos pos) {
      return Optional.ofNullable(this.nearestWalkable(pos));
   }

   public boolean isWalkable(BlockPos feetPos) {
      return this.walkableCache.computeIfAbsent(feetPos.toImmutable(), this::computeWalkable);
   }

   private boolean computeWalkable(BlockPos feetPos) {
      if (!this.world.isInBuildLimit(feetPos) || !this.world.isInBuildLimit(feetPos.up())) {
         return false;
      } else if (this.isPassableAirspace(feetPos) && this.isPassableAirspace(feetPos.up())) {
         BlockPos supportPos = feetPos.down();
         BlockState support = this.world.getBlockState(supportPos);
         if (!this.isSafeSupportBlock(supportPos, support)) {
            return false;
         } else if (support.getCollisionShape(this.world, supportPos).isEmpty()) {
            return false;
         } else {
            Box bodyBox = new Box(
               feetPos.getX() + 0.5 - 0.31,
               feetPos.getY(),
               feetPos.getZ() + 0.5 - 0.31,
               feetPos.getX() + 0.5 + 0.31,
               feetPos.getY() + 1.82,
               feetPos.getZ() + 0.5 + 0.31
            );
            return this.world.isSpaceEmpty(this.player, bodyBox);
         }
      } else {
         return false;
      }
   }

   public boolean hasSafeSupport(Vec3d position) {
      BlockPos feet = BlockPos.ofFloored(position.x, position.y, position.z);
      return this.isWalkable(feet) ? true : this.isWalkable(feet.down());
   }

   public boolean hasJumpableLanding(Vec3d position) {
      BlockPos feet = BlockPos.ofFloored(position.x, position.y, position.z);
      return this.isWalkable(feet.up()) || this.isWalkable(feet);
   }

   public boolean canReachDirectly(BlockPos from, BlockPos to) {
      return this.directWalkable(from, to);
   }

   public boolean canSeeTargetFrom(BlockPos feetPos, Vec3d targetPoint) {
      Vec3d eye = Vec3d.ofBottomCenter(feetPos).add(0.0, 1.62, 0.0);
      RaycastContext context = new RaycastContext(eye, targetPoint, ShapeType.COLLIDER, FluidHandling.NONE, this.player);
      return this.world.raycast(context).getType() == Type.MISS;
   }

   private List<BlockPos> pathNeighbors(BlockPos current) {
      List<BlockPos> result = new ArrayList<>(DIRECTIONS.length * 4);

      for (int[] direction : DIRECTIONS) {
         this.addWalkNeighbor(result, current, direction[0], direction[1]);
         this.addJumpGapNeighbor(result, current, direction[0], direction[1]);
      }

      return result;
   }

   private void addWalkNeighbor(List<BlockPos> result, BlockPos current, int dx, int dz) {
      for (int dy = 1; dy >= -2; dy--) {
         BlockPos candidate = current.add(dx, dy, dz);
         if (this.isWalkable(candidate)
            && (dy >= 0 || !this.hasJumpGapLanding(current, dx, dz))
            && (dx == 0 || dz == 0 || !this.isDiagonalBlocked(current, candidate))
            && (dy <= 0 || this.canJumpFrom(current))) {
            result.add(candidate);
            return;
         }
      }
   }

   private void addJumpGapNeighbor(List<BlockPos> result, BlockPos current, int dx, int dz) {
      if (dx == 0 || dz == 0) {
         if (this.canJumpFrom(current)) {
            BlockPos gap = current.add(dx, 0, dz);
            if (!this.isWalkable(gap) && this.isJumpArcClear(gap)) {
               for (int dy = 1; dy >= -1; dy--) {
                  BlockPos landing = current.add(dx * 2, dy, dz * 2);
                  if (this.isWalkable(landing)) {
                     result.add(landing);
                     return;
                  }
               }
            }
         }
      }
   }

   private boolean hasJumpGapLanding(BlockPos current, int dx, int dz) {
      if (dx != 0 && dz != 0) {
         return false;
      } else if (!this.canJumpFrom(current)) {
         return false;
      } else {
         BlockPos gap = current.add(dx, 0, dz);
         if (!this.isWalkable(gap) && this.isJumpArcClear(gap)) {
            for (int dy = 1; dy >= -1; dy--) {
               if (this.isWalkable(current.add(dx * 2, dy, dz * 2))) {
                  return true;
               }
            }

            return false;
         } else {
            return false;
         }
      }
   }

   private List<BlockPos> normalizedGoals(Collection<BlockPos> targetBlocks) {
      if (targetBlocks != null && !targetBlocks.isEmpty()) {
         List<BlockPos> goals = new ArrayList<>(targetBlocks.size());
         Set<BlockPos> seen = new HashSet<>();

         for (BlockPos targetBlock : targetBlocks) {
            if (targetBlock != null && seen.add(targetBlock)) {
               goals.add(targetBlock.toImmutable());
            }
         }

         return goals;
      } else {
         return List.of();
      }
   }

   private boolean withinPathBounds(BlockPos start, BlockPos pos, List<BlockPos> goals, int searchRadius, int goalReachBlocks) {
      if (Math.abs(pos.getX() - start.getX()) <= searchRadius && Math.abs(pos.getZ() - start.getZ()) <= searchRadius) {
         if (Math.abs(pos.getY() - start.getY()) > 4) {
            return false;
         } else {
            int targetSlack = searchRadius + goalReachBlocks;

            for (BlockPos goal : goals) {
               if (Math.abs(pos.getX() - goal.getX()) <= targetSlack && Math.abs(pos.getZ() - goal.getZ()) <= targetSlack) {
                  return true;
               }
            }

            return false;
         }
      } else {
         return false;
      }
   }

   private boolean isPathGoal(BlockPos pos, List<BlockPos> goals, int goalReachBlocks) {
      for (BlockPos goal : goals) {
         int dx = Math.abs(pos.getX() - goal.getX());
         int dz = Math.abs(pos.getZ() - goal.getZ());
         int dy = Math.abs(pos.getY() - goal.getY());
         if (Math.max(dx, dz) <= goalReachBlocks && dy <= 2) {
            return true;
         }
      }

      return false;
   }

   private BlockPos nearestWalkable(BlockPos pos) {
      if (this.isWalkable(pos)) {
         return pos;
      } else {
         for (int dy = 1; dy >= -2; dy--) {
            BlockPos candidate = pos.add(0, dy, 0);
            if (this.isWalkable(candidate)) {
               return candidate;
            }
         }

         return null;
      }
   }

   private boolean isPassableAirspace(BlockPos pos) {
      return this.passableAirspaceCache.computeIfAbsent(pos.toImmutable(), this::computePassableAirspace);
   }

   private boolean computePassableAirspace(BlockPos pos) {
      BlockState state = this.world.getBlockState(pos);
      if (this.isHazardousBlock(state)) {
         return false;
      } else {
         return !state.getFluidState().isEmpty() ? false : state.isAir() || state.getCollisionShape(this.world, pos).isEmpty();
      }
   }

   private boolean isSafeSupportBlock(BlockPos pos, BlockState state) {
      if (state.isAir()) {
         return false;
      } else {
         return !state.getFluidState().isEmpty() ? false : !this.isHazardousBlock(state);
      }
   }

   private boolean isHazardousBlock(BlockState state) {
      return state.isOf(Blocks.COBWEB)
         || state.isOf(Blocks.CACTUS)
         || state.isOf(Blocks.MAGMA_BLOCK)
         || state.isOf(Blocks.FIRE)
         || state.isOf(Blocks.SOUL_FIRE)
         || state.isOf(Blocks.CAMPFIRE)
         || state.isOf(Blocks.SOUL_CAMPFIRE)
         || state.isOf(Blocks.SWEET_BERRY_BUSH)
         || state.isOf(Blocks.WITHER_ROSE)
         || state.isOf(Blocks.POWDER_SNOW);
   }

   private boolean isJumpArcClear(BlockPos pos) {
      return this.isPassableAirspace(pos) && this.isPassableAirspace(pos.up());
   }

   private boolean canJumpFrom(BlockPos pos) {
      return this.jumpFromCache
         .computeIfAbsent(pos.toImmutable(), key -> this.isPassableAirspace(key.up()) && this.isPassableAirspace(key.up(2)));
   }

   private boolean isDiagonalBlocked(BlockPos current, BlockPos candidate) {
      int dx = Integer.compare(candidate.getX(), current.getX());
      int dz = Integer.compare(candidate.getZ(), current.getZ());
      if (dx != 0 && dz != 0) {
         BlockPos currentSideX = current.add(dx, 0, 0);
         BlockPos currentSideZ = current.add(0, 0, dz);
         if (this.hasPassableBodySpace(currentSideX) && this.hasPassableBodySpace(currentSideZ)) {
            if (candidate.getY() == current.getY()) {
               return false;
            } else {
               BlockPos targetSideX = new BlockPos(current.getX() + dx, candidate.getY(), current.getZ());
               BlockPos targetSideZ = new BlockPos(current.getX(), candidate.getY(), current.getZ() + dz);
               return !this.hasPassableBodySpace(targetSideX) || !this.hasPassableBodySpace(targetSideZ);
            }
         } else {
            return true;
         }
      } else {
         return false;
      }
   }

   private boolean hasPassableBodySpace(BlockPos feetPos) {
      return this.bodySpaceCache
         .computeIfAbsent(
            feetPos.toImmutable(),
            key -> this.world.isInBuildLimit(key)
               && this.world.isInBuildLimit(key.up())
               && this.isPassableAirspace(key)
               && this.isPassableAirspace(key.up())
         );
   }

   private double movementCost(BlockPos from, BlockPos to) {
      int dx = Math.abs(to.getX() - from.getX());
      int dz = Math.abs(to.getZ() - from.getZ());
      int dy = to.getY() - from.getY();
      double horizontal = dx != 0 && dz != 0 ? Math.sqrt(2.0) : Math.max(dx, dz);
      double vertical = dy > 0 ? dy * 1.35 : Math.abs(dy) * 0.45;
      return horizontal + vertical;
   }

   private double heuristic(BlockPos from, List<BlockPos> goals) {
      double best = Double.MAX_VALUE;

      for (BlockPos goal : goals) {
         best = Math.min(best, this.heuristic(from, goal));
      }

      return best == Double.MAX_VALUE ? 0.0 : best;
   }

   private double heuristic(BlockPos from, BlockPos goal) {
      int dx = Math.abs(from.getX() - goal.getX());
      int dz = Math.abs(from.getZ() - goal.getZ());
      int dy = Math.abs(from.getY() - goal.getY());
      int diagonal = Math.min(dx, dz);
      int straight = Math.max(dx, dz) - diagonal;
      return diagonal * Math.sqrt(2.0) + straight + dy * 0.65;
   }

   private List<BlockPos> buildPath(LocalPvpPathfinder.PathRecord end) {
      List<BlockPos> reversed = new ArrayList<>();

      for (LocalPvpPathfinder.PathRecord current = end; current != null; current = current.previous()) {
         reversed.add(current.pos());
      }

      List<BlockPos> ordered = new ArrayList<>(reversed.size());

      for (int i = reversed.size() - 1; i >= 0; i--) {
         ordered.add(reversed.get(i));
      }

      return ordered;
   }

   private List<BlockPos> smoothPath(List<BlockPos> path) {
      if (path.size() <= 2) {
         return path;
      } else {
         List<BlockPos> smoothed = new ArrayList<>();
         int index = 0;
         smoothed.add(path.get(index));

         while (index < path.size() - 1) {
            int next = index + 1;
            int furthestCandidate = Math.min(path.size() - 1, index + 8);

            for (int candidate = furthestCandidate; candidate > next; candidate--) {
               if (this.directWalkable(path.get(index), path.get(candidate))) {
                  next = candidate;
                  break;
               }
            }

            smoothed.add(path.get(next));
            index = next;
         }

         return smoothed;
      }
   }

   private boolean directWalkable(BlockPos from, BlockPos to) {
      Vec3d start = Vec3d.ofBottomCenter(from);
      Vec3d end = Vec3d.ofBottomCenter(to);
      double distance = start.distanceTo(end);
      int samples = Math.max(2, (int)Math.ceil(distance * 4.0));
      BlockPos previous = from;

      for (int i = 1; i <= samples; i++) {
         double t = (double)i / samples;
         Vec3d point = start.lerp(end, t);
         BlockPos sample = this.nearestWalkable(BlockPos.ofFloored(point.x, point.y, point.z));
         if (sample == null) {
            return false;
         }

         if (Math.abs(sample.getY() - previous.getY()) > 1) {
            return false;
         }

         if (this.horizontalBlockDistance(previous, sample) > 1) {
            return false;
         }

         previous = sample;
      }

      return true;
   }

   private int horizontalBlockDistance(BlockPos a, BlockPos b) {
      return Math.max(Math.abs(a.getX() - b.getX()), Math.abs(a.getZ() - b.getZ()));
   }

   private record PathNode(BlockPos pos, double cost, double estimatedTotalCost) {
   }

   private record PathRecord(BlockPos pos, LocalPvpPathfinder.PathRecord previous, double cost) {
   }
}

package com.mathelord.eclipse.modules;

import com.mathelord.eclipse.combat.Access;
import com.mathelord.eclipse.EclipseAddon;
import com.mathelord.eclipse.aim.AimAngles;
import com.mathelord.eclipse.aim.AimMath;
import com.mathelord.eclipse.aim.AimSmoothingProfile;
import com.mathelord.eclipse.aim.SilentAimRequest;
import com.mathelord.eclipse.aim.SilentAimSystem;
import com.mathelord.eclipse.aim.SmoothingMode;
import com.mathelord.eclipse.input.RealClickSimulator;
import com.mathelord.eclipse.util.InventorySlots;
import java.util.concurrent.ThreadLocalRandom;
import meteordevelopment.meteorclient.events.render.Render3DEvent;
import meteordevelopment.meteorclient.events.world.TickEvent.Pre;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.settings.IntSetting.Builder;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.systems.modules.Modules;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.entity.Entity;
import net.minecraft.entity.decoration.EndCrystalEntity;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.block.Blocks;
import net.minecraft.block.Block;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Box;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.block.BlockState;
import net.minecraft.network.packet.c2s.play.UpdateSelectedSlotC2SPacket;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.EntityHitResult;
import org.lwjgl.glfw.GLFW;

public class CrystalAuraPlus extends Module {
   private static final String AIM_OWNER = "crystal-aura-plus";
   private static final float AIM_THRESHOLD = 25.0F;
   private static final double REACH = 4.5;
   private static final int AIM_TIMEOUT = 8;
   private static final int OBS_SPAWN_TIMEOUT = 5;
   private static final int CRYSTAL_SPAWN_TIMEOUT = 5;
   private static final int AUTO_SEARCH_RADIUS = 2;
   private static final int AUTO_FOUR_CRYSTAL_CHANCE = 8;
   private static final int AUTO_THREE_OR_MORE_CRYSTAL_CHANCE = 30;
   private static final double AUTO_DEFAULT_TARGET_DISTANCE = 1.45;
   private static final double AUTO_TARGET_DISTANCE_RANDOM = 0.32;
   private static final double AUTO_MIN_TARGET_DISTANCE = 1.05;
   private final SettingGroup sgGeneral = this.settings.getDefaultGroup();
   private final Setting<Integer> placeDelay = this.sgGeneral
      .add(
         ((Builder)((Builder)((Builder)new Builder().name("place-delay")).description("Ticks to wait after placing a crystal before breaking it."))
               .defaultValue(0))
            .range(0, 10)
            .sliderRange(0, 5)
            .build()
      );
   private final Setting<Integer> breakDelay = this.sgGeneral
      .add(
         ((Builder)((Builder)((Builder)new Builder().name("break-delay")).description("Ticks to wait after breaking before placing the next crystal."))
               .defaultValue(0))
            .range(0, 10)
            .sliderRange(0, 5)
            .build()
      );
   private final Setting<Double> aimSpeed = this.sgGeneral
      .add(
         ((meteordevelopment.meteorclient.settings.DoubleSetting.Builder)((meteordevelopment.meteorclient.settings.DoubleSetting.Builder)new meteordevelopment.meteorclient.settings.DoubleSetting.Builder()
                  .name("aim-speed"))
               .description("Silent aim interpolation speed toward placement and break targets."))
            .defaultValue(1.0)
            .range(0.1, 1.0)
            .sliderRange(0.1, 1.0)
            .build()
      );
   private CrystalAuraPlus.Phase phase = CrystalAuraPlus.Phase.IDLE;
   private BlockPos obsidianTarget;
   private BlockHitResult obsPlacementHit;
   private EndCrystalEntity targetCrystal;
   private int delayTicks;
   private int aimWaitTicks;
   private Vec3d aimTarget;
   private boolean automaticSequence;
   private int automaticRestoreSlot = -1;
   private int automaticCyclesRemaining;
   private double automaticTargetDistance = 1.45;
   private int automaticPreferredSide;
   private long automaticPlacementSeed;

   public CrystalAuraPlus() {
      super(EclipseAddon.ECLIPSE_CATEGORY, "crystal-aura+", "Hold RMB with a crystal in hand: auto-places obsidian where you look, then cycles crystals on it.");
   }

   public void onDeactivate() {
      this.reset();
   }

   public boolean queueSilentAuraCombo(Entity target) {
      if (!this.canStartSilentAuraCombo(target)) {
         return false;
      } else {
         this.randomizeAutomaticPlacement();
         CrystalAuraPlus.PlacementCandidate candidate = this.findBestSilentAuraBase(target);
         if (candidate == null) {
            return false;
         } else {
            this.automaticSequence = true;
            this.automaticRestoreSlot = this.resolveAutomaticRestoreSlot();
            this.automaticCyclesRemaining = this.rollAutomaticCrystalCount();
            this.obsidianTarget = candidate.basePos();
            this.obsPlacementHit = candidate.obsidianPlacementHit();
            this.targetCrystal = null;
            this.delayTicks = 0;
            this.aimWaitTicks = 0;
            if (candidate.needsObsidian()) {
               this.aimTarget = this.faceCenter(this.obsPlacementHit.getBlockPos(), this.obsPlacementHit.getSide());
               this.phase = CrystalAuraPlus.Phase.AIMING_OBS;
            } else {
               this.aimTarget = this.topOf(this.obsidianTarget);
               this.phase = CrystalAuraPlus.Phase.AIMING_PLACE;
            }

            return true;
         }
      }
   }

   public boolean canStartSilentAuraCombo(Entity target) {
      return this.isActive()
         && this.phase == CrystalAuraPlus.Phase.IDLE
         && this.canRunAutomaticSequence(target)
         && this.hasHotbarItem(Items.END_CRYSTAL)
         && this.findBestSilentAuraBase(target) != null;
   }

   public boolean isBusy() {
      return this.isActive() && this.phase != CrystalAuraPlus.Phase.IDLE;
   }

   public CrystalAuraPlus.CrystalPvpAnchor getCrystalPvpAnchor(Entity target) {
      if (!this.isActive() || !this.canRunAutomaticSequence(target)) {
         return null;
      } else if (this.automaticSequence && this.obsidianTarget != null) {
         return this.crystalPvpAnchor(this.obsidianTarget, target, true);
      } else {
         CrystalAuraPlus.PlacementCandidate candidate = this.findBestSilentAuraBase(target);
         return candidate == null ? null : this.crystalPvpAnchor(candidate.basePos(), target, false);
      }
   }

   @EventHandler
   private void onTick(Pre event) {
      if (!Access.allowed()) { if (this.isActive()) { this.warning("Blocked: only your own world, as OP, or a server without other players."); this.toggle(); } return; }
      if (this.mc.player != null && this.mc.world != null && this.mc.currentScreen == null && this.mc.getWindow() != null) {
         boolean rmbHeld = GLFW.glfwGetMouseButton(this.mc.getWindow().getHandle(), 1) == 1;
         if (!rmbHeld && !this.automaticSequence) {
            this.reset();
         } else {
            if (this.phase != CrystalAuraPlus.Phase.IDLE) {
               this.mc.options.useKey.setPressed(false);
            }

            switch (this.phase) {
               case IDLE:
                  if (this.automaticSequence || !rmbHeld) {
                     return;
                  }

                  if (this.shouldDeferManualStartForSilentAura()) {
                     return;
                  }

                  if (!this.mc.player.getMainHandStack().isOf(Items.END_CRYSTAL)) {
                     return;
                  }

                  if (!(this.mc.crosshairTarget instanceof BlockHitResult hit)) {
                     return;
                  }

                  BlockPos var7 = hit.getBlockPos();
                  Direction face = hit.getSide();
                  BlockPos targetPos = this.isObsidianOrBedrock(var7) ? var7 : var7.offset(face);
                  if (!this.canBeObsidianBase(targetPos)) {
                     return;
                  }

                  this.mc.options.useKey.setPressed(false);
                  this.obsidianTarget = targetPos;
                  this.obsPlacementHit = hit;
                  if (this.isObsidianOrBedrock(this.obsidianTarget)) {
                     this.aimTarget = this.topOf(this.obsidianTarget);
                     this.aimWaitTicks = 0;
                     this.phase = CrystalAuraPlus.Phase.AIMING_PLACE;
                  } else {
                     this.aimTarget = this.faceCenter(var7, face);
                     this.aimWaitTicks = 0;
                     this.phase = CrystalAuraPlus.Phase.AIMING_OBS;
                  }
                  break;
               case AIMING_OBS:
                  this.aimWaitTicks++;
                  if (!this.ensureSlot(Items.OBSIDIAN)) {
                     this.reset();
                     return;
                  }

                  if (this.isAimed(this.aimTarget) || this.aimWaitTicks >= 8) {
                     if (!this.placeBlock(this.obsPlacementHit)) {
                        this.reset();
                        return;
                     }

                     this.delayTicks = 0;
                     this.aimWaitTicks = 0;
                     this.phase = CrystalAuraPlus.Phase.WAIT_OBS;
                  }
                  break;
               case WAIT_OBS:
                  if (this.isObsidianOrBedrock(this.obsidianTarget)) {
                     this.aimTarget = this.topOf(this.obsidianTarget);
                     this.aimWaitTicks = 0;
                     this.phase = CrystalAuraPlus.Phase.AIMING_PLACE;
                  } else if (++this.delayTicks > 5) {
                     this.reset();
                  }
                  break;
               case AIMING_PLACE:
                  if (!this.isObsidianOrBedrock(this.obsidianTarget)) {
                     this.reset();
                     return;
                  }

                  this.aimTarget = this.topOf(this.obsidianTarget);
                  this.aimWaitTicks++;
                  if (!this.ensureSlot(Items.END_CRYSTAL)) {
                     this.reset();
                     return;
                  }

                  if (this.isAimed(this.aimTarget) || this.aimWaitTicks >= 8) {
                     if (!this.placeBlock(new BlockHitResult(this.topOf(this.obsidianTarget), Direction.UP, this.obsidianTarget, false))) {
                        this.reset();
                        return;
                     }

                     this.delayTicks = this.automaticSequence ? 0 : (Integer)this.placeDelay.get();
                     this.aimWaitTicks = 0;
                     this.phase = CrystalAuraPlus.Phase.WAIT_PLACE;
                  }
                  break;
               case WAIT_PLACE:
                  if (this.delayTicks > 0 && --this.delayTicks > 0) {
                     return;
                  }

                  this.targetCrystal = this.findCrystal(this.obsidianTarget);
                  if (this.targetCrystal == null) {
                     this.delayTicks = 0;
                     if (++this.aimWaitTicks > 5) {
                        this.reset();
                     }

                     return;
                  }

                  this.aimTarget = this.midpoint(this.targetCrystal);
                  this.aimWaitTicks = 0;
                  this.phase = CrystalAuraPlus.Phase.AIMING_BREAK;
                  break;
               case AIMING_BREAK:
                  if (this.targetCrystal != null && !this.targetCrystal.isRemoved()) {
                     this.aimTarget = this.midpoint(this.targetCrystal);
                     this.aimWaitTicks++;
                     if (this.isAimed(this.aimTarget) || this.aimWaitTicks >= 8) {
                        if (!this.breakCrystal(this.targetCrystal)) {
                           this.reset();
                           return;
                        }

                        this.targetCrystal = null;
                        this.aimWaitTicks = 0;
                        if (this.automaticSequence) {
                           this.automaticCyclesRemaining--;
                           if (this.automaticCyclesRemaining <= 0) {
                              this.reset();
                           } else {
                              this.delayTicks = 0;
                              this.nextCycle();
                           }
                        } else {
                           this.delayTicks = (Integer)this.breakDelay.get();
                           if (this.delayTicks <= 0) {
                              this.nextCycle();
                           } else {
                              this.phase = CrystalAuraPlus.Phase.WAIT_BREAK;
                           }
                        }
                     }
                     break;
                  }

                  if (this.automaticSequence) {
                     this.reset();
                  } else {
                     this.nextCycle();
                  }

                  return;
               case WAIT_BREAK:
                  if (this.delayTicks > 0 && --this.delayTicks > 0) {
                     return;
                  }

                  this.nextCycle();
            }
         }
      } else {
         this.reset();
      }
   }

   @EventHandler
   private void onRender3d(Render3DEvent event) {
      if (!Access.allowed()) { return; }
      if (this.mc.player != null && this.phase != CrystalAuraPlus.Phase.IDLE && this.aimTarget != null) {
         AimAngles angles = AimMath.anglesTo(this.mc.player, this.aimTarget);
         SilentAimSystem.get()
            .apply(
               event,
               SilentAimRequest.builder("crystal-aura-plus", angles)
                  .priority(110)
                  .targetPoint(this.aimTarget)
                  .smoothingProfile(new AimSmoothingProfile(SmoothingMode.Humanized, (Double)this.aimSpeed.get(), 180.0, 90.0, 0.35, 0.04))
                  .targetResponse(30.0)
                  .rotationMultiplier(2.4)
                  .shortestYawPath(true)
                  .build()
            );
      } else {
         SilentAimSystem.get().clearOwner("crystal-aura-plus");
      }
   }

   private boolean placeBlock(BlockHitResult hit) {
      if (hit == null) {
         return false;
      } else {
         HitResult prev = this.mc.crosshairTarget;
         this.mc.crosshairTarget = hit;

         boolean var3;
         try {
            var3 = RealClickSimulator.rightClick();
         } finally {
            this.mc.crosshairTarget = prev;
         }

         return var3;
      }
   }

   private boolean breakCrystal(EndCrystalEntity crystal) {
      if (crystal == null) {
         return false;
      } else {
         Entity prevEntity = this.mc.targetedEntity;
         HitResult prevHit = this.mc.crosshairTarget;
         this.mc.targetedEntity = crystal;
         this.mc.crosshairTarget = new EntityHitResult(crystal);

         boolean var4;
         try {
            var4 = RealClickSimulator.leftClick();
         } finally {
            this.mc.targetedEntity = prevEntity;
            this.mc.crosshairTarget = prevHit;
         }

         return var4;
      }
   }

   private void nextCycle() {
      if (!this.isObsidianOrBedrock(this.obsidianTarget)) {
         this.reset();
      } else {
         this.aimTarget = this.topOf(this.obsidianTarget);
         this.aimWaitTicks = 0;
         this.phase = CrystalAuraPlus.Phase.AIMING_PLACE;
         if (!this.ensureSlot(Items.END_CRYSTAL)) {
            this.reset();
         }
      }
   }

   private boolean canBeObsidianBase(BlockPos pos) {
      if (pos != null && this.mc.world != null && this.mc.player != null) {
         BlockState state = this.mc.world.getBlockState(pos);
         Block block = state.getBlock();
         boolean placeable = state.isAir() || block == Blocks.OBSIDIAN || block == Blocks.BEDROCK;
         if (!placeable) {
            return false;
         } else if (!this.mc.world.getBlockState(pos.up()).isAir()) {
            return false;
         } else if (!this.mc.world.getBlockState(pos.up().up()).isAir()) {
            return false;
         } else {
            return this.hasBlockingEntityAbove(pos) ? false : this.mc.player.getEyePos().distanceTo(this.topOf(pos)) <= 4.5;
         }
      } else {
         return false;
      }
   }

   private boolean isObsidianOrBedrock(BlockPos pos) {
      if (pos != null && this.mc.world != null) {
         Block block = this.mc.world.getBlockState(pos).getBlock();
         return block == Blocks.OBSIDIAN || block == Blocks.BEDROCK;
      } else {
         return false;
      }
   }

   private EndCrystalEntity findCrystal(BlockPos obsPos) {
      if (this.mc.world == null) {
         return null;
      } else {
         Vec3d c = this.topOf(obsPos);
         Box box = new Box(c.x - 1.0, c.y - 0.5, c.z - 1.0, c.x + 1.0, c.y + 3.0, c.z + 1.0);
         EndCrystalEntity closest = null;
         double best = Double.MAX_VALUE;

         for (EndCrystalEntity e : this.mc.world.getEntitiesByClass(EndCrystalEntity.class, box, e2 -> !e2.isRemoved())) {
            double d = e.getLerpedPos(1.0F).squaredDistanceTo(c);
            if (d < best) {
               best = d;
               closest = e;
            }
         }

         return closest;
      }
   }

   private Vec3d topOf(BlockPos pos) {
      return new Vec3d(pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5);
   }

   private Vec3d faceCenter(BlockPos pos, Direction face) {
      return new Vec3d(
         pos.getX() + 0.5 + face.getOffsetX() * 0.5,
         pos.getY() + 0.5 + face.getOffsetY() * 0.5,
         pos.getZ() + 0.5 + face.getOffsetZ() * 0.5
      );
   }

   private Vec3d midpoint(EndCrystalEntity crystal) {
      return new Vec3d(crystal.getX(), crystal.getY() + crystal.getHeight() * 0.5, crystal.getZ());
   }

   private boolean isAimed(Vec3d target) {
      if (this.mc.player == null) {
         return false;
      } else {
         AimAngles t = AimMath.anglesTo(this.mc.player, target);
         AimAngles c = AimMath.currentAngles(this.mc.player);
         return Math.abs(MathHelper.wrapDegrees(c.yaw() - t.yaw())) <= 25.0F && Math.abs(c.pitch() - t.pitch()) <= 25.0F;
      }
   }

   private CrystalAuraPlus.PlacementCandidate findBestSilentAuraBase(Entity target) {
      if (this.mc.player != null && this.mc.world != null && target != null) {
         int centerX = MathHelper.floor(target.getX());
         int centerY = MathHelper.floor(target.getY()) - 1;
         int centerZ = MathHelper.floor(target.getZ());
         Vec3d targetPos = target.getLerpedPos(1.0F);
         Vec3d eyePos = this.mc.player.getEyePos();
         boolean canPlaceObsidian = this.hasHotbarItem(Items.OBSIDIAN);
         CrystalAuraPlus.PlacementCandidate best = null;
         double bestScore = Double.MAX_VALUE;

         for (int y = centerY - 1; y <= centerY + 1; y++) {
            for (int x = centerX - 2; x <= centerX + 2; x++) {
               for (int z = centerZ - 2; z <= centerZ + 2; z++) {
                  BlockPos basePos = new BlockPos(x, y, z);
                  if (this.canBeObsidianBase(basePos)) {
                     boolean existingBase = this.isObsidianOrBedrock(basePos);
                     BlockHitResult placementHit = null;
                     if (!existingBase) {
                        if (!canPlaceObsidian) {
                           continue;
                        }

                        placementHit = this.findObsidianPlacementHit(basePos);
                        if (placementHit == null) {
                           continue;
                        }
                     }

                     double score = this.scoreSilentAuraBase(basePos, targetPos, eyePos, existingBase);
                     if (score < bestScore) {
                        bestScore = score;
                        best = new CrystalAuraPlus.PlacementCandidate(basePos, placementHit, !existingBase);
                     }
                  }
               }
            }
         }

         return best;
      } else {
         return null;
      }
   }

   private double scoreSilentAuraBase(BlockPos basePos, Vec3d targetPos, Vec3d eyePos, boolean existingBase) {
      Vec3d top = this.topOf(basePos);
      double offsetX = top.x - targetPos.x;
      double offsetZ = top.z - targetPos.z;
      double targetHorizontalDistance = Math.sqrt(offsetX * offsetX + offsetZ * offsetZ);
      double playerToTargetX = targetPos.x - this.mc.player.getX();
      double playerToTargetZ = targetPos.z - this.mc.player.getZ();
      double playerToTargetLength = Math.sqrt(playerToTargetX * playerToTargetX + playerToTargetZ * playerToTargetZ);
      double inlinePenalty = 0.0;
      double towardPlayerPenalty = 0.0;
      double sidePenalty = 0.0;
      if (targetHorizontalDistance > 0.001 && playerToTargetLength > 0.001) {
         double offsetUnitX = offsetX / targetHorizontalDistance;
         double offsetUnitZ = offsetZ / targetHorizontalDistance;
         double approachUnitX = playerToTargetX / playerToTargetLength;
         double approachUnitZ = playerToTargetZ / playerToTargetLength;
         double alongApproach = offsetUnitX * approachUnitX + offsetUnitZ * approachUnitZ;
         double side = Math.signum(approachUnitX * offsetUnitZ - approachUnitZ * offsetUnitX);
         inlinePenalty = Math.abs(alongApproach) * 18.0;
         towardPlayerPenalty = Math.max(0.0, -alongApproach - 0.22) * 42.0;
         if (this.automaticPreferredSide != 0 && side != 0.0 && side != this.automaticPreferredSide) {
            sidePenalty = 4.5;
         }
      }

      double distancePenalty = Math.abs(targetHorizontalDistance - this.automaticTargetDistance) * 13.0;
      double tooClosePenalty = Math.max(0.0, 1.05 - targetHorizontalDistance) * 36.0;
      double playerDistance = eyePos.squaredDistanceTo(top);
      double reachComfort = Math.max(0.0, eyePos.distanceTo(top) - 3.375);
      return distancePenalty
         + tooClosePenalty
         + inlinePenalty
         + towardPlayerPenalty
         + sidePenalty
         + playerDistance * 0.08
         + reachComfort * 5.0
         + (existingBase ? 0.0 : 4.0)
         + this.placementJitter(basePos);
   }

   private void randomizeAutomaticPlacement() {
      ThreadLocalRandom random = ThreadLocalRandom.current();
      this.automaticTargetDistance = 1.45 + random.nextDouble(-0.32, 0.32);
      this.automaticPreferredSide = random.nextBoolean() ? 1 : -1;
      this.automaticPlacementSeed = random.nextLong();
   }

   private int rollAutomaticCrystalCount() {
      int roll = ThreadLocalRandom.current().nextInt(100);
      if (roll < 8) {
         return 4;
      } else {
         return roll < 30 ? 3 : 2;
      }
   }

   private CrystalAuraPlus.CrystalPvpAnchor crystalPvpAnchor(BlockPos basePos, Entity target, boolean activeSequence) {
      if (basePos != null && target != null && this.mc.player != null) {
         Vec3d topPoint = this.topOf(basePos);
         double targetDistance = this.horizontalDistance(topPoint, target.getLerpedPos(1.0F));
         double playerDistance = this.horizontalDistance(topPoint, this.mc.player.getLerpedPos(1.0F));
         return new CrystalAuraPlus.CrystalPvpAnchor(basePos, topPoint, targetDistance, playerDistance, activeSequence);
      } else {
         return null;
      }
   }

   private double horizontalDistance(Vec3d from, Vec3d to) {
      return Math.hypot(to.x - from.x, to.z - from.z);
   }

   private double placementJitter(BlockPos pos) {
      long hash = pos.asLong() ^ this.automaticPlacementSeed;
      hash ^= hash >>> 33;
      hash *= -49064778989728563L;
      hash ^= hash >>> 33;
      double unit = (hash & 1023L) / 1023.0;
      return (unit - 0.5) * 1.35;
   }

   private BlockHitResult findObsidianPlacementHit(BlockPos targetPos) {
      Direction[] preferredFaces = new Direction[]{
         Direction.UP, Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST, Direction.DOWN
      };

      for (Direction face : preferredFaces) {
         BlockPos hitPos = targetPos.offset(face.getOpposite());
         if (this.mc.world != null && !this.mc.world.getBlockState(hitPos).isAir()) {
            return new BlockHitResult(this.faceCenter(hitPos, face), face, hitPos, false);
         }
      }

      return null;
   }

   private boolean hasBlockingEntityAbove(BlockPos pos) {
      if (this.mc.world == null) {
         return true;
      } else {
         Box crystalSpace = new Box(
            pos.getX(), pos.getY() + 1.0, pos.getZ(), pos.getX() + 1.0, pos.getY() + 3.0, pos.getZ() + 1.0
         );
         return !this.mc.world.getOtherEntities(null, crystalSpace, entity -> !entity.isRemoved()).isEmpty();
      }
   }

   private boolean canRunAutomaticSequence(Entity target) {
      return this.mc.player != null
         && this.mc.world != null
         && this.mc.interactionManager != null
         && this.mc.currentScreen == null
         && target != null
         && target != this.mc.player
         && !target.isRemoved()
         && target.isAlive();
   }

   private boolean shouldDeferManualStartForSilentAura() {
      SilentAura silentAura = (SilentAura)Modules.get().get(SilentAura.class);
      return silentAura != null && silentAura.isActive() && silentAura.getCurrentAimTarget() != null;
   }

   private boolean hasHotbarItem(Item item) {
      return this.findHotbarSlot(item) >= 0;
   }

   private int findHotbarSlot(Item item) {
      if (this.mc.player != null && item != null) {
         for (int i = 0; i < 9; i++) {
            if (this.mc.player.getInventory().getStack(i).isOf(item)) {
               return i;
            }
         }

         return -1;
      } else {
         return -1;
      }
   }

   private boolean ensureSlot(Item item) {
      if (this.mc.player == null) {
         return false;
      } else {
         int slot = this.findHotbarSlot(item);
         return slot < 0 ? false : this.selectHotbarSlot(slot);
      }
   }

   private boolean selectHotbarSlot(int slot) {
      if (this.mc.player != null && slot >= 0 && slot <= 8) {
         if (InventorySlots.selected(this.mc.player.getInventory()) == slot) {
            return true;
         } else if (this.mc.currentScreen == null && RealClickSimulator.hotbarSlot(slot) && InventorySlots.selected(this.mc.player.getInventory()) == slot) {
            return true;
         } else {
            InventorySlots.select(this.mc.player.getInventory(), slot);
            if (this.mc.player.networkHandler != null) {
               this.mc.player.networkHandler.sendPacket(new UpdateSelectedSlotC2SPacket(slot));
            }

            return InventorySlots.selected(this.mc.player.getInventory()) == slot;
         }
      } else {
         return false;
      }
   }

   private void restoreAutomaticSlot() {
      if (this.automaticSequence && this.automaticRestoreSlot >= 0) {
         this.selectHotbarSlot(this.automaticRestoreSlot);
      }
   }

   private int resolveAutomaticRestoreSlot() {
      if (this.mc.player == null) {
         return -1;
      } else {
         HitSwap hitSwap = (HitSwap)Modules.get().get(HitSwap.class);
         if (hitSwap != null && hitSwap.isActive()) {
            int restoreSlot = hitSwap.preferredRestoreSlot();
            if (restoreSlot >= 0) {
               return restoreSlot;
            }
         }

         return InventorySlots.selected(this.mc.player.getInventory());
      }
   }

   private void reset() {
      this.restoreAutomaticSlot();
      this.phase = CrystalAuraPlus.Phase.IDLE;
      this.obsidianTarget = null;
      this.obsPlacementHit = null;
      this.targetCrystal = null;
      this.delayTicks = 0;
      this.aimWaitTicks = 0;
      this.aimTarget = null;
      this.automaticSequence = false;
      this.automaticRestoreSlot = -1;
      this.automaticCyclesRemaining = 0;
      this.automaticTargetDistance = 1.45;
      this.automaticPreferredSide = 0;
      this.automaticPlacementSeed = 0L;
      SilentAimSystem.get().clearOwner("crystal-aura-plus");
   }

   public record CrystalPvpAnchor(BlockPos basePos, Vec3d topPoint, double targetDistance, double playerDistance, boolean activeSequence) {
   }

   private static enum Phase {
      IDLE,
      AIMING_OBS,
      WAIT_OBS,
      AIMING_PLACE,
      WAIT_PLACE,
      AIMING_BREAK,
      WAIT_BREAK;
   }

   private record PlacementCandidate(BlockPos basePos, BlockHitResult obsidianPlacementHit, boolean needsObsidian) {
   }
}

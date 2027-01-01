package com.mathelord.eclipse.modules;

import com.mathelord.eclipse.combat.Access;
import com.mathelord.eclipse.EclipseAddon;
import com.mathelord.eclipse.aim.AimAngles;
import com.mathelord.eclipse.aim.AimDebugMode;
import com.mathelord.eclipse.aim.AimMath;
import com.mathelord.eclipse.aim.AimSmoothingProfile;
import com.mathelord.eclipse.aim.SilentAimRequest;
import com.mathelord.eclipse.aim.SilentAimSystem;
import com.mathelord.eclipse.aim.StrafeAimAssist;
import com.mathelord.eclipse.modules.thedestroyer.LocalPvpPathfinder;
import com.mathelord.eclipse.modules.thedestroyer.PvpPath;
import com.mathelord.eclipse.modules.thedestroyer.TheDestroyerDebugRenderer;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;
import meteordevelopment.meteorclient.events.entity.player.AttackEntityEvent;
import meteordevelopment.meteorclient.events.render.Render3DEvent;
import meteordevelopment.meteorclient.events.world.TickEvent.Pre;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.settings.DoubleSetting.Builder;
import meteordevelopment.meteorclient.systems.friends.Friends;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.systems.modules.Modules;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.world.World;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.util.math.MathHelper;
import net.minecraft.client.network.ClientPlayerEntity;

public class TheDestroyer extends Module {
   private static final String AIM_OWNER = "thedestroyer";
   private static final int AIM_PRIORITY = 90;
   private static final double TARGET_RESPONSE = 18.0;
   private static final double STRAFE_TARGET_RESPONSE = 52.0;
   private static final double STRAFE_AIM_BOOST = 0.35;
   private static final double BODY_AIM_HEIGHT = 0.72;
   private static final double STOP_HYSTERESIS = 0.15;
   private static final double BACKUP_MARGIN = 0.65;
   private static final double MIN_BACKUP_DISTANCE = 0.8;
   private static final double CHASE_JUMP_SPRINT_BUFFER = 0.7;
   private static final double GAP_RETREAT_DISTANCE = 4.0;
   private static final int GAP_AIM_PRIORITY = 120;
   private static final double STEER_THRESHOLD_DEGREES = 10.0;
   private static final double JUMP_TARGET_HEIGHT_DELTA = 0.75;
   private static final double JUMP_TARGET_DISTANCE = 4.0;
   private static final double PATHFIND_VERTICAL_DELTA = 1.15;
   private static final double PATH_NODE_REACH_DISTANCE = 0.75;
   private static final double PATH_GOAL_REACH_DISTANCE = 0.95;
   private static final double PATH_JUMP_HEIGHT_DELTA = 0.45;
   private static final double PATH_TARGET_MOVE_RECALCULATE_DISTANCE_SQ = 1.0;
   private static final int PATH_MAX_COMBAT_GOALS = 14;
   private static final int DEFAULT_PATH_SCAN_RADIUS = 24;
   private static final int MIN_PATH_NODE_BUDGET = 512;
   private static final int MAX_EFFECTIVE_PATH_NODE_BUDGET = 3000;
   private static final double COMBO_STRAFE_DISTANCE_BUFFER = 0.35;
   private static final double COMBO_BACKUP_BUFFER = 1.15;
   private static final double COMBO_START_MAX_YAW_GAP = 55.0;
   private static final double COMBO_DRIVE_MIN_DISTANCE = 0.95;
   private static final double COMBO_DRIVE_SPRINT_DISTANCE = 1.25;
   private static final int NORMAL_COMBO_HIT_WINDOW_TICKS = 12;
   private static final int PATH_RECALCULATE_TICKS = 8;
   private static final int STUCK_SAMPLE_TICKS = 12;
   private static final int STUCK_TRIGGER_SAMPLES = 2;
   private static final int STUCK_RECOVERY_TICKS = 10;
   private static final float CRIT_JUMP_SPRINT_CANCEL_COOLDOWN = 0.88F;
   private static final double SPRINT_RESET_TRIGGER_RANGE = 3.35;
   private static final int SPRINT_RESET_MIN_INTERVAL_TICKS = 6;
   private static final float COOLDOWN_REENGAGE_THRESHOLD = 0.84F;
   private static final double CRYSTAL_AGGRESSIVE_SIDE_OFFSET = 1.65;
   private static final double CRYSTAL_BALANCED_SIDE_OFFSET = 2.05;
   private static final double CRYSTAL_DEFENSIVE_SIDE_OFFSET = 2.45;
   private static final double CRYSTAL_AGGRESSIVE_TARGET_MIN_DISTANCE = 2.0;
   private static final double CRYSTAL_BALANCED_TARGET_MIN_DISTANCE = 2.35;
   private static final double CRYSTAL_DEFENSIVE_TARGET_MIN_DISTANCE = 2.75;
   private static final double CRYSTAL_AGGRESSIVE_BASE_MIN_DISTANCE = 2.15;
   private static final double CRYSTAL_BALANCED_BASE_MIN_DISTANCE = 2.45;
   private static final double CRYSTAL_DEFENSIVE_BASE_MIN_DISTANCE = 2.8;
   private static final double CRYSTAL_BASE_REACH_COMFORT_DISTANCE = 4.15;
   private static final double CRYSTAL_FORWARD_COMMIT_DISTANCE = 0.75;
   private static final double CRYSTAL_INLINE_DOT_LIMIT = 0.65;
   private final SettingGroup sgGeneral = this.settings.getDefaultGroup();
   private final SettingGroup sgPvp = this.settings.createGroup("PvP Movement");
   private final SettingGroup sgPathing = this.settings.createGroup("Pathfinding");
   private final SettingGroup sgDebug = this.settings.createGroup("Debug");
   private final Setting<Double> range = this.sgGeneral
      .add(
         ((Builder)((Builder)new Builder().name("range")).description("Maximum distance for selecting a player to follow."))
            .defaultValue(32.0)
            .range(4.0, 128.0)
            .sliderRange(8.0, 64.0)
            .build()
      );
   private final Setting<Double> stopDistance = this.sgGeneral
      .add(
         ((Builder)((Builder)new Builder().name("stop-distance")).description("Preferred distance to keep from the target."))
            .defaultValue(2.8)
            .range(0.8, 8.0)
            .sliderRange(1.0, 5.0)
            .build()
      );
   private final Setting<Double> sprintDistance = this.sgGeneral
      .add(
         ((Builder)((Builder)new Builder().name("sprint-distance")).description("Distance from which THEDESTROYER holds sprint while moving forward."))
            .defaultValue(4.5)
            .range(1.0, 16.0)
            .sliderRange(2.0, 8.0)
            .build()
      );
   private final Setting<Integer> retargetTicks = this.sgGeneral
      .add(
         ((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)new meteordevelopment.meteorclient.settings.IntSetting.Builder()
                     .name("retarget-ticks"))
                  .description("How often THEDESTROYER refreshes its target."))
               .defaultValue(5))
            .range(1, 100)
            .sliderRange(1, 40)
            .build()
      );
   private final Setting<Boolean> ignoreFriends = this.sgGeneral
      .add(
         ((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)new meteordevelopment.meteorclient.settings.BoolSetting.Builder()
                     .name("ignore-friends"))
                  .description("Use the Meteor friends list to filter player targets."))
               .defaultValue(true))
            .build()
      );
   private final Setting<Set<EntityType<?>>> entities = this.sgGeneral
      .add(
         ((meteordevelopment.meteorclient.settings.EntityTypeListSetting.Builder)((meteordevelopment.meteorclient.settings.EntityTypeListSetting.Builder)new meteordevelopment.meteorclient.settings.EntityTypeListSetting.Builder()
                  .name("entities"))
               .description("Which entity types THEDESTROYER is allowed to target."))
            .defaultValue(new EntityType[]{EntityType.PLAYER})
            .onlyAttackable()
            .build()
      );
   private final Setting<Boolean> jumpObstacles = this.sgGeneral
      .add(
         ((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)new meteordevelopment.meteorclient.settings.BoolSetting.Builder()
                     .name("jump-obstacles"))
                  .description("Press jump for simple ground obstacles while following."))
               .defaultValue(true))
            .build()
      );
   private final Setting<Boolean> jumpSprint = this.sgGeneral
      .add(
         ((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)new meteordevelopment.meteorclient.settings.BoolSetting.Builder()
                     .name("jump-sprint"))
                  .description("Hold jump while sprinting forward so THEDESTROYER can sprint-jump."))
               .defaultValue(true))
            .build()
      );
   private final Setting<Boolean> silentAim = this.sgGeneral
      .add(
         ((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)new meteordevelopment.meteorclient.settings.BoolSetting.Builder()
                     .name("silent-aim"))
                  .description("Use the shared SilentAim system to face the followed player when SilentAura is inactive."))
               .defaultValue(true))
            .build()
      );
   private final Setting<Boolean> crystalPvpPatterns = this.sgPvp
      .add(
         ((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)new meteordevelopment.meteorclient.settings.BoolSetting.Builder()
                     .name("crystal-pvp-patterns"))
                  .description("Use CrystalPvP movement patterns while crystal-aura+ is active."))
               .defaultValue(true))
            .build()
      );
   private final Setting<TheDestroyer.CrystalPvpProfile> crystalPvpProfile = this.sgPvp
      .add(
         ((meteordevelopment.meteorclient.settings.EnumSetting.Builder)((meteordevelopment.meteorclient.settings.EnumSetting.Builder)((meteordevelopment.meteorclient.settings.EnumSetting.Builder)((meteordevelopment.meteorclient.settings.EnumSetting.Builder)new meteordevelopment.meteorclient.settings.EnumSetting.Builder()
                        .name("crystal-pvp-profile"))
                     .description("CrystalPvP movement profile used while crystal-aura+ is active."))
                  .defaultValue(TheDestroyer.CrystalPvpProfile.Aggressive))
               .visible(this.crystalPvpPatterns::get))
            .build()
      );
   private final Setting<Boolean> comboStrafe = this.sgPvp
      .add(
         ((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)new meteordevelopment.meteorclient.settings.BoolSetting.Builder()
                     .name("combo-strafe"))
                  .description("Sometimes circles around close targets for PvP-style combo movement."))
               .defaultValue(true))
            .build()
      );
   private final Setting<Double> comboRange = this.sgPvp
      .add(
         ((Builder)((Builder)((Builder)new Builder().name("combo-range")).description("Maximum distance for starting PvP combo strafes."))
               .defaultValue(4.2)
               .range(1.5, 8.0)
               .sliderRange(2.0, 6.0)
               .visible(this.comboStrafe::get))
            .build()
      );
   private final Setting<Double> comboRadius = this.sgPvp
      .add(
         ((Builder)((Builder)((Builder)new Builder().name("combo-radius")).description("Preferred radius while circling the target."))
               .defaultValue(2.25)
               .range(1.2, 5.0)
               .sliderRange(1.8, 4.0)
               .visible(this.comboStrafe::get))
            .build()
      );
   private final Setting<Integer> comboChance = this.sgPvp
      .add(
         ((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)new meteordevelopment.meteorclient.settings.IntSetting.Builder()
                        .name("combo-chance"))
                     .description("Chance from 0 to 100 that a combo strafe starts when close to a target."))
                  .defaultValue(78))
               .range(0, 100)
               .sliderRange(0, 100)
               .visible(this.comboStrafe::get))
            .build()
      );
   private final Setting<Integer> comboMinTicks = this.sgPvp
      .add(
         ((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)new meteordevelopment.meteorclient.settings.IntSetting.Builder()
                        .name("combo-min-ticks"))
                     .description("Minimum duration for one combo strafe burst."))
                  .defaultValue(24))
               .range(4, 80)
               .sliderRange(8, 40)
               .visible(this.comboStrafe::get))
            .build()
      );
   private final Setting<Integer> comboMaxTicks = this.sgPvp
      .add(
         ((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)new meteordevelopment.meteorclient.settings.IntSetting.Builder()
                        .name("combo-max-ticks"))
                     .description("Maximum duration for one combo strafe burst."))
                  .defaultValue(58))
               .range(4, 120)
               .sliderRange(12, 60)
               .visible(this.comboStrafe::get))
            .build()
      );
   private final Setting<Integer> comboDirectionSwitchTicks = this.sgPvp
      .add(
         ((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)new meteordevelopment.meteorclient.settings.IntSetting.Builder()
                        .name("combo-switch-ticks"))
                     .description("Average ticks before THEDESTROYER may switch strafe direction."))
                  .defaultValue(13))
               .range(4, 80)
               .sliderRange(8, 40)
               .visible(this.comboStrafe::get))
            .build()
      );
   private final Setting<Boolean> comboDriveIn = this.sgPvp
      .add(
         ((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)new meteordevelopment.meteorclient.settings.BoolSetting.Builder()
                        .name("combo-drive-in"))
                     .description("Sometimes push directly into the target during close-range combo movement."))
                  .defaultValue(true))
               .visible(this.comboStrafe::get))
            .build()
      );
   private final Setting<Integer> comboDriveChance = this.sgPvp
      .add(
         ((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)new meteordevelopment.meteorclient.settings.IntSetting.Builder()
                        .name("combo-drive-chance"))
                     .description("Chance from 0 to 100 that a close-range combo burst includes a short forward push."))
                  .defaultValue(32))
               .range(0, 100)
               .sliderRange(0, 100)
               .visible(() -> (Boolean)this.comboStrafe.get() && (Boolean)this.comboDriveIn.get()))
            .build()
      );
   private final Setting<Integer> comboDriveCooldownTicks = this.sgPvp
      .add(
         ((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)new meteordevelopment.meteorclient.settings.IntSetting.Builder()
                        .name("combo-drive-cooldown"))
                     .description("Average ticks between possible drive-in pushes."))
                  .defaultValue(18))
               .range(4, 80)
               .sliderRange(8, 40)
               .visible(() -> (Boolean)this.comboStrafe.get() && (Boolean)this.comboDriveIn.get()))
            .build()
      );
   private final Setting<Integer> comboDriveMaxTicks = this.sgPvp
      .add(
         ((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)new meteordevelopment.meteorclient.settings.IntSetting.Builder()
                        .name("combo-drive-max-ticks"))
                     .description("Maximum duration of one drive-in push."))
                  .defaultValue(8))
               .range(2, 30)
               .sliderRange(3, 14)
               .visible(() -> (Boolean)this.comboStrafe.get() && (Boolean)this.comboDriveIn.get()))
            .build()
      );
   private final Setting<Boolean> comboJumpSprint = this.sgPvp
      .add(
         ((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)new meteordevelopment.meteorclient.settings.BoolSetting.Builder()
                        .name("combo-jump-sprint"))
                     .description("Allow jump-sprinting during combo strafes."))
                  .defaultValue(true))
               .visible(this.comboStrafe::get))
            .build()
      );
   private final Setting<TheDestroyer.SprintResetMode> sprintResetMode = this.sgPvp
      .add(
         ((meteordevelopment.meteorclient.settings.EnumSetting.Builder)((meteordevelopment.meteorclient.settings.EnumSetting.Builder)((meteordevelopment.meteorclient.settings.EnumSetting.Builder)new meteordevelopment.meteorclient.settings.EnumSetting.Builder()
                     .name("sprint-reset"))
                  .description("Uses Destroyer's built-in W-tap or S-tap after hits so the next hit can regain sprint knockback."))
               .defaultValue(TheDestroyer.SprintResetMode.Mixed))
            .build()
      );
   private final Setting<Integer> sprintResetTicks = this.sgPvp
      .add(
         ((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)new meteordevelopment.meteorclient.settings.IntSetting.Builder()
                        .name("sprint-reset-ticks"))
                     .description("Ticks to release forward or S-tap after a hit."))
                  .defaultValue(2))
               .range(1, 6)
               .sliderRange(1, 4)
               .visible(() -> this.sprintResetMode.get() != TheDestroyer.SprintResetMode.Off))
            .build()
      );
   private final Setting<Integer> sTapChance = this.sgPvp
      .add(
         ((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)new meteordevelopment.meteorclient.settings.IntSetting.Builder()
                        .name("s-tap-chance"))
                     .description("Chance from 0 to 100 that mixed sprint reset uses an S-tap instead of a W-tap."))
                  .defaultValue(55))
               .range(0, 100)
               .sliderRange(0, 100)
               .visible(() -> this.sprintResetMode.get() == TheDestroyer.SprintResetMode.Mixed))
            .build()
      );
   private final Setting<Boolean> cooldownSpacing = this.sgPvp
      .add(
         ((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)new meteordevelopment.meteorclient.settings.BoolSetting.Builder()
                     .name("cooldown-spacing"))
                  .description("After hits, backs toward edge range until the next charged hit is nearly ready."))
               .defaultValue(true))
            .build()
      );
   private final Setting<Double> cooldownSpacingDistance = this.sgPvp
      .add(
         ((Builder)((Builder)((Builder)new Builder().name("cooldown-spacing-distance"))
                  .description("Maximum close-range distance where post-hit spacing can back up."))
               .defaultValue(2.9)
               .range(1.4, 4.2)
               .sliderRange(2.0, 3.6)
               .visible(this.cooldownSpacing::get))
            .build()
      );
   private final Setting<Integer> postHitSpacingTicks = this.sgPvp
      .add(
         ((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)new meteordevelopment.meteorclient.settings.IntSetting.Builder()
                        .name("post-hit-spacing-ticks"))
                     .description("Maximum ticks after a hit to keep cooldown-aware spacing active."))
                  .defaultValue(10))
               .range(1, 30)
               .sliderRange(4, 16)
               .visible(this.cooldownSpacing::get))
            .build()
      );
   private final Setting<Boolean> critJumps = this.sgPvp
      .add(
         ((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)new meteordevelopment.meteorclient.settings.BoolSetting.Builder()
                     .name("crit-jumps"))
                  .description("Sometimes trigger short jump taps for SilentAura AirCrit timing when the target is in hit range."))
               .defaultValue(true))
            .build()
      );
   private final Setting<Integer> critJumpChance = this.sgPvp
      .add(
         ((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)new meteordevelopment.meteorclient.settings.IntSetting.Builder()
                        .name("crit-jump-chance"))
                     .description("Chance from 0 to 100 that THEDESTROYER chooses a crit jump instead of allowing a normal grounded combo hit."))
                  .defaultValue(32))
               .range(0, 100)
               .sliderRange(0, 100)
               .visible(this.critJumps::get))
            .build()
      );
   private final Setting<Double> critJumpRange = this.sgPvp
      .add(
         ((Builder)((Builder)((Builder)new Builder().name("crit-jump-range"))
                  .description("Maximum horizontal target distance for coordinated SilentAura crit jumps."))
               .defaultValue(3.25)
               .range(1.0, 6.0)
               .sliderRange(2.0, 4.5)
               .visible(this.critJumps::get))
            .build()
      );
   private final Setting<Integer> critJumpCooldownTicks = this.sgPvp
      .add(
         ((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)new meteordevelopment.meteorclient.settings.IntSetting.Builder()
                        .name("crit-jump-cooldown"))
                     .description("Minimum ticks between coordinated SilentAura crit jump taps."))
                  .defaultValue(18))
               .range(2, 40)
               .sliderRange(4, 16)
               .visible(this.critJumps::get))
            .build()
      );
   private final Setting<Boolean> pathfinding = this.sgPathing
      .add(
         ((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)new meteordevelopment.meteorclient.settings.BoolSetting.Builder()
                     .name("pathfinding"))
                  .description("Use THEDESTROYER's own local pathfinding when walls, height changes, or parkour block direct pursuit."))
               .defaultValue(true))
            .build()
      );
   private final Setting<Integer> pathSearchRadius = this.sgPathing
      .add(
         ((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)new meteordevelopment.meteorclient.settings.IntSetting.Builder()
                     .name("path-search-radius"))
                  .description("Maximum block radius for THEDESTROYER's local path search. The active radius scales down for close targets."))
               .defaultValue(24))
            .range(6, 48)
            .sliderRange(8, 32)
            .build()
      );
   private final Setting<Integer> maxPathNodes = this.sgPathing
      .add(
         ((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)new meteordevelopment.meteorclient.settings.IntSetting.Builder()
                     .name("max-path-nodes"))
                  .description("Maximum nodes searched per local path calculation."))
               .defaultValue(2500))
            .range(128, 3000)
            .sliderRange(500, 3000)
            .build()
      );
   private final Setting<Boolean> debug = this.sgDebug
      .add(
         ((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)new meteordevelopment.meteorclient.settings.BoolSetting.Builder()
                     .name("debug"))
                  .description("Render target, local path, next node, and stuck state."))
               .defaultValue(false))
            .build()
      );
   private LivingEntity target;
   private AimAngles targetAngles;
   private Vec3d targetPoint;
   private Vec3d pathAimPoint;
   private PvpPath path = new PvpPath(List.of(), 0.0);
   private int pathIndex;
   private int ticksUntilPathRecalculate;
   private BlockPos lastPathTargetBlock;
   private int ticksUntilRetarget;
   private int comboStrafeTicks;
   private int comboCooldownTicks;
   private int comboSwitchTicks;
   private int comboDirection = 1;
   private int comboDriveTicks;
   private int comboDriveCooldownTicksRemaining;
   private int crystalPvpSwitchTicks;
   private int crystalPvpDirection = 1;
   private int crystalPvpDriveTicks;
   private int crystalPvpBackoffTicks;
   private int crystalPvpActionCooldownTicks;
   private int crystalPvpStrafeTicks;
   private int stuckSamples;
   private int stuckRecoveryTicks;
   private int stuckRecoveryDirection = 1;
   private int critJumpCooldownTicksRemaining;
   private int normalComboHitWindowTicks;
   private int sprintResetTicksRemaining;
   private int sprintResetCooldownTicksRemaining;
   private int postHitSpacingTicksRemaining;
   private boolean sprintResetBackTap;
   private int progressTicks;
   private Vec3d progressAnchor;
   private boolean lastTickWantedMovement;
   private boolean silentAuraOwnsAim;
   private boolean forwardOwned;
   private boolean backOwned;
   private boolean leftOwned;
   private boolean rightOwned;
   private boolean sprintOwned;
   private boolean jumpOwned;
   private World cachedPathfinderWorld;
   private ClientPlayerEntity cachedPathfinderPlayer;
   private LocalPvpPathfinder cachedPathfinder;
   private TheDestroyer.MovementMode mode = TheDestroyer.MovementMode.Idle;

   public TheDestroyer() {
      super(
         EclipseAddon.ECLIPSE_CATEGORY,
         "THEDESTROYER",
         "Follows nearby players with real movement keys and SilentAim.",
         new String[]{"pvpbot", "the-destroyer"}
      );
   }

   public void onActivate() {
      this.resetState();
      this.clearControls();
      SilentAimSystem.get().clearOwner("thedestroyer");
   }

   public void onDeactivate() {
      this.clearControls();
      this.clearAim();
      this.resetState();
   }

   @EventHandler
   private void onTick(Pre event) {
      if (!Access.allowed()) { if (this.isActive()) { this.warning("Blocked: only your own world, as OP, or a server without other players."); this.toggle(); } return; }
      if (!this.canRun()) {
         this.resetAutomation();
      } else {
         this.clearPathfinderSearchCache();
         this.updateTarget();
         if (!this.isValidTarget(this.target)) {
            this.resetAutomation();
         } else {
            this.tickPvpTechniqueState();
            this.updateTargetAim(this.target);
            if (this.shouldRetreatForGap()) {
               this.updateGapRetreat(this.target);
            } else {
               this.updateStuckState();
               if (this.stuckRecoveryTicks > 0) {
                  this.updateStuckRecovery();
               } else if (!this.updatePathfinding(this.target)) {
                  this.updateMovement(this.target, this.targetAngles);
               }
            }
         }
      }
   }

   @EventHandler
   private void onRender3d(Render3DEvent event) {
      if (!Access.allowed()) { return; }
      if (this.canRun() && this.isValidTarget(this.target)) {
         this.updateTargetAim(this.target);
         if (this.shouldRetreatForGap()) {
            this.applyGapRetreatAim(event, this.target);
            if ((Boolean)this.debug.get()) {
               TheDestroyerDebugRenderer.render(event, this.target, this.path.nodes(), this.pathIndex, this.mode, this.isStuck());
            }
         } else {
            this.applySilentAim(event, this.target);
            if ((Boolean)this.debug.get()) {
               TheDestroyerDebugRenderer.render(event, this.target, this.path.nodes(), this.pathIndex, this.mode, this.isStuck());
            }
         }
      } else {
         this.clearAim();
      }
   }

   @EventHandler
   private void onAttack(AttackEntityEvent event) {
      if (!Access.allowed()) { return; }
      if (this.mc.player != null && this.mc.world != null && event.entity instanceof LivingEntity attacked) {
         if (this.isValidTarget(attacked)) {
            if (this.target == null || attacked.getId() == this.target.getId()) {
               if (!(this.horizontalDistanceTo(attacked) > 3.35)) {
                  if ((Boolean)this.cooldownSpacing.get()) {
                     this.postHitSpacingTicksRemaining = Math.max(this.postHitSpacingTicksRemaining, Math.max(1, (Integer)this.postHitSpacingTicks.get()));
                  }

                  if (this.shouldStartSprintReset()) {
                     this.sprintResetBackTap = this.chooseBackTap();
                     this.sprintResetTicksRemaining = Math.max(1, (Integer)this.sprintResetTicks.get());
                     this.sprintResetCooldownTicksRemaining = 6;
                     this.mc.player.setSprinting(false);
                  }
               }
            }
         }
      }
   }

   private boolean canRun() {
      return this.mc.player != null
         && this.mc.world != null
         && this.mc.options != null
         && this.mc.currentScreen == null
         && this.mc.player.isAlive()
         && !this.mc.player.isSpectator()
         && !this.mc.player.getAbilities().flying;
   }

   private void updateTarget() {
      SilentAura silentAura = (SilentAura)Modules.get().get(SilentAura.class);
      LivingEntity previousTarget = this.target;
      LivingEntity silentAuraTarget = this.currentSilentAuraTarget(silentAura);
      this.silentAuraOwnsAim = silentAuraTarget != null && this.isValidTarget(silentAuraTarget);
      if (silentAuraTarget != null && this.isValidTarget(silentAuraTarget)) {
         this.target = silentAuraTarget;
         if (this.target != previousTarget) {
            this.onTargetChanged();
         }
      } else if (this.ticksUntilRetarget-- <= 0 || !this.isValidTarget(this.target)) {
         this.ticksUntilRetarget = Math.max(1, (Integer)this.retargetTicks.get());
         this.target = this.acquireClosestTarget();
         if (this.target != previousTarget) {
            this.onTargetChanged();
         }
      }
   }

   private LivingEntity currentSilentAuraTarget(SilentAura silentAura) {
      if (silentAura != null && silentAura.isActive()) {
         return silentAura.getCurrentAimTarget() instanceof LivingEntity living ? living : null;
      } else {
         return null;
      }
   }

   private void onTargetChanged() {
      this.clearPath();
      this.clearComboState();
      this.clearCrystalPvpState();
      this.resetProgressTracking();
   }

   private LivingEntity acquireClosestTarget() {
      LivingEntity closest = null;
      double closestDistanceSq = (Double)this.range.get() * (Double)this.range.get();

      for (Entity entity : this.mc.world.getEntities()) {
         if (entity instanceof LivingEntity candidate && this.isValidTarget(candidate)) {
            double distanceSq = this.mc.player.squaredDistanceTo(candidate);
            if (!(distanceSq > closestDistanceSq)) {
               closest = candidate;
               closestDistanceSq = distanceSq;
            }
         }
      }

      return closest;
   }

   private boolean isValidTarget(LivingEntity candidate) {
      if (this.mc.player == null || this.mc.world == null || candidate == null) {
         return false;
      } else if (candidate == this.mc.player || candidate.isRemoved() || !candidate.isAlive()) {
         return false;
      } else if (candidate.isSpectator()) {
         return false;
      } else if (!((Set)this.entities.get()).contains(candidate.getType())) {
         return false;
      } else {
         return candidate instanceof PlayerEntity player && this.ignoreFriends.get() && Friends.get().isFriend(player)
            ? false
            : this.mc.player.squaredDistanceTo(candidate) <= (Double)this.range.get() * (Double)this.range.get();
      }
   }

   private void applySilentAim(Render3DEvent event, LivingEntity target) {
      if (!this.silentAuraOwnsAim && (Boolean)this.silentAim.get()) {
         Vec3d desiredAimPoint = this.currentAimPoint(target);
         AimAngles desiredAimAngles = AimMath.anglesTo(this.mc.player, desiredAimPoint);
         AimAngles currentAngles = AimMath.currentAngles(this.mc.player);
         StrafeAimAssist.Result strafe = StrafeAimAssist.plan(
            this.mc.player, this.mc.options, target, currentAngles, desiredAimAngles, new StrafeAimAssist.Settings(true, 0.35, 18.0, 52.0)
         );
         SilentAimSystem.get()
            .apply(
               event,
               SilentAimRequest.builder("thedestroyer", desiredAimAngles)
                  .priority(90)
                  .targetPoint(desiredAimPoint)
                  .smoothingProfile(AimSmoothingProfile.fastHuman())
                  .targetResponse(strafe.targetResponse())
                  .rotationMultiplier(strafe.rotationMultiplier())
                  .debug(AimDebugMode.Off, strafe.movement(), strafe.debugStrength())
                  .build()
            );
      } else {
         SilentAimSystem.get().clearOwner("thedestroyer");
      }
   }

   private Vec3d currentAimPoint(LivingEntity target) {
      if (this.mode == TheDestroyer.MovementMode.Pathing && this.pathAimPoint != null) {
         return this.pathAimPoint;
      } else {
         return this.targetPoint != null ? this.targetPoint : this.targetPoint(target);
      }
   }

   private void updateMovement(LivingEntity target, AimAngles targetAngles) {
      double horizontalDistance = this.horizontalDistanceTo(target);
      double stop = Math.max(0.8, Math.min((Double)this.stopDistance.get(), (Double)this.range.get()));
      double backupDistance = Math.max(0.8, stop - 0.65);
      double yawGap = MathHelper.wrapDegrees(targetAngles.yaw() - this.mc.player.getYaw());
      if (!this.updateCrystalPvpMovement(target, horizontalDistance, stop, backupDistance)) {
         if (!this.updateComboMovement(target, horizontalDistance, stop, backupDistance)) {
            boolean moveForward = horizontalDistance > stop + 0.15;
            boolean moveBack = horizontalDistance < backupDistance;
            boolean steerLeft = !moveBack && yawGap > 10.0;
            boolean steerRight = !moveBack && yawGap < -10.0;
            boolean sprint = moveForward && horizontalDistance > Math.max(stop, (Double)this.sprintDistance.get());
            boolean jump = this.shouldJumpSprintChase(horizontalDistance, stop, moveForward, sprint)
               || this.shouldJumpTowardTarget(target, horizontalDistance, moveForward);
            if (this.shouldRequestCriticalJump(target, horizontalDistance)) {
               jump = true;
               sprint = this.mc.player.getAttackCooldownProgress(0.5F) < 0.88F && sprint;
            }

            TheDestroyer.ControlState controls = this.applyPvpTechniqueOverrides(
               new TheDestroyer.ControlState(moveForward, moveBack, steerLeft, steerRight, sprint, jump), target, horizontalDistance, backupDistance
            );
            this.setMode(controls.hasHorizontalMovement() ? TheDestroyer.MovementMode.Chase : TheDestroyer.MovementMode.Idle);
            this.updateControls(controls.forward(), controls.back(), controls.left(), controls.right(), controls.sprint(), controls.jump());
         }
      }
   }

   private void updateTotemFreeze() {
      this.clearPath();
      this.clearComboState();
      this.clearCrystalPvpState();
      this.resetProgressTracking();
      this.clearAim();
      this.setMode(TheDestroyer.MovementMode.TotemFreeze);
      this.updateControls(false, false, false, false, false, false);
   }

   private boolean shouldRetreatForGap() {
      AutoGapPlus autoGap = (AutoGapPlus)Modules.get().get(AutoGapPlus.class);
      return autoGap != null && autoGap.isActive() && autoGap.isEatingGap();
   }

   private void updateGapRetreat(LivingEntity target) {
      this.clearPath();
      this.clearComboState();
      this.clearCrystalPvpState();
      this.resetProgressTracking();
      Vec3d away = this.mc.player.getLerpedPos(1.0F).subtract(target.getLerpedPos(1.0F));
      Vec3d horizontalAway = new Vec3d(away.x, 0.0, away.z);
      if (horizontalAway.lengthSquared() < 1.0E-6) {
         this.setMode(TheDestroyer.MovementMode.Gapping);
         this.updateControls(false, true, false, false, false, this.shouldJumpDuringGapRetreat(false));
      } else {
         Vec3d retreatPoint = this.mc.player.getLerpedPos(1.0F).add(horizontalAway.normalize().multiply(4.0));
         TheDestroyer.ControlState controls = this.controlsToward(retreatPoint, true, false);
         this.setMode(TheDestroyer.MovementMode.Gapping);
         this.updateControls(
            controls.forward(),
            controls.back(),
            controls.left(),
            controls.right(),
            controls.sprint(),
            this.shouldJumpDuringGapRetreat(controls.forward() && controls.sprint())
         );
      }
   }

   private boolean shouldJumpDuringGapRetreat(boolean sprintingForward) {
      return sprintingForward && this.mc.player.isOnGround()
         ? !this.mc.player.isTouchingWater() && !this.mc.player.isInLava() && !this.mc.player.isClimbing()
         : false;
   }

   private void applyGapRetreatAim(Render3DEvent event, LivingEntity target) {
      Vec3d retreatPoint = this.gapRetreatPoint(target);
      AimAngles retreatAngles = AimMath.anglesTo(this.mc.player, retreatPoint.add(0.0, this.mc.player.getStandingEyeHeight(), 0.0));
      SilentAimSystem.get()
         .apply(
            event,
            SilentAimRequest.builder("thedestroyer", retreatAngles)
               .priority(120)
               .targetPoint(retreatPoint)
               .smoothingProfile(AimSmoothingProfile.clutchHuman())
               .targetResponse(52.0)
               .rotationMultiplier(1.25)
               .debug(AimDebugMode.Off, Vec3d.ZERO, 0.0)
               .build()
         );
   }

   private Vec3d gapRetreatPoint(LivingEntity target) {
      Vec3d away = this.mc.player.getLerpedPos(1.0F).subtract(target.getLerpedPos(1.0F));
      Vec3d horizontalAway = new Vec3d(away.x, 0.0, away.z);
      if (horizontalAway.lengthSquared() < 1.0E-6) {
         float yaw = this.mc.player.getYaw();
         horizontalAway = new Vec3d(Math.sin(Math.toRadians(yaw)), 0.0, -Math.cos(Math.toRadians(yaw)));
      }

      return this.mc.player.getLerpedPos(1.0F).add(horizontalAway.normalize().multiply(4.0));
   }

   private boolean updateCrystalPvpMovement(LivingEntity target, double horizontalDistance, double stop, double backupDistance) {
      if ((Boolean)this.crystalPvpPatterns.get() && this.isCrystalAuraActive()) {
         CrystalAuraPlus crystalAuraPlus = (CrystalAuraPlus)Modules.get().get(CrystalAuraPlus.class);
         CrystalAuraPlus.CrystalPvpAnchor anchor = crystalAuraPlus == null ? null : crystalAuraPlus.getCrystalPvpAnchor(target);
         if (anchor == null) {
            this.clearCrystalPvpState();
            return false;
         } else {
            this.clearComboState();
            if (!this.canCrystalPvpMove(target, anchor)) {
               this.clearCrystalPvpState();
               return false;
            } else {
               this.updateCrystalPvpPatternState(target, anchor, horizontalDistance);
               TheDestroyer.CrystalPvpProfile profile = (TheDestroyer.CrystalPvpProfile)this.crystalPvpProfile.get();
               TheDestroyer.ControlState crystalControls = this.crystalPvpControls(target, anchor, profile);
               if (crystalControls == null) {
                  this.clearCrystalPvpState();
                  return false;
               } else {
                  TheDestroyer.ControlState controls = this.applyPvpTechniqueOverrides(
                     crystalControls, target, horizontalDistance, Math.max(backupDistance, this.crystalPvpTargetMinDistance(profile))
                  );
                  this.setMode(TheDestroyer.MovementMode.CrystalPvp);
                  this.updateControls(controls.forward(), controls.back(), controls.left(), controls.right(), controls.sprint(), controls.jump());
                  return true;
               }
            }
         }
      } else {
         this.clearCrystalPvpState();
         return false;
      }
   }

   private boolean isCrystalAuraActive() {
      CrystalAuraPlus crystalAuraPlus = (CrystalAuraPlus)Modules.get().get(CrystalAuraPlus.class);
      return crystalAuraPlus != null && crystalAuraPlus.isActive();
   }

   private boolean canCrystalPvpMove(LivingEntity target, CrystalAuraPlus.CrystalPvpAnchor anchor) {
      return target != null
         && anchor != null
         && this.mc.player.canSee(target)
         && !this.mc.player.horizontalCollision
         && !this.mc.player.isTouchingWater()
         && !this.mc.player.isInLava()
         && !this.mc.player.isClimbing();
   }

   private void updateCrystalPvpPatternState(LivingEntity target, CrystalAuraPlus.CrystalPvpAnchor anchor, double horizontalDistance) {
      ThreadLocalRandom random = ThreadLocalRandom.current();
      TheDestroyer.CrystalPvpProfile profile = (TheDestroyer.CrystalPvpProfile)this.crystalPvpProfile.get();
      if (this.crystalPvpSwitchTicks <= 0) {
         this.crystalPvpDirection = this.preferredCrystalPvpDirection(target, random);
         this.crystalPvpSwitchTicks = this.nextCrystalPvpSwitchTicks(profile, random);
      } else {
         this.crystalPvpSwitchTicks--;
      }

      if (this.crystalPvpDriveTicks > 0) {
         this.crystalPvpDriveTicks--;
      }

      if (this.crystalPvpBackoffTicks > 0) {
         this.crystalPvpBackoffTicks--;
      }

      if (this.crystalPvpStrafeTicks > 0) {
         this.crystalPvpStrafeTicks--;
      }

      if (this.crystalPvpActionCooldownTicks > 0) {
         this.crystalPvpActionCooldownTicks--;
      } else {
         double targetMinDistance = this.crystalPvpTargetMinDistance(profile);
         double baseMinDistance = this.crystalPvpBaseMinDistance(profile);
         boolean tooClose = horizontalDistance < targetMinDistance || anchor.playerDistance() < baseMinDistance;
         boolean needsForwardCommit = anchor.playerDistance() > 4.15 || horizontalDistance > targetMinDistance + 0.75;
         if (tooClose) {
            this.crystalPvpBackoffTicks = random.nextInt(2, this.crystalPvpBackoffMaxTicks(profile) + 1);
         } else if (needsForwardCommit && random.nextInt(100) < this.crystalPvpDriveChance(profile)) {
            this.crystalPvpDriveTicks = random.nextInt(2, this.crystalPvpDriveMaxTicks(profile) + 1);
         } else if (random.nextInt(100) < this.crystalPvpBackoffChance(profile)) {
            this.crystalPvpBackoffTicks = random.nextInt(2, this.crystalPvpBackoffMaxTicks(profile) + 1);
         }

         if (this.crystalPvpStrafeTicks <= 0 && random.nextInt(100) < this.crystalPvpStrafeBurstChance(profile)) {
            this.crystalPvpStrafeTicks = random.nextInt(3, this.crystalPvpStrafeBurstMaxTicks(profile) + 1);
         }

         this.crystalPvpActionCooldownTicks = this.nextCrystalPvpActionCooldown(profile, random);
      }
   }

   private TheDestroyer.ControlState crystalPvpControls(LivingEntity target, CrystalAuraPlus.CrystalPvpAnchor anchor, TheDestroyer.CrystalPvpProfile profile) {
      Vec3d playerPos = this.mc.player.getLerpedPos(1.0F);
      Vec3d targetPos = target.getLerpedPos(1.0F);
      Vec3d basePos = anchor.topPoint();
      Vec3d baseAxis = this.horizontal(basePos.subtract(targetPos));
      if (baseAxis.lengthSquared() < 1.0E-6) {
         baseAxis = this.horizontal(basePos.subtract(playerPos));
      }

      if (baseAxis.lengthSquared() < 1.0E-6) {
         return null;
      } else {
         Vec3d awayFromTargetThroughBase = baseAxis.normalize();
         Vec3d preferredSide = new Vec3d(-awayFromTargetThroughBase.z, 0.0, awayFromTargetThroughBase.x)
            .multiply(this.crystalPvpDirection);
         Vec3d desiredPoint = this.crystalPvpDesiredPoint(anchor, target, profile, awayFromTargetThroughBase, preferredSide);
         Vec3d desiredDirection = this.horizontal(desiredPoint.subtract(playerPos));
         if (desiredDirection.lengthSquared() < 1.0E-6) {
            desiredDirection = preferredSide;
         }

         desiredDirection = desiredDirection.normalize();
         boolean forcedBackoff = this.crystalPvpBackoffTicks > 0
            || this.horizontalDistance(playerPos, targetPos) < this.crystalPvpTargetMinDistance(profile)
            || anchor.playerDistance() < this.crystalPvpBaseMinDistance(profile);
         boolean forcedForward = !forcedBackoff && (this.crystalPvpDriveTicks > 0 || anchor.playerDistance() > 4.15);
         TheDestroyer.CrystalMovementCandidate best = null;

         for (TheDestroyer.ControlState candidate : this.crystalPvpCandidates(forcedForward, forcedBackoff)) {
            Vec3d movement = AimMath.worldMovement(
               this.axis(candidate.right(), candidate.left()), this.axis(candidate.forward(), candidate.back()), this.mc.player.getYaw()
            );
            if (!(movement.lengthSquared() < 1.0E-6)) {
               Vec3d movementDirection = movement.normalize();
               double score = movementDirection.dotProduct(desiredDirection) * 8.0;
               score += movementDirection.dotProduct(preferredSide) * 1.5;
               score -= Math.max(0.0, Math.abs(movementDirection.dotProduct(awayFromTargetThroughBase)) - 0.65) * 2.5;
               if (candidate.forward()) {
                  score += forcedForward ? 2.2 : 0.55;
               }

               if (candidate.back()) {
                  score += forcedBackoff ? 2.8 : -2.0;
               }

               if (candidate.forward() && candidate.hasSidewaysMovement()) {
                  score++;
               }

               if (candidate.hasSidewaysMovement() && !candidate.back()) {
                  score += 0.4;
               }

               if (best == null || score > best.score()) {
                  best = new TheDestroyer.CrystalMovementCandidate(candidate, score);
               }
            }
         }

         if (best == null) {
            return null;
         } else {
            TheDestroyer.ControlState selected = best.controls();
            return new TheDestroyer.ControlState(selected.forward(), selected.back(), selected.left(), selected.right(), selected.forward(), false);
         }
      }
   }

   private List<TheDestroyer.ControlState> crystalPvpCandidates(boolean forcedForward, boolean forcedBackoff) {
      boolean strafeBurst = this.crystalPvpStrafeTicks > 0;
      if (forcedBackoff) {
         return strafeBurst
            ? List.of(
               new TheDestroyer.ControlState(false, true, this.crystalPvpDirection < 0, this.crystalPvpDirection > 0, false, false),
               new TheDestroyer.ControlState(false, true, false, false, false, false)
            )
            : List.of(new TheDestroyer.ControlState(false, true, false, false, false, false));
      } else if (forcedForward) {
         return strafeBurst
            ? List.of(
               new TheDestroyer.ControlState(true, false, this.crystalPvpDirection < 0, this.crystalPvpDirection > 0, true, false),
               new TheDestroyer.ControlState(true, false, false, false, true, false)
            )
            : List.of(new TheDestroyer.ControlState(true, false, false, false, true, false));
      } else {
         return strafeBurst
            ? List.of(
               new TheDestroyer.ControlState(true, false, this.crystalPvpDirection < 0, this.crystalPvpDirection > 0, true, false),
               new TheDestroyer.ControlState(true, false, false, false, true, false),
               new TheDestroyer.ControlState(false, false, this.crystalPvpDirection < 0, this.crystalPvpDirection > 0, false, false)
            )
            : List.of(
               new TheDestroyer.ControlState(true, false, false, false, true, false), new TheDestroyer.ControlState(false, false, false, false, false, false)
            );
      }
   }

   private Vec3d crystalPvpDesiredPoint(
      CrystalAuraPlus.CrystalPvpAnchor anchor,
      LivingEntity target,
      TheDestroyer.CrystalPvpProfile profile,
      Vec3d awayFromTargetThroughBase,
      Vec3d preferredSide
   ) {
      Vec3d playerPos = this.mc.player.getLerpedPos(1.0F);
      Vec3d targetPos = target.getLerpedPos(1.0F);
      Vec3d basePos = anchor.topPoint();
      double targetDistance = this.horizontalDistance(playerPos, targetPos);
      double baseDistance = anchor.playerDistance();
      if (this.crystalPvpBackoffTicks <= 0
         && !(targetDistance < this.crystalPvpTargetMinDistance(profile))
         && !(baseDistance < this.crystalPvpBaseMinDistance(profile))) {
         double sideOffset = this.crystalPvpSideOffset(profile);
         double backOffset = this.crystalPvpBaseBackOffset(profile);
         if (this.crystalPvpDriveTicks > 0) {
            backOffset *= 0.65;
         }

         return basePos.add(preferredSide.multiply(sideOffset)).add(awayFromTargetThroughBase.multiply(backOffset));
      } else {
         Vec3d awayFromTarget = this.horizontal(playerPos.subtract(targetPos));
         Vec3d awayFromBase = this.horizontal(playerPos.subtract(basePos));
         Vec3d escape = awayFromTarget.add(awayFromBase.multiply(1.35)).add(preferredSide.multiply(0.45));
         if (escape.lengthSquared() < 1.0E-6) {
            escape = awayFromTargetThroughBase;
         }

         return playerPos.add(escape.normalize().multiply(2.0));
      }
   }

   private int preferredCrystalPvpDirection(LivingEntity target, ThreadLocalRandom random) {
      if (random.nextInt(100) < 28) {
         return this.crystalPvpDirection * -1;
      } else {
         Vec3d toTarget = target.getLerpedPos(1.0F).subtract(this.mc.player.getLerpedPos(1.0F));
         Vec3d targetVelocity = target.getVelocity();
         double cross = toTarget.x * targetVelocity.z - toTarget.z * targetVelocity.x;
         if (Math.abs(cross) > 0.01) {
            return cross > 0.0 ? -1 : 1;
         } else {
            return random.nextBoolean() ? 1 : -1;
         }
      }
   }

   private Vec3d horizontal(Vec3d vec) {
      return new Vec3d(vec.x, 0.0, vec.z);
   }

   private double crystalPvpSideOffset(TheDestroyer.CrystalPvpProfile profile) {
      return switch (profile) {
         case Aggressive -> 1.65;
         case Balanced -> 2.05;
         case Defensive -> 2.45;
      };
   }

   private double crystalPvpTargetMinDistance(TheDestroyer.CrystalPvpProfile profile) {
      return switch (profile) {
         case Aggressive -> 2.0;
         case Balanced -> 2.35;
         case Defensive -> 2.75;
      };
   }

   private double crystalPvpBaseMinDistance(TheDestroyer.CrystalPvpProfile profile) {
      return switch (profile) {
         case Aggressive -> 2.15;
         case Balanced -> 2.45;
         case Defensive -> 2.8;
      };
   }

   private double crystalPvpBaseBackOffset(TheDestroyer.CrystalPvpProfile profile) {
      return switch (profile) {
         case Aggressive -> 0.75;
         case Balanced -> 1.0;
         case Defensive -> 1.25;
      };
   }

   private int nextCrystalPvpSwitchTicks(TheDestroyer.CrystalPvpProfile profile, ThreadLocalRandom random) {
      int average = switch (profile) {
         case Aggressive -> 28;
         case Balanced -> 36;
         case Defensive -> 44;
      };
      int min = Math.max(10, average - 8);
      int max = average + 10;
      return random.nextInt(min, max + 1);
   }

   private int nextCrystalPvpActionCooldown(TheDestroyer.CrystalPvpProfile profile, ThreadLocalRandom random) {
      int average = switch (profile) {
         case Aggressive -> 16;
         case Balanced -> 22;
         case Defensive -> 28;
      };
      return random.nextInt(Math.max(5, average - 6), average + 8);
   }

   private int crystalPvpDriveChance(TheDestroyer.CrystalPvpProfile profile) {
      return switch (profile) {
         case Aggressive -> 54;
         case Balanced -> 32;
         case Defensive -> 14;
      };
   }

   private int crystalPvpBackoffChance(TheDestroyer.CrystalPvpProfile profile) {
      return switch (profile) {
         case Aggressive -> 8;
         case Balanced -> 12;
         case Defensive -> 20;
      };
   }

   private int crystalPvpStrafeBurstChance(TheDestroyer.CrystalPvpProfile profile) {
      return switch (profile) {
         case Aggressive -> 24;
         case Balanced -> 18;
         case Defensive -> 12;
      };
   }

   private int crystalPvpStrafeBurstMaxTicks(TheDestroyer.CrystalPvpProfile profile) {
      return switch (profile) {
         case Aggressive -> 7;
         case Balanced -> 6;
         case Defensive -> 5;
      };
   }

   private int crystalPvpDriveMaxTicks(TheDestroyer.CrystalPvpProfile profile) {
      return switch (profile) {
         case Aggressive -> 7;
         case Balanced -> 5;
         case Defensive -> 3;
      };
   }

   private int crystalPvpBackoffMaxTicks(TheDestroyer.CrystalPvpProfile profile) {
      return switch (profile) {
         case Aggressive -> 4;
         case Balanced -> 5;
         case Defensive -> 7;
      };
   }

   private boolean updateComboMovement(LivingEntity target, double horizontalDistance, double stop, double backupDistance) {
      if (!(Boolean)this.comboStrafe.get()) {
         this.clearComboState();
         return false;
      } else if (!this.canComboStrafe(target, horizontalDistance)) {
         this.comboStrafeTicks = 0;
         if (this.comboCooldownTicks > 0) {
            this.comboCooldownTicks--;
         }

         return false;
      } else if (this.comboStrafeTicks <= 0 && !this.tryStartComboStrafe(target)) {
         return false;
      } else {
         this.comboStrafeTicks--;
         this.updateComboDirection(target);
         this.updateComboDriveState(horizontalDistance);
         double radius = Math.max(0.8, (Double)this.comboRadius.get());
         boolean drivingIn = this.comboDriveTicks > 0 && horizontalDistance > 0.95;
         boolean tooClose = !drivingIn && horizontalDistance < Math.max(0.8, radius - 1.15);
         boolean moveForward = drivingIn || !tooClose && horizontalDistance > radius - 0.35;
         boolean moveBack = !drivingIn && (tooClose || horizontalDistance < backupDistance);
         boolean strafeLeft = this.comboDirection < 0;
         boolean strafeRight = this.comboDirection > 0;
         boolean sprint = moveForward && (drivingIn ? horizontalDistance > 1.25 : horizontalDistance > Math.max(0.8, stop - 0.4));
         boolean jump = (Boolean)this.comboJumpSprint.get() && this.shouldJumpSprintChase(horizontalDistance, stop, moveForward, sprint);
         if (this.shouldRequestCriticalJump(target, horizontalDistance)) {
            jump = true;
            sprint = this.mc.player.getAttackCooldownProgress(0.5F) < 0.88F && sprint;
         }

         TheDestroyer.ControlState controls = this.applyPvpTechniqueOverrides(
            new TheDestroyer.ControlState(moveForward, moveBack, strafeLeft, strafeRight, sprint, jump), target, horizontalDistance, backupDistance
         );
         this.setMode(TheDestroyer.MovementMode.Combo);
         this.updateControls(controls.forward(), controls.back(), controls.left(), controls.right(), controls.sprint(), controls.jump());
         return true;
      }
   }

   private TheDestroyer.ControlState applyPvpTechniqueOverrides(
      TheDestroyer.ControlState controls, LivingEntity target, double horizontalDistance, double backupDistance
   ) {
      if (target == null || !this.mc.player.canSee(target)) {
         return controls;
      } else if (this.sprintResetTicksRemaining > 0) {
         boolean backTap = this.sprintResetBackTap && horizontalDistance < (Double)this.cooldownSpacingDistance.get();
         return new TheDestroyer.ControlState(false, backTap, controls.left(), controls.right(), false, false);
      } else {
         return this.shouldHoldPostHitSpacing(horizontalDistance, backupDistance)
            ? new TheDestroyer.ControlState(false, true, controls.left(), controls.right(), false, false)
            : controls;
      }
   }

   private boolean shouldHoldPostHitSpacing(double horizontalDistance, double backupDistance) {
      if (!(Boolean)this.cooldownSpacing.get() || this.postHitSpacingTicksRemaining <= 0) {
         return false;
      } else if (horizontalDistance <= backupDistance) {
         return true;
      } else {
         return horizontalDistance > this.cooldownSpacingDistance.get() ? false : this.mc.player.getAttackCooldownProgress(0.5F) < 0.84F;
      }
   }

   private boolean shouldStartSprintReset() {
      if (this.sprintResetMode.get() == TheDestroyer.SprintResetMode.Off) {
         return false;
      } else if (this.sprintResetCooldownTicksRemaining > 0 || this.sprintResetTicksRemaining > 0) {
         return false;
      } else {
         return !this.mc.player.isTouchingWater() && !this.mc.player.isInLava() && !this.mc.player.isClimbing()
            ? this.mc.player.isOnGround() || this.sprintResetMode.get() == TheDestroyer.SprintResetMode.WTap
            : false;
      }
   }

   private boolean chooseBackTap() {
      return switch ((TheDestroyer.SprintResetMode)this.sprintResetMode.get()) {
         case Off, WTap -> false;
         case STap -> true;
         case Mixed -> ThreadLocalRandom.current().nextInt(100) < MathHelper.clamp((Integer)this.sTapChance.get(), 0, 100);
      };
   }

   private void updateComboDriveState(double horizontalDistance) {
      if (!(Boolean)this.comboDriveIn.get() || horizontalDistance <= 0.95 || this.mc.player.horizontalCollision) {
         this.comboDriveTicks = 0;
         if (this.comboDriveCooldownTicksRemaining > 0) {
            this.comboDriveCooldownTicksRemaining--;
         }
      } else if (this.comboDriveTicks > 0) {
         this.comboDriveTicks--;
      } else if (this.comboDriveCooldownTicksRemaining > 0) {
         this.comboDriveCooldownTicksRemaining--;
      } else {
         ThreadLocalRandom random = ThreadLocalRandom.current();
         int chance = MathHelper.clamp((Integer)this.comboDriveChance.get(), 0, 100);
         int averageCooldown = Math.max(4, (Integer)this.comboDriveCooldownTicks.get());
         this.comboDriveCooldownTicksRemaining = random.nextInt(Math.max(2, averageCooldown / 2), averageCooldown + averageCooldown / 2 + 1);
         if (chance > 0 && random.nextInt(100) < chance) {
            int maxTicks = Math.max(2, (Integer)this.comboDriveMaxTicks.get());
            this.comboDriveTicks = random.nextInt(2, maxTicks + 1);
         }
      }
   }

   private boolean shouldRequestCriticalJump(LivingEntity target, double horizontalDistance) {
      if (!(Boolean)this.critJumps.get() || !this.silentAuraOwnsAim || this.critJumpCooldownTicksRemaining > 0 || this.normalComboHitWindowTicks > 0) {
         return false;
      } else if (target == null || horizontalDistance > (Double)this.critJumpRange.get()) {
         return false;
      } else if (!this.mc.player.isOnGround()) {
         return false;
      } else if (this.mc.player.isTouchingWater() || this.mc.player.isInLava() || this.mc.player.isClimbing()) {
         return false;
      } else if (!this.mc.player.canSee(target)) {
         return false;
      } else {
         SilentAura silentAura = (SilentAura)Modules.get().get(SilentAura.class);
         if (silentAura != null && silentAura.isActive() && silentAura.canRequestCriticalJump(target)) {
            int chance = MathHelper.clamp((Integer)this.critJumpChance.get(), 0, 100);
            if (chance > 0 && ThreadLocalRandom.current().nextInt(100) < chance) {
               silentAura.requestCriticalJump(target);
               this.critJumpCooldownTicksRemaining = Math.max(1, (Integer)this.critJumpCooldownTicks.get());
               return true;
            } else {
               this.normalComboHitWindowTicks = 12;
               this.critJumpCooldownTicksRemaining = Math.max(1, (Integer)this.critJumpCooldownTicks.get() / 2);
               return false;
            }
         } else {
            return false;
         }
      }
   }

   private boolean canComboStrafe(LivingEntity target, double horizontalDistance) {
      if (target == null || !this.mc.player.canSee(target)) {
         return false;
      } else if (this.mc.player.horizontalCollision || this.mc.player.isTouchingWater() || this.mc.player.isInLava() || this.mc.player.isClimbing()) {
         return false;
      } else if (!(horizontalDistance > (Double)this.comboRange.get()) && !(horizontalDistance < 0.8)) {
         double yawGap = Math.abs(MathHelper.wrapDegrees(this.targetAngles.yaw() - this.mc.player.getYaw()));
         return yawGap <= 55.0;
      } else {
         return false;
      }
   }

   private boolean tryStartComboStrafe(LivingEntity target) {
      if (this.comboCooldownTicks > 0) {
         this.comboCooldownTicks--;
         return false;
      } else {
         int chance = MathHelper.clamp((Integer)this.comboChance.get(), 0, 100);
         ThreadLocalRandom random = ThreadLocalRandom.current();
         this.comboCooldownTicks = random.nextInt(3, 11);
         if (chance > 0 && random.nextInt(100) < chance) {
            int minTicks = Math.max(1, (Integer)this.comboMinTicks.get());
            int maxTicks = Math.max(minTicks, (Integer)this.comboMaxTicks.get());
            this.comboStrafeTicks = random.nextInt(minTicks, maxTicks + 1);
            this.comboDirection = this.preferredComboDirection(target, random);
            this.comboSwitchTicks = this.nextComboSwitchTicks(random);
            return true;
         } else {
            return false;
         }
      }
   }

   private void updateComboDirection(LivingEntity target) {
      if (this.comboSwitchTicks-- <= 0) {
         ThreadLocalRandom random = ThreadLocalRandom.current();
         if (random.nextInt(100) < 35) {
            this.comboDirection = this.preferredComboDirection(target, random);
         } else if (random.nextInt(100) < 25) {
            this.comboDirection *= -1;
         }

         this.comboSwitchTicks = this.nextComboSwitchTicks(random);
      }
   }

   private int preferredComboDirection(LivingEntity target, ThreadLocalRandom random) {
      Vec3d toTarget = target.getLerpedPos(1.0F).subtract(this.mc.player.getLerpedPos(1.0F));
      Vec3d targetVelocity = target.getVelocity();
      double cross = toTarget.x * targetVelocity.z - toTarget.z * targetVelocity.x;
      if (Math.abs(cross) > 0.01) {
         return cross > 0.0 ? -1 : 1;
      } else {
         return random.nextBoolean() ? 1 : -1;
      }
   }

   private int nextComboSwitchTicks(ThreadLocalRandom random) {
      int average = Math.max(4, (Integer)this.comboDirectionSwitchTicks.get());
      int min = Math.max(3, average / 2);
      int max = Math.max(min + 1, average + average / 2);
      return random.nextInt(min, max + 1);
   }

   private boolean updatePathfinding(LivingEntity target) {
      if (!(Boolean)this.pathfinding.get()) {
         this.clearPath();
         return false;
      } else if (!this.shouldUsePathfinding(target)) {
         this.clearPath();
         return false;
      } else {
         LocalPvpPathfinder pathfinder = this.pathfinder();
         BlockPos targetBlock = BlockPos.ofFloored(target.getX(), target.getY(), target.getZ());
         if (this.shouldRecalculatePath(targetBlock)) {
            int searchRadius = this.effectivePathSearchRadius(target);
            int nodeBudget = this.effectiveMaxPathNodes();
            List<BlockPos> goals = this.combatPathGoals(pathfinder, target, targetBlock, searchRadius);
            Optional<PvpPath> nextPath = goals.isEmpty() ? Optional.empty() : pathfinder.findPathToAny(goals, searchRadius, nodeBudget);
            if (nextPath.isEmpty()) {
               nextPath = this.fallbackTargetPath(pathfinder, targetBlock, searchRadius, nodeBudget);
            }

            if (nextPath.isEmpty() || nextPath.get().isEmpty()) {
               this.clearPath();
               return false;
            }

            this.path = nextPath.get();
            this.pathIndex = this.firstUsefulPathIndex(this.path.nodes());
            this.lastPathTargetBlock = targetBlock;
            this.ticksUntilPathRecalculate = 8;
         } else {
            this.ticksUntilPathRecalculate--;
         }

         if (!this.path.isEmpty() && this.pathIndex < this.path.nodes().size()) {
            this.followPathNode(target, pathfinder);
            return this.mode == TheDestroyer.MovementMode.Pathing;
         } else {
            this.clearPath();
            return false;
         }
      }
   }

   private int effectivePathSearchRadius(LivingEntity target) {
      int configuredRadius = Math.max(6, (Integer)this.pathSearchRadius.get());
      int targetRadius = (int)Math.ceil(this.horizontalDistanceTo(target) + (Double)this.stopDistance.get() + 8.0);
      return MathHelper.clamp(targetRadius, 8, configuredRadius);
   }

   private int effectiveMaxPathNodes() {
      return MathHelper.clamp((Integer)this.maxPathNodes.get(), 512, 3000);
   }

   private boolean shouldRecalculatePath(BlockPos targetBlock) {
      return this.path.isEmpty()
         || this.pathIndex >= this.path.nodes().size()
         || this.ticksUntilPathRecalculate <= 0
         || this.lastPathTargetBlock == null
         || this.squaredBlockDistance(this.lastPathTargetBlock, targetBlock) >= 1.0
         || this.isStuck();
   }

   private Optional<PvpPath> fallbackTargetPath(LocalPvpPathfinder pathfinder, BlockPos targetBlock, int searchRadius, int nodeBudget) {
      Optional<BlockPos> walkable = pathfinder.nearestWalkableNear(targetBlock);
      return walkable.isEmpty() ? Optional.empty() : pathfinder.findPathToAny(List.of(walkable.get()), searchRadius, nodeBudget);
   }

   private List<BlockPos> combatPathGoals(LocalPvpPathfinder pathfinder, LivingEntity target, BlockPos targetBlock, int searchRadius) {
      List<BlockPos> goals = new ArrayList<>();
      Vec3d aimPoint = this.targetPoint(target);
      this.addCombatGoalsAround(pathfinder, goals, target, target.getLerpedPos(1.0F), aimPoint, searchRadius);
      Vec3d velocity = target.getVelocity();
      Vec3d predicted = target.getLerpedPos(1.0F).add(new Vec3d(velocity.x, 0.0, velocity.z).multiply(4.0));
      if (this.horizontalDistance(target.getLerpedPos(1.0F), predicted) > 0.35) {
         this.addCombatGoalsAround(pathfinder, goals, target, predicted, aimPoint, searchRadius);
      }

      if (goals.isEmpty()) {
         pathfinder.nearestWalkableNear(targetBlock).filter(goal -> pathfinder.canSeeTargetFrom(goal, aimPoint)).ifPresent(goals::add);
      }

      goals.sort(Comparator.comparingDouble(goal -> this.combatGoalScore(goal, target)));
      return goals.size() <= 14 ? goals : List.copyOf(goals.subList(0, 14));
   }

   private void addCombatGoalsAround(
      LocalPvpPathfinder pathfinder, List<BlockPos> goals, LivingEntity target, Vec3d center, Vec3d aimPoint, int searchRadius
   ) {
      BlockPos centerBlock = BlockPos.ofFloored(center.x, center.y, center.z);
      int maxRadius = MathHelper.clamp((int)Math.ceil((Double)this.stopDistance.get() + 3.0), 4, Math.min(searchRadius, 12));

      for (int dx = -maxRadius; dx <= maxRadius; dx++) {
         for (int dz = -maxRadius; dz <= maxRadius; dz++) {
            if (dx != 0 || dz != 0) {
               double distanceToTarget = Math.hypot(
                  centerBlock.getX() + dx + 0.5 - target.getX(), centerBlock.getZ() + dz + 0.5 - target.getZ()
               );
               if (!(distanceToTarget < 0.8) && !(distanceToTarget > (Double)this.stopDistance.get() + 1.35)) {
                  for (int dy = 1; dy >= -3; dy--) {
                     BlockPos candidate = centerBlock.add(dx, dy, dz);
                     Optional<BlockPos> walkable = pathfinder.nearestWalkableNear(candidate);
                     if (!walkable.isEmpty()) {
                        BlockPos goal = walkable.get();
                        if (!(Math.abs(goal.getY() - target.getY()) > 3.0) && pathfinder.canSeeTargetFrom(goal, aimPoint)) {
                           if (!goals.contains(goal)) {
                              goals.add(goal);
                           }
                           break;
                        }
                     }
                  }
               }
            }
         }
      }
   }

   private double combatGoalScore(BlockPos goal, LivingEntity target) {
      Vec3d goalCenter = this.nodeCenter(goal);
      double targetDistance = this.horizontalDistance(goalCenter, target.getLerpedPos(1.0F));
      double preferredDistancePenalty = Math.abs(targetDistance - (Double)this.stopDistance.get()) * 2.5;
      double travelPenalty = this.horizontalDistance(this.mc.player.getLerpedPos(1.0F), goalCenter) * 0.18;
      double heightPenalty = Math.abs(goal.getY() - target.getBlockY()) * 0.35;
      return preferredDistancePenalty + travelPenalty + heightPenalty;
   }

   private int firstUsefulPathIndex(List<BlockPos> nodes) {
      if (nodes.size() <= 1) {
         return 0;
      } else {
         Vec3d playerPos = this.mc.player.getLerpedPos(1.0F);

         for (int i = 1; i < nodes.size(); i++) {
            if (this.horizontalDistance(playerPos, this.nodeCenter(nodes.get(i))) > 0.75) {
               return i;
            }
         }

         return nodes.size() - 1;
      }
   }

   private void followPathNode(LivingEntity target, LocalPvpPathfinder pathfinder) {
      List<BlockPos> nodes = this.path.nodes();
      this.skipReachablePathNodes(pathfinder, nodes);

      while (
         this.pathIndex < nodes.size() - 1
            && this.horizontalDistance(this.mc.player.getLerpedPos(1.0F), this.nodeCenter(nodes.get(this.pathIndex))) <= 0.75
      ) {
         this.pathIndex++;
      }

      if (this.pathIndex >= nodes.size()) {
         this.clearPath();
      } else {
         BlockPos node = nodes.get(this.pathIndex);
         Vec3d nodeCenter = this.nodeCenter(node);
         this.pathAimPoint = nodeCenter.add(0.0, this.mc.player.getStandingEyeHeight(), 0.0);
         double horizontalDistance = this.horizontalDistance(this.mc.player.getLerpedPos(1.0F), nodeCenter);
         if (this.pathIndex == nodes.size() - 1 && horizontalDistance <= 0.95) {
            this.clearPath();
         } else {
            boolean sprint = horizontalDistance > Math.max(1.6, (Double)this.sprintDistance.get() * 0.5);
            boolean jump = this.shouldJumpForPathNode(pathfinder, node, nodeCenter, horizontalDistance);
            TheDestroyer.ControlState controls = this.controlsToward(nodeCenter, sprint, jump);
            this.setMode(TheDestroyer.MovementMode.Pathing);
            this.updateControls(controls.forward(), controls.back(), controls.left(), controls.right(), controls.sprint(), controls.jump());
         }
      }
   }

   private boolean shouldUsePathfinding(LivingEntity target) {
      double horizontalDistance = this.horizontalDistanceTo(target);
      double stop = Math.max(0.8, Math.min((Double)this.stopDistance.get(), (Double)this.range.get()));
      return !(horizontalDistance <= stop + 0.15);
   }

   private void skipReachablePathNodes(LocalPvpPathfinder pathfinder, List<BlockPos> nodes) {
      if (this.pathIndex < nodes.size() - 2) {
         BlockPos current = BlockPos.ofFloored(this.mc.player.getX(), this.mc.player.getY(), this.mc.player.getZ());

         for (int candidate = Math.min(nodes.size() - 1, this.pathIndex + 2); candidate > this.pathIndex; candidate--) {
            if (pathfinder.canReachDirectly(current, nodes.get(candidate))) {
               this.pathIndex = candidate;
               return;
            }
         }
      }
   }

   private void updateStuckRecovery() {
      this.stuckRecoveryTicks--;
      this.setMode(TheDestroyer.MovementMode.StuckRecovery);
      boolean jump = this.mc.player.isOnGround()
         && !this.mc.player.isTouchingWater()
         && !this.mc.player.isInLava()
         && !this.mc.player.isClimbing();
      this.updateControls(false, true, this.stuckRecoveryDirection < 0, this.stuckRecoveryDirection > 0, false, jump);
      if (this.stuckRecoveryTicks <= 0) {
         this.resetProgressTracking();
         this.clearPath();
      }
   }

   private void updateStuckState() {
      if (this.progressAnchor == null) {
         this.progressAnchor = this.mc.player.getLerpedPos(1.0F);
         this.progressTicks = 0;
      } else if (!this.lastTickWantedMovement) {
         this.resetProgressTracking();
      } else if (++this.progressTicks >= 12) {
         double progress = this.horizontalDistance(this.progressAnchor, this.mc.player.getLerpedPos(1.0F));
         if (!(progress < 0.18) && !this.mc.player.horizontalCollision) {
            this.stuckSamples = Math.max(0, this.stuckSamples - 1);
         } else {
            this.stuckSamples++;
         }

         this.progressAnchor = this.mc.player.getLerpedPos(1.0F);
         this.progressTicks = 0;
         if (this.stuckSamples >= 2 && this.stuckRecoveryTicks <= 0) {
            this.stuckRecoveryTicks = 10;
            this.stuckRecoveryDirection = ThreadLocalRandom.current().nextBoolean() ? 1 : -1;
         }
      }
   }

   private boolean isStuck() {
      return this.stuckSamples >= 2;
   }

   private void updateControls(boolean forward, boolean back, boolean left, boolean right, boolean sprint, boolean jump) {
      boolean suppressJump = this.shouldSuppressJumpForCrystalPvp();
      TheDestroyer.ControlState requestedControls = new TheDestroyer.ControlState(forward, back, left, right, sprint, suppressJump ? false : jump);
      TheDestroyer.ControlState controls = this.safeControls(requestedControls);
      if (suppressJump) {
         controls = controls.withJump(false);
      }

      this.forwardOwned = this.setKey(this.mc.options.forwardKey, this.forwardOwned, controls.forward());
      this.backOwned = this.setKey(this.mc.options.backKey, this.backOwned, controls.back());
      this.leftOwned = this.setKey(this.mc.options.leftKey, this.leftOwned, controls.left());
      this.rightOwned = this.setKey(this.mc.options.rightKey, this.rightOwned, controls.right());
      this.sprintOwned = this.setKey(this.mc.options.sprintKey, this.sprintOwned, controls.sprint());
      if (suppressJump) {
         if (this.mc.options.jumpKey != null) {
            this.mc.options.jumpKey.setPressed(false);
         }

         this.jumpOwned = false;
      } else {
         this.jumpOwned = this.setKey(this.mc.options.jumpKey, this.jumpOwned, controls.jump());
      }

      this.lastTickWantedMovement = controls.forward() || controls.back() || controls.left() || controls.right();
   }

   private boolean shouldSuppressJumpForCrystalPvp() {
      return this.mode == TheDestroyer.MovementMode.CrystalPvp && this.isCrystalAuraActive();
   }

   private TheDestroyer.ControlState safeControls(TheDestroyer.ControlState controls) {
      if (!controls.hasHorizontalMovement()) {
         return controls;
      } else {
         Vec3d movement = AimMath.worldMovement(
            this.axis(controls.right(), controls.left()), this.axis(controls.forward(), controls.back()), this.mc.player.getYaw()
         );
         if (movement.lengthSquared() < 1.0E-6) {
            return controls;
         } else {
            Vec3d direction = movement.normalize();
            LocalPvpPathfinder pathfinder = this.pathfinder();
            if (pathfinder.hasSafeSupport(this.mc.player.getLerpedPos(1.0F).add(direction.multiply(0.85)))) {
               return controls;
            } else if (controls.jump() && this.canContinueWithPlannedJump(pathfinder, direction)) {
               return controls;
            } else {
               TheDestroyer.ControlState noJump = new TheDestroyer.ControlState(
                  controls.forward(), controls.back(), controls.left(), controls.right(), controls.sprint(), false
               );
               if (pathfinder.hasSafeSupport(this.mc.player.getLerpedPos(1.0F).add(direction.multiply(0.45)))) {
                  return noJump;
               } else if (pathfinder.hasSafeSupport(this.mc.player.getLerpedPos(1.0F).add(direction.multiply(0.2)))) {
                  return noJump;
               } else {
                  if (controls.left() || controls.right()) {
                     TheDestroyer.ControlState straight = new TheDestroyer.ControlState(
                        controls.forward(), controls.back(), false, false, controls.sprint(), false
                     );
                     Vec3d straightMovement = AimMath.worldMovement(0.0, this.axis(straight.forward(), straight.back()), this.mc.player.getYaw());
                     if (straightMovement.lengthSquared() > 1.0E-6
                        && pathfinder.hasSafeSupport(this.mc.player.getLerpedPos(1.0F).add(straightMovement.normalize().multiply(0.65)))) {
                        return straight;
                     }

                     if (straightMovement.lengthSquared() > 1.0E-6
                        && pathfinder.hasSafeSupport(this.mc.player.getLerpedPos(1.0F).add(straightMovement.normalize().multiply(0.3)))) {
                        return new TheDestroyer.ControlState(straight.forward(), straight.back(), false, false, false, false);
                     }
                  }

                  return new TheDestroyer.ControlState(false, false, false, false, false, false);
               }
            }
         }
      }
   }

   private boolean canContinueWithPlannedJump(LocalPvpPathfinder pathfinder, Vec3d direction) {
      Vec3d position = this.mc.player.getLerpedPos(1.0F);
      return pathfinder.hasJumpableLanding(position.add(direction.multiply(0.9)))
         ? true
         : this.mode == TheDestroyer.MovementMode.Pathing && pathfinder.hasSafeSupport(position.add(direction.multiply(1.7)));
   }

   private TheDestroyer.ControlState controlsToward(Vec3d destination, boolean sprint, boolean jump) {
      Vec3d delta = destination.subtract(this.mc.player.getLerpedPos(1.0F));
      Vec3d desired = new Vec3d(delta.x, 0.0, delta.z);
      if (desired.lengthSquared() < 1.0E-6) {
         return new TheDestroyer.ControlState(false, false, false, false, false, false);
      } else {
         desired = desired.normalize();
         TheDestroyer.ControlState best = null;
         double bestScore = -Double.MAX_VALUE;

         for (int forwardAxis = -1; forwardAxis <= 1; forwardAxis++) {
            for (int strafeAxis = -1; strafeAxis <= 1; strafeAxis++) {
               if (forwardAxis != 0 || strafeAxis != 0) {
                  Vec3d movement = AimMath.worldMovement(strafeAxis, forwardAxis, this.mc.player.getYaw());
                  if (!(movement.lengthSquared() < 1.0E-6)) {
                     double score = movement.normalize().dotProduct(desired);
                     if (!(score <= bestScore)) {
                        bestScore = score;
                        best = new TheDestroyer.ControlState(forwardAxis > 0, forwardAxis < 0, strafeAxis < 0, strafeAxis > 0, sprint && forwardAxis > 0, jump);
                     }
                  }
               }
            }
         }

         return best == null ? new TheDestroyer.ControlState(false, false, false, false, false, false) : best;
      }
   }

   private boolean setKey(KeyBinding key, boolean owned, boolean shouldPress) {
      if (key == null) {
         return false;
      } else if (shouldPress) {
         key.setPressed(true);
         return true;
      } else {
         if (owned) {
            key.setPressed(false);
         }

         return false;
      }
   }

   private int axis(boolean positive, boolean negative) {
      if (positive == negative) {
         return 0;
      } else {
         return positive ? 1 : -1;
      }
   }

   private void setMode(TheDestroyer.MovementMode nextMode) {
      if (this.mode != nextMode) {
         this.clearControls();
         this.mode = nextMode;
      }
   }

   private boolean shouldJumpForPathNode(LocalPvpPathfinder pathfinder, BlockPos node, Vec3d nodeCenter, double horizontalDistance) {
      if (!(Boolean)this.jumpObstacles.get()) {
         return false;
      } else if (!this.mc.player.isOnGround()) {
         return false;
      } else {
         return !this.mc.player.isTouchingWater() && !this.mc.player.isInLava() && !this.mc.player.isClimbing()
            ? node.getY() - this.mc.player.getY() >= 0.45 || this.shouldJumpGapToPathNode(pathfinder, node, nodeCenter, horizontalDistance)
            : false;
      }
   }

   private boolean shouldJumpSprint(boolean moveForward, boolean sprint) {
      return this.jumpSprint.get() && moveForward && sprint
         ? !this.mc.player.isTouchingWater() && !this.mc.player.isInLava() && !this.mc.player.isClimbing()
         : false;
   }

   private boolean shouldJumpSprintChase(double horizontalDistance, double stop, boolean moveForward, boolean sprint) {
      return !this.shouldJumpSprint(moveForward, sprint) ? false : horizontalDistance > Math.max(stop + 0.7, (Double)this.sprintDistance.get());
   }

   private boolean shouldJumpGapToPathNode(LocalPvpPathfinder pathfinder, BlockPos node, Vec3d nodeCenter, double horizontalDistance) {
      if (horizontalDistance > 3.25) {
         return false;
      } else if (!this.isStraightPathGapCandidate(node)) {
         return false;
      } else {
         Vec3d delta = nodeCenter.subtract(this.mc.player.getLerpedPos(1.0F));
         Vec3d direction = new Vec3d(delta.x, 0.0, delta.z);
         if (direction.lengthSquared() < 1.0E-6) {
            return false;
         } else {
            direction = direction.normalize();
            Vec3d position = this.mc.player.getLerpedPos(1.0F);
            if (pathfinder.hasSafeSupport(position.add(direction.multiply(0.95)))) {
               return false;
            } else {
               double landingDistance = MathHelper.clamp(horizontalDistance, 1.45, 2.1);
               return pathfinder.hasSafeSupport(position.add(direction.multiply(landingDistance)))
                  || pathfinder.hasSafeSupport(position.add(direction.multiply(landingDistance + 0.35)));
            }
         }
      }
   }

   private boolean isStraightPathGapCandidate(BlockPos node) {
      BlockPos playerBlock = BlockPos.ofFloored(this.mc.player.getX(), this.mc.player.getY(), this.mc.player.getZ());
      int dx = Math.abs(node.getX() - playerBlock.getX());
      int dz = Math.abs(node.getZ() - playerBlock.getZ());
      if (dx != 0 && dz != 0) {
         return false;
      } else {
         int distance = Math.max(dx, dz);
         return distance >= 2 && distance <= 3;
      }
   }

   private boolean shouldJumpTowardTarget(LivingEntity target, double horizontalDistance, boolean movingForward) {
      if (!(Boolean)this.jumpObstacles.get() || !movingForward || !this.mc.player.isOnGround()) {
         return false;
      } else if (!this.mc.player.isTouchingWater() && !this.mc.player.isInLava() && !this.mc.player.isClimbing()) {
         boolean blocked = this.mc.player.horizontalCollision;
         boolean targetIsAbove = target.getY() - this.mc.player.getY() >= 0.75 && horizontalDistance <= 4.0;
         return blocked || targetIsAbove;
      } else {
         return false;
      }
   }

   private void updateTargetAim(LivingEntity target) {
      this.targetPoint = this.targetPoint(target);
      this.targetAngles = AimMath.anglesTo(this.mc.player, this.targetPoint);
   }

   private Vec3d targetPoint(LivingEntity target) {
      return target.getLerpedPos(1.0F).add(0.0, target.getHeight() * 0.72, 0.0);
   }

   private LocalPvpPathfinder pathfinder() {
      if (this.cachedPathfinder == null || this.cachedPathfinderWorld != this.mc.world || this.cachedPathfinderPlayer != this.mc.player) {
         this.cachedPathfinderWorld = this.mc.world;
         this.cachedPathfinderPlayer = this.mc.player;
         this.cachedPathfinder = new LocalPvpPathfinder(this.mc.world, this.mc.player);
      }

      return this.cachedPathfinder;
   }

   private void clearPathfinderSearchCache() {
      if (this.cachedPathfinder != null) {
         this.cachedPathfinder.clearCache();
      }
   }

   private double horizontalDistanceTo(LivingEntity target) {
      double dx = target.getX() - this.mc.player.getX();
      double dz = target.getZ() - this.mc.player.getZ();
      return Math.hypot(dx, dz);
   }

   private void resetAutomation() {
      this.clearControls();
      this.clearAim();
      this.resetState();
   }

   private void resetState() {
      this.target = null;
      this.targetAngles = null;
      this.targetPoint = null;
      this.pathAimPoint = null;
      this.ticksUntilRetarget = 0;
      this.critJumpCooldownTicksRemaining = 0;
      this.normalComboHitWindowTicks = 0;
      this.sprintResetTicksRemaining = 0;
      this.sprintResetCooldownTicksRemaining = 0;
      this.postHitSpacingTicksRemaining = 0;
      this.sprintResetBackTap = false;
      this.silentAuraOwnsAim = false;
      this.clearPathfinderCache();
      this.mode = TheDestroyer.MovementMode.Idle;
      this.clearPath();
      this.clearComboState();
      this.clearCrystalPvpState();
      this.resetProgressTracking();
   }

   private void clearPath() {
      this.path = new PvpPath(List.of(), 0.0);
      this.pathIndex = 0;
      this.ticksUntilPathRecalculate = 0;
      this.lastPathTargetBlock = null;
      this.pathAimPoint = null;
   }

   private void clearPathfinderCache() {
      this.cachedPathfinderWorld = null;
      this.cachedPathfinderPlayer = null;
      this.cachedPathfinder = null;
   }

   private void clearComboState() {
      this.comboStrafeTicks = 0;
      this.comboCooldownTicks = 0;
      this.comboSwitchTicks = 0;
      this.comboDirection = 1;
      this.comboDriveTicks = 0;
      this.comboDriveCooldownTicksRemaining = 0;
   }

   private void clearCrystalPvpState() {
      this.crystalPvpSwitchTicks = 0;
      this.crystalPvpDirection = 1;
      this.crystalPvpDriveTicks = 0;
      this.crystalPvpBackoffTicks = 0;
      this.crystalPvpActionCooldownTicks = 0;
      this.crystalPvpStrafeTicks = 0;
   }

   private void resetProgressTracking() {
      this.progressAnchor = this.mc.player == null ? null : this.mc.player.getLerpedPos(1.0F);
      this.progressTicks = 0;
      this.stuckSamples = 0;
      this.stuckRecoveryTicks = 0;
      this.lastTickWantedMovement = false;
   }

   private void clearAim() {
      this.targetAngles = null;
      this.targetPoint = null;
      this.pathAimPoint = null;
      SilentAimSystem.get().clearOwner("thedestroyer");
   }

   private void clearControls() {
      if (this.mc.options == null) {
         this.forwardOwned = false;
         this.backOwned = false;
         this.leftOwned = false;
         this.rightOwned = false;
         this.sprintOwned = false;
         this.jumpOwned = false;
         this.lastTickWantedMovement = false;
      } else {
         if (this.forwardOwned) {
            this.mc.options.forwardKey.setPressed(false);
         }

         if (this.backOwned) {
            this.mc.options.backKey.setPressed(false);
         }

         if (this.leftOwned) {
            this.mc.options.leftKey.setPressed(false);
         }

         if (this.rightOwned) {
            this.mc.options.rightKey.setPressed(false);
         }

         if (this.sprintOwned) {
            this.mc.options.sprintKey.setPressed(false);
         }

         if (this.jumpOwned) {
            this.mc.options.jumpKey.setPressed(false);
         }

         this.forwardOwned = false;
         this.backOwned = false;
         this.leftOwned = false;
         this.rightOwned = false;
         this.sprintOwned = false;
         this.jumpOwned = false;
         this.lastTickWantedMovement = false;
      }
   }

   public String getInfoString() {
      return this.target == null ? null : this.target.getName().getString() + " " + this.mode.name();
   }

   public PlayerEntity getCurrentTarget() {
      return this.isValidTarget(this.target) && this.target instanceof PlayerEntity player ? player : null;
   }

   public LivingEntity getCurrentLivingTarget() {
      return this.isValidTarget(this.target) ? this.target : null;
   }

   private double horizontalDistance(Vec3d from, Vec3d to) {
      return Math.hypot(to.x - from.x, to.z - from.z);
   }

   private Vec3d nodeCenter(BlockPos pos) {
      return Vec3d.ofBottomCenter(pos);
   }

   private double squaredBlockDistance(BlockPos a, BlockPos b) {
      double dx = a.getX() - b.getX();
      double dy = a.getY() - b.getY();
      double dz = a.getZ() - b.getZ();
      return dx * dx + dy * dy + dz * dz;
   }

   private void tickPvpTechniqueState() {
      if (this.critJumpCooldownTicksRemaining > 0) {
         this.critJumpCooldownTicksRemaining--;
      }

      if (this.normalComboHitWindowTicks > 0) {
         this.normalComboHitWindowTicks--;
      }

      if (this.sprintResetTicksRemaining > 0) {
         this.sprintResetTicksRemaining--;
      }

      if (this.sprintResetCooldownTicksRemaining > 0) {
         this.sprintResetCooldownTicksRemaining--;
      }

      if (this.postHitSpacingTicksRemaining > 0) {
         this.postHitSpacingTicksRemaining--;
      }
   }

   private record ControlState(boolean forward, boolean back, boolean left, boolean right, boolean sprint, boolean jump) {
      private boolean hasHorizontalMovement() {
         return this.forward || this.back || this.left || this.right;
      }

      private boolean hasSidewaysMovement() {
         return this.left || this.right;
      }

      private TheDestroyer.ControlState withJump(boolean jump) {
         return this.jump == jump ? this : new TheDestroyer.ControlState(this.forward, this.back, this.left, this.right, this.sprint, jump);
      }
   }

   private record CrystalMovementCandidate(TheDestroyer.ControlState controls, double score) {
   }

   private static enum CrystalPvpProfile {
      Aggressive,
      Balanced,
      Defensive;
   }

   private static enum MovementMode {
      Idle,
      Chase,
      Combo,
      CrystalPvp,
      Pathing,
      StuckRecovery,
      TotemFreeze,
      Gapping;
   }

   private static enum SprintResetMode {
      Off,
      WTap,
      STap,
      Mixed;
   }
}

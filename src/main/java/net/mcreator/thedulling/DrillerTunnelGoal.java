package net.mcreator.thedulling;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.mcreator.thedulling.entity.DrillerEntity;
import net.mcreator.thedulling.init.ThedullingModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.Goal.Flag;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;

public class DrillerTunnelGoal extends Goal {
   private static final int PLAN_RECALC_INTERVAL = 10;
   private static final int MAX_PLAN_STEPS = 96;
   private static final int BREAKS_PER_TICK = 4;
   private static final double STEP_REACHED_DIST_SQR = 0.5625;
   private static final int EXIT_REACHABLE_CHECKS = 2;
   private static final double TUNNEL_START_PUSH = 0.12;
   private static final double TUNNEL_START_UP_PUSH = 0.08;
   private static final int THORIUM_CORE_PROTECTION_RADIUS = 4;
   private static final int THORIUM_CORE_PROTECTION_RADIUS_SQR = 16;
   private final Map<Long, Boolean> thoriumProtectionCache = new HashMap<>();
   private int reachableConfirmChecks;
   private final Mob mob;
   private final double speed;
   private DrillerTunnelGoal.TunnelPlan currentPlan;
   private int currentStepIndex;
   private int recalcCooldown;
   private int stuckTicks;
   private Vec3 lastPos = Vec3.ZERO;

   public DrillerTunnelGoal(Mob mob, double speed) {
      this.mob = mob;
      this.speed = speed;
      this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
   }

   private LivingEntity getCurrentTunnelTarget() {
      return this.mob.getTarget();
   }

   private boolean hasPylonDuty() {
      if (this.mob instanceof DrillerEntity driller && driller.hasPylonNetworkTunnelDuty()) {
         return true;
      }

      return false;
   }

   private BlockPos getPylonDutyTargetPos() {
      if (this.mob instanceof DrillerEntity driller && driller.hasPylonNetworkTunnelDuty()) {
         return driller.getPylonNetworkTunnelTo();
      }

      return null;
   }

   private Vec3 getPylonDutyTargetCenter() {
      if (this.mob instanceof DrillerEntity driller && driller.hasPylonNetworkTunnelDuty()) {
         return driller.getPylonNetworkTunnelTargetCenter();
      }

      BlockPos pos = this.getPylonDutyTargetPos();
      return pos == null ? this.mob.position() : Vec3.atBottomCenterOf(pos).add(0.0, 1.0, 0.0);
   }

   private void completePylonDuty() {
      if (this.mob instanceof DrillerEntity driller && driller.hasPylonNetworkTunnelDuty()) {
         driller.clearPylonNetworkTunnelDuty();
      }

      this.stopMovement();
      this.currentPlan = null;
      this.currentStepIndex = 0;
      this.stuckTicks = 0;
      this.reachableConfirmChecks = 0;
      this.mob.getNavigation().stop();
   }

   public boolean requiresUpdateEveryTick() {
      return true;
   }

   public boolean canUse() {
      if (!this.mobGriefingAllowed()) {
         return false;
      } else if (this.hasPylonDuty()) {
         BlockPos targetPos = this.getPylonDutyTargetPos();
         if (targetPos == null) {
            this.completePylonDuty();
            return false;
         } else {
            Vec3 targetCenter = this.getPylonDutyTargetCenter();
            if (!this.shouldTunnelToBlockTarget(targetPos, targetCenter)) {
               this.completePylonDuty();
               return false;
            } else {
               this.currentPlan = this.buildPlanToBlockTarget(targetPos, targetCenter);
               this.currentStepIndex = 0;
               this.recalcCooldown = 10;
               this.stuckTicks = 0;
               this.reachableConfirmChecks = 0;
               this.thoriumProtectionCache.clear();
               this.lastPos = this.mob.position();
               return this.currentPlan != null && !this.currentPlan.steps.isEmpty();
            }
         }
      } else {
         LivingEntity target = this.getCurrentTunnelTarget();
         if (target == null || !target.isAlive()) {
            return false;
         } else if (!this.shouldTunnelTo(target)) {
            return false;
         } else {
            this.currentPlan = this.buildPlanTo(target);
            this.currentStepIndex = 0;
            this.recalcCooldown = 10;
            this.stuckTicks = 0;
            this.reachableConfirmChecks = 0;
            this.thoriumProtectionCache.clear();
            this.lastPos = this.mob.position();
            return this.currentPlan != null && !this.currentPlan.steps.isEmpty();
         }
      }
   }

   public boolean canContinueToUse() {
      if (!this.mobGriefingAllowed()) {
         if (this.hasPylonDuty()) {
            this.completePylonDuty();
         }

         return false;
      } else if (this.hasPylonDuty()) {
         BlockPos targetPos = this.getPylonDutyTargetPos();
         if (targetPos == null) {
            this.completePylonDuty();
            return false;
         } else {
            Vec3 targetCenter = this.getPylonDutyTargetCenter();
            if (--this.recalcCooldown <= 0) {
               this.recalcCooldown = 10;
               this.thoriumProtectionCache.clear();
               if (!this.shouldTunnelToBlockTarget(targetPos, targetCenter)) {
                  this.reachableConfirmChecks++;
                  if (this.reachableConfirmChecks >= 2) {
                     this.completePylonDuty();
                     return false;
                  }
               } else {
                  this.reachableConfirmChecks = 0;
               }

               if (this.currentPlan == null || this.currentPlan.targetPos.distManhattan(targetPos) > 3) {
                  this.currentPlan = this.buildPlanToBlockTarget(targetPos, targetCenter);
                  this.currentStepIndex = 0;
                  if (this.currentPlan == null || this.currentPlan.steps.isEmpty()) {
                     this.completePylonDuty();
                     return false;
                  }
               }
            }

            boolean stillRunning = this.currentPlan != null && this.currentStepIndex < this.currentPlan.steps.size();
            if (!stillRunning) {
               this.completePylonDuty();
            }

            return stillRunning;
         }
      } else {
         LivingEntity target = this.getCurrentTunnelTarget();
         if (target != null && target.isAlive()) {
            if (--this.recalcCooldown <= 0) {
               this.recalcCooldown = 10;
               this.thoriumProtectionCache.clear();
               if (!this.shouldTunnelTo(target)) {
                  this.reachableConfirmChecks++;
                  if (this.reachableConfirmChecks >= 2) {
                     return false;
                  }
               } else {
                  this.reachableConfirmChecks = 0;
               }

               if (this.currentPlan == null || this.currentPlan.targetPos.distManhattan(target.blockPosition()) > 3) {
                  this.currentPlan = this.buildPlanTo(target);
                  this.currentStepIndex = 0;
                  if (this.currentPlan == null || this.currentPlan.steps.isEmpty()) {
                     return false;
                  }
               }
            }

            return this.currentPlan != null && this.currentStepIndex < this.currentPlan.steps.size();
         } else {
            return false;
         }
      }
   }

   public void start() {
      this.mob.getNavigation().stop();
      this.stuckTicks = 0;
      this.reachableConfirmChecks = 0;
      this.thoriumProtectionCache.clear();
      this.lastPos = this.mob.position();
   }

   public void stop() {
      this.mob.getNavigation().stop();
      this.currentPlan = null;
      this.currentStepIndex = 0;
      this.stuckTicks = 0;
      this.thoriumProtectionCache.clear();
      this.reachableConfirmChecks = 0;
   }

   private boolean mobGriefingAllowed() {
      return this.mob.level().getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING);
   }

   public void tick() {
      if (this.currentPlan == null) {
         if (this.hasPylonDuty()) {
            this.completePylonDuty();
         }
      } else {
         if (this.hasPylonDuty()) {
            BlockPos targetPos = this.getPylonDutyTargetPos();
            if (targetPos == null) {
               this.completePylonDuty();
               return;
            }

            if (!this.shouldTunnelToBlockTarget(targetPos, this.getPylonDutyTargetCenter())) {
               this.completePylonDuty();
               return;
            }
         } else {
            LivingEntity target = this.getCurrentTunnelTarget();
            if (target == null || !target.isAlive()) {
               return;
            }
         }

         this.mob.getNavigation().stop();
         if (this.currentStepIndex >= this.currentPlan.steps.size()) {
            if (this.hasPylonDuty()) {
               this.completePylonDuty();
            } else {
               this.stopMovement();
            }
         } else {
            DrillerTunnelGoal.TunnelStep step = this.currentPlan.steps.get(this.currentStepIndex);
            if (!this.stepStillPossible(step)) {
               if (this.hasPylonDuty()) {
                  this.replanFromBlockTarget(this.getPylonDutyTargetPos(), this.getPylonDutyTargetCenter());
               } else {
                  LivingEntity targetx = this.getCurrentTunnelTarget();
                  if (targetx != null && targetx.isAlive()) {
                     this.replanFrom(targetx);
                  }
               }
            } else {
               Vec3 stepCenter = Vec3.atBottomCenterOf(step.standPos);
               this.lookToward(stepCenter);
               DrillerTunnelGoal.CarveResult carve = this.carveStep(step);
               if (carve == DrillerTunnelGoal.CarveResult.BLOCKED) {
                  if (this.hasPylonDuty()) {
                     this.completePylonDuty();
                  } else {
                     LivingEntity targetx = this.getCurrentTunnelTarget();
                     if (targetx != null && targetx.isAlive()) {
                        this.replanFrom(targetx);
                     }
                  }
               } else if (step.stationaryBreach) {
                  this.stopMovement();
                  if (carve == DrillerTunnelGoal.CarveResult.CLEAR) {
                     this.currentStepIndex++;
                     this.stuckTicks = 0;
                     this.lastPos = this.mob.position();
                  }
               } else {
                  if (this.isCoreLaneClear(step)) {
                     this.driveToward(stepCenter);
                     this.nudgeIntoStep(stepCenter);
                  } else {
                     this.stopMovement();
                  }

                  if (this.mob.position().distanceToSqr(stepCenter) <= 0.5625) {
                     this.currentStepIndex++;
                     this.stuckTicks = 0;
                     this.lastPos = this.mob.position();
                  } else {
                     if (this.mob.position().distanceToSqr(this.lastPos) < 0.0025) {
                        this.stuckTicks++;
                     } else {
                        this.stuckTicks = 0;
                        this.lastPos = this.mob.position();
                     }

                     if (this.stuckTicks > 20) {
                        if (this.hasPylonDuty()) {
                           this.replanFromBlockTarget(this.getPylonDutyTargetPos(), this.getPylonDutyTargetCenter());
                        } else {
                           LivingEntity targetx = this.getCurrentTunnelTarget();
                           if (targetx != null && targetx.isAlive()) {
                              this.replanFrom(targetx);
                           }
                        }
                     }
                  }
               }
            }
         }
      }
   }

   private int getTunnelHeightBlocks() {
      return Math.max(2, (int)Math.ceil((double)this.mob.getBbHeight() * 2.0));
   }

   private int getTunnelHalfWidthBlocks() {
      int desiredWidthBlocks = Math.max(1, (int)Math.ceil((double)this.mob.getBbWidth() * 2.0));
      return Math.max(0, (int)Math.ceil((double)(desiredWidthBlocks - 1) / 2.0));
   }

   private int getTunnelForwardDepthBlocks() {
      return Math.max(1, (int)Math.ceil((double)this.mob.getBbWidth()));
   }

   private int getVerticalStepForwardDepthBlocks() {
      return Math.max(2, this.getTunnelForwardDepthBlocks());
   }

   private static Direction sideAFor(Direction travelDir) {
      return switch (travelDir) {
         case NORTH, SOUTH -> Direction.EAST;
         case EAST, WEST -> Direction.NORTH;
         default -> Direction.EAST;
      };
   }

   private static Direction sideBFor(Direction travelDir) {
      return switch (travelDir) {
         case NORTH, SOUTH -> Direction.WEST;
         case EAST, WEST -> Direction.SOUTH;
         default -> Direction.WEST;
      };
   }

   private int getCoreLaneHeightBlocks() {
      return Math.min(this.getTunnelHeightBlocks(), Math.max(2, (int)Math.ceil((double)this.mob.getBbHeight()) + 1));
   }

   private void replanFrom(LivingEntity target) {
      this.currentPlan = this.buildPlanTo(target);
      this.currentStepIndex = 0;
      this.mob.getNavigation().stop();
      this.stopMovement();
      this.stuckTicks = 0;
      this.thoriumProtectionCache.clear();
      this.reachableConfirmChecks = 0;
      this.lastPos = this.mob.position();
   }

   private void replanFromBlockTarget(BlockPos targetPos, Vec3 targetCenter) {
      if (targetPos != null && targetCenter != null) {
         this.currentPlan = this.buildPlanToBlockTarget(targetPos, targetCenter);
         this.currentStepIndex = 0;
         this.mob.getNavigation().stop();
         this.stopMovement();
         this.stuckTicks = 0;
         this.thoriumProtectionCache.clear();
         this.reachableConfirmChecks = 0;
         this.lastPos = this.mob.position();
         if (this.currentPlan == null || this.currentPlan.steps.isEmpty()) {
            this.completePylonDuty();
         }
      } else {
         this.completePylonDuty();
      }
   }

   private void stopMovement() {
      this.mob.setZza(0.0F);
      this.mob.setXxa(0.0F);
      this.mob.getMoveControl().setWantedPosition(this.mob.getX(), this.mob.getY(), this.mob.getZ(), 0.0);
   }

   private void lookToward(Vec3 pos) {
      double dx = pos.x - this.mob.getX();
      double dz = pos.z - this.mob.getZ();
      if (!(dx * dx + dz * dz < 1.0E-4)) {
         float targetYaw = (float)(Mth.atan2(dz, dx) * (180.0 / Math.PI)) - 90.0F;
         float newYaw = this.rotlerp(this.mob.getYRot(), targetYaw, 15.0F);
         this.mob.setYRot(newYaw);
         this.mob.setYBodyRot(newYaw);
         this.mob.setYHeadRot(newYaw);
      }
   }

   private void driveToward(Vec3 pos) {
      double dx = pos.x - this.mob.getX();
      double dy = pos.y - this.mob.getY();
      double dz = pos.z - this.mob.getZ();
      double horiz = Math.sqrt(dx * dx + dz * dz);
      this.lookToward(pos);
      this.mob.getMoveControl().setWantedPosition(pos.x, pos.y, pos.z, this.speed);
      if (dy > 0.15 && horiz < 1.5 && this.mob.onGround()) {
         this.mob.getJumpControl().jump();
      }
   }

   private void nudgeIntoStep(Vec3 stepCenter) {
      Vec3 to = new Vec3(stepCenter.x - this.mob.getX(), 0.0, stepCenter.z - this.mob.getZ());
      double distSqr = to.x * to.x + to.z * to.z;
      if (!(distSqr < 1.0E-4) && !(distSqr > 2.56)) {
         Vec3 motion = this.mob.getDeltaMovement();
         double horizSpeedSqr = motion.x * motion.x + motion.z * motion.z;
         if (!(horizSpeedSqr > 0.01)) {
            Vec3 push = to.normalize().scale(0.12);
            double yPush = stepCenter.y > this.mob.getY() + 0.1 ? 0.08 : 0.0;
            this.mob.setDeltaMovement(motion.x + push.x, motion.y + yPush, motion.z + push.z);
         }
      }
   }

   private float rotlerp(float current, float target, float maxTurn) {
      float delta = Mth.wrapDegrees(target - current);
      if (delta > maxTurn) {
         delta = maxTurn;
      }

      if (delta < -maxTurn) {
         delta = -maxTurn;
      }

      return current + delta;
   }

   private boolean isCoreLaneClear(DrillerTunnelGoal.TunnelStep step) {
      if (step.needsVerticalStepPocket) {
         return this.isVerticalStepPocketClear(step);
      } else {
         Level level = this.mob.level();
         int laneHeight = this.getCoreLaneHeightBlocks();

         for (int y = 0; y < laneHeight; y++) {
            BlockPos pos = step.standPos.above(y);
            if (!this.isOpenForMovement(level, pos)) {
               return false;
            }
         }

         return true;
      }
   }

   private boolean isVerticalStepPocketClear(DrillerTunnelGoal.TunnelStep step) {
      Level level = this.mob.level();
      int laneHeight = this.getCoreLaneHeightBlocks();
      int tunnelHalfWidth = this.getTunnelHalfWidthBlocks();
      int forwardDepth = this.getVerticalStepForwardDepthBlocks();
      Direction sideA = sideAFor(step.travelDir);
      Direction sideB = sideBFor(step.travelDir);

      for (int f = 0; f < forwardDepth; f++) {
         BlockPos slice = step.standPos.relative(step.travelDir, f);

         for (int y = 0; y < laneHeight; y++) {
            BlockPos center = slice.above(y);
            if (!this.isOpenForMovement(level, center)) {
               return false;
            }

            for (int i = 1; i <= tunnelHalfWidth; i++) {
               if (!this.isOpenForMovement(level, center.relative(sideA, i))) {
                  return false;
               }

               if (!this.isOpenForMovement(level, center.relative(sideB, i))) {
                  return false;
               }
            }
         }
      }

      return true;
   }

   private boolean isOpenForMovement(Level level, BlockPos pos) {
      if (!level.getFluidState(pos).isEmpty()) {
         return false;
      } else {
         BlockState state = level.getBlockState(pos);
         return state.isAir() || state.getCollisionShape(level, pos).isEmpty();
      }
   }

   private boolean shouldTunnelTo(LivingEntity target) {
      if (!this.hasUsableNormalPath(target)) {
         return true;
      } else {
         return this.hasTightFrontObstructionToward(target) ? true : this.hasLowCeilingDropToward(target);
      }
   }

   private boolean shouldTunnelToBlockTarget(BlockPos targetPos, Vec3 targetCenter) {
      if (targetPos != null && targetCenter != null) {
         Level level = this.mob.level();
         Vec3 from = this.mob.position().add(0.0, (double)this.mob.getBbHeight() * 0.5, 0.0);
         if (this.hasMotionBlockingBlocksBetween(level, from, targetCenter)) {
            return true;
         } else {
            return this.hasTightFrontObstructionToward(targetCenter) ? true : this.hasLowCeilingDropToward(targetCenter);
         }
      } else {
         return false;
      }
   }

   private boolean hasTightFrontObstructionToward(Vec3 targetCenter) {
      Vec3 dir = this.horizontalDirectionToward(targetCenter);
      if (dir == null) {
         return false;
      } else {
         Level level = this.mob.level();
         Vec3 side = new Vec3(-dir.z, 0.0, dir.x);
         double halfWidth = Math.max(0.45, (double)this.mob.getBbWidth() * 0.5 - 0.05);
         double[] sideOffsets = new double[]{0.0, halfWidth, -halfWidth};
         double[] forwardSamples = new double[]{0.65, 1.1};
         int checkHeight = this.getCoreLaneHeightBlocks();

         for (double forward : forwardSamples) {
            Vec3 base = new Vec3(this.mob.getX(), this.mob.getY(), this.mob.getZ()).add(dir.scale(forward));

            for (double sideOffset : sideOffsets) {
               Vec3 sample = base.add(side.scale(sideOffset));

               for (int y = 0; y < checkHeight; y++) {
                  BlockPos pos = BlockPos.containing(sample.x, this.mob.getY() + (double)y, sample.z);
                  if (this.isBlockingMovement(level, pos)) {
                     return true;
                  }
               }
            }
         }

         return false;
      }
   }

   private boolean hasLowCeilingDropToward(Vec3 targetCenter) {
      if (targetCenter.y >= this.mob.getY() - 0.25) {
         return false;
      } else {
         Vec3 dir = this.horizontalDirectionToward(targetCenter);
         if (dir == null) {
            return false;
         } else {
            Level level = this.mob.level();
            int clearHeight = this.getCoreLaneHeightBlocks();
            BlockPos frontFeet = BlockPos.containing(this.mob.getX() + dir.x * 0.85, this.mob.getY(), this.mob.getZ() + dir.z * 0.85);
            BlockPos lowerStand = frontFeet.below();
            boolean dropSpaceOpen = true;

            for (int y = 0; y < clearHeight; y++) {
               if (!this.isOpenForMovement(level, lowerStand.above(y))) {
                  dropSpaceOpen = false;
                  break;
               }
            }

            boolean lowLip = false;

            for (int yx = 1; yx < clearHeight; yx++) {
               if (this.isBlockingMovement(level, frontFeet.above(yx))) {
                  lowLip = true;
                  break;
               }
            }

            return dropSpaceOpen && lowLip;
         }
      }
   }

   private Vec3 horizontalDirectionToward(Vec3 targetCenter) {
      Vec3 dir = new Vec3(targetCenter.x - this.mob.getX(), 0.0, targetCenter.z - this.mob.getZ());
      double lenSqr = dir.x * dir.x + dir.z * dir.z;
      return lenSqr < 1.0E-4 ? null : dir.normalize();
   }

   private boolean hasMotionBlockingBlocksBetweenPlannedStepAndTarget(Level level, BlockPos stepPos, LivingEntity target) {
      if (target == null) {
         return false;
      } else {
         Vec3 from = Vec3.atBottomCenterOf(stepPos).add(0.0, (double)this.mob.getBbHeight() * 0.5, 0.0);
         Vec3 to = target.position().add(0.0, (double)target.getBbHeight() * 0.5, 0.0);
         return this.hasMotionBlockingBlocksBetween(level, from, to);
      }
   }

   private boolean hasMotionBlockingBlocksBetween(Level level, Vec3 from, Vec3 to) {
      if (level != null && from != null && to != null) {
         HitResult hit = level.clip(new ClipContext(from, to, Block.COLLIDER, Fluid.NONE, this.mob));
         return hit.getType() != Type.MISS;
      } else {
         return false;
      }
   }

   private boolean hasUsableNormalPath(LivingEntity target) {
      PathNavigation nav = this.mob.getNavigation();
      Path path = nav.createPath(target, 0);
      return path != null && path.canReach();
   }

   private boolean hasTightFrontObstructionToward(LivingEntity target) {
      return this.hasTightFrontObstructionToward(target.position().add(0.0, (double)target.getBbHeight() * 0.5, 0.0));
   }

   private boolean hasLowCeilingDropToward(LivingEntity target) {
      return this.hasLowCeilingDropToward(target.position().add(0.0, (double)target.getBbHeight() * 0.5, 0.0));
   }

   private Vec3 horizontalDirectionToward(LivingEntity target) {
      return this.horizontalDirectionToward(target.position().add(0.0, (double)target.getBbHeight() * 0.5, 0.0));
   }

   private boolean isBlockingMovement(Level level, BlockPos pos) {
      if (!level.getFluidState(pos).isEmpty()) {
         return true;
      } else {
         BlockState state = level.getBlockState(pos);
         return !state.isAir() && !state.getCollisionShape(level, pos).isEmpty();
      }
   }

   private DrillerTunnelGoal.TunnelPlan buildPlanTo(LivingEntity target) {
      Level level = this.mob.level();
      BlockPos cursor = this.mob.blockPosition();
      BlockPos targetPos = target.blockPosition();
      List<DrillerTunnelGoal.TunnelStep> steps = new ArrayList<>();
      Set<BlockPos> visited = new HashSet<>();
      int guard = 0;

      while (guard++ < 96) {
         if (this.isCloseEnoughByBlock(cursor, targetPos)) {
            if (this.hasMotionBlockingBlocksBetweenPlannedStepAndTarget(level, cursor, target)) {
               DrillerTunnelGoal.TunnelStep breachStep = this.tryBuildTargetBreachStep(level, cursor, target);
               if (breachStep == null) {
                  return steps.isEmpty() ? null : new DrillerTunnelGoal.TunnelPlan(targetPos.immutable(), steps);
               }

               steps.add(breachStep);
            }
            break;
         }

         Direction primary = this.primaryHorizontalDirection(cursor, targetPos);
         DrillerTunnelGoal.StepMode preferredMode = this.preferredMode(cursor, targetPos);
         DrillerTunnelGoal.TunnelStep next = this.tryStep(level, cursor, targetPos, primary, preferredMode);
         if (next == null) {
            next = this.tryStep(level, cursor, targetPos, this.leftOf(primary), preferredMode);
         }

         if (next == null) {
            next = this.tryStep(level, cursor, targetPos, this.rightOf(primary), preferredMode);
         }

         if (next == null && preferredMode != DrillerTunnelGoal.StepMode.FLAT) {
            next = this.tryStep(level, cursor, targetPos, primary, DrillerTunnelGoal.StepMode.FLAT);
            if (next == null) {
               next = this.tryStep(level, cursor, targetPos, this.leftOf(primary), DrillerTunnelGoal.StepMode.FLAT);
            }

            if (next == null) {
               next = this.tryStep(level, cursor, targetPos, this.rightOf(primary), DrillerTunnelGoal.StepMode.FLAT);
            }
         }

         if (next == null) {
            return null;
         }

         if (!visited.add(next.standPos)) {
            return null;
         }

         steps.add(next);
         cursor = next.standPos;
      }

      return steps.isEmpty() ? null : new DrillerTunnelGoal.TunnelPlan(targetPos.immutable(), steps);
   }

   private DrillerTunnelGoal.TunnelPlan buildPlanToBlockTarget(BlockPos targetPos, Vec3 targetCenter) {
      Level level = this.mob.level();
      BlockPos cursor = this.mob.blockPosition();
      List<DrillerTunnelGoal.TunnelStep> steps = new ArrayList<>();
      Set<BlockPos> visited = new HashSet<>();
      int guard = 0;

      while (guard++ < 96) {
         if (this.isCloseEnoughByBlock(cursor, targetPos)) {
            if (this.hasMotionBlockingBlocksBetweenPlannedStepAndTarget(level, cursor, targetCenter)) {
               DrillerTunnelGoal.TunnelStep breachStep = this.tryBuildTargetBreachStep(level, cursor, targetPos);
               if (breachStep == null) {
                  return steps.isEmpty() ? null : new DrillerTunnelGoal.TunnelPlan(targetPos.immutable(), steps);
               }

               steps.add(breachStep);
            }
            break;
         }

         Direction primary = this.primaryHorizontalDirection(cursor, targetPos);
         DrillerTunnelGoal.StepMode preferredMode = this.preferredMode(cursor, targetPos);
         DrillerTunnelGoal.TunnelStep next = this.tryStep(level, cursor, targetPos, primary, preferredMode);
         if (next == null) {
            next = this.tryStep(level, cursor, targetPos, this.leftOf(primary), preferredMode);
         }

         if (next == null) {
            next = this.tryStep(level, cursor, targetPos, this.rightOf(primary), preferredMode);
         }

         if (next == null && preferredMode != DrillerTunnelGoal.StepMode.FLAT) {
            next = this.tryStep(level, cursor, targetPos, primary, DrillerTunnelGoal.StepMode.FLAT);
            if (next == null) {
               next = this.tryStep(level, cursor, targetPos, this.leftOf(primary), DrillerTunnelGoal.StepMode.FLAT);
            }

            if (next == null) {
               next = this.tryStep(level, cursor, targetPos, this.rightOf(primary), DrillerTunnelGoal.StepMode.FLAT);
            }
         }

         if (next == null) {
            return null;
         }

         if (!visited.add(next.standPos)) {
            return null;
         }

         steps.add(next);
         cursor = next.standPos;
      }

      return steps.isEmpty() ? null : new DrillerTunnelGoal.TunnelPlan(targetPos.immutable(), steps);
   }

   private boolean hasMotionBlockingBlocksBetweenPlannedStepAndTarget(Level level, BlockPos stepPos, Vec3 targetCenter) {
      if (targetCenter == null) {
         return false;
      } else {
         Vec3 from = Vec3.atBottomCenterOf(stepPos).add(0.0, (double)this.mob.getBbHeight() * 0.5, 0.0);
         return this.hasMotionBlockingBlocksBetween(level, from, targetCenter);
      }
   }

   private DrillerTunnelGoal.TunnelStep tryBuildTargetBreachStep(Level level, BlockPos fromStand, BlockPos targetPos) {
      if (!this.canStandAt(level, fromStand)) {
         return null;
      } else {
         List<BlockPos> clearPositions = this.buildTargetBreachVolume(fromStand, targetPos);
         if (clearPositions.isEmpty()) {
            return null;
         } else {
            for (BlockPos pos : clearPositions) {
               if (!this.clearableForTunnel(level, pos)) {
                  return null;
               }
            }

            return new DrillerTunnelGoal.TunnelStep(
               fromStand.immutable(), clearPositions, this.primaryHorizontalDirection(fromStand, targetPos), DrillerTunnelGoal.StepMode.FLAT, false, true
            );
         }
      }
   }

   private List<BlockPos> buildTargetBreachVolume(BlockPos fromStand, BlockPos targetPos) {
      List<BlockPos> out = new ArrayList<>();
      int halfWidth = this.getTunnelHalfWidthBlocks();
      int tunnelHeight = this.getCoreLaneHeightBlocks();
      int minX = Math.min(fromStand.getX(), targetPos.getX()) - halfWidth;
      int maxX = Math.max(fromStand.getX(), targetPos.getX()) + halfWidth;
      int minZ = Math.min(fromStand.getZ(), targetPos.getZ()) - halfWidth;
      int maxZ = Math.max(fromStand.getZ(), targetPos.getZ()) + halfWidth;
      int minY = Math.min(fromStand.getY(), targetPos.getY());
      int maxY = Math.max(fromStand.getY(), targetPos.getY()) + tunnelHeight;

      for (int x = minX; x <= maxX; x++) {
         for (int y = minY; y <= maxY; y++) {
            for (int z = minZ; z <= maxZ; z++) {
               BlockPos pos = new BlockPos(x, y, z);
               addUnique(out, pos);
            }
         }
      }

      return out;
   }

   private DrillerTunnelGoal.TunnelStep tryStep(Level level, BlockPos from, BlockPos targetPos, Direction dir, DrillerTunnelGoal.StepMode mode) {
      BlockPos nextStand = switch (mode) {
         case UP -> from.relative(dir).above();
         case DOWN -> from.relative(dir).below();
         default -> from.relative(dir);
      };
      int oldDist = this.manhattan(from, targetPos);
      int newDist = this.manhattan(nextStand, targetPos);
      if (newDist > oldDist + 2) {
         return null;
      } else if (!this.canStandAt(level, nextStand)) {
         return null;
      } else {
         boolean needsVerticalStepPocket = this.needsVerticalStepPocket(mode);
         List<BlockPos> clearPositions = this.buildClearVolume(nextStand, dir, needsVerticalStepPocket);

         for (BlockPos pos : clearPositions) {
            if (!this.clearableForTunnel(level, pos)) {
               return null;
            }
         }

         return new DrillerTunnelGoal.TunnelStep(nextStand.immutable(), clearPositions, dir, mode, needsVerticalStepPocket, false);
      }
   }

   private DrillerTunnelGoal.TunnelStep tryBuildTargetBreachStep(Level level, BlockPos fromStand, LivingEntity target) {
      if (!this.canStandAt(level, fromStand)) {
         return null;
      } else {
         List<BlockPos> clearPositions = this.buildTargetBreachVolume(fromStand, target);
         if (clearPositions.isEmpty()) {
            return null;
         } else {
            for (BlockPos pos : clearPositions) {
               if (!this.clearableForTunnel(level, pos)) {
                  return null;
               }
            }

            return new DrillerTunnelGoal.TunnelStep(
               fromStand.immutable(),
               clearPositions,
               this.primaryHorizontalDirection(fromStand, target.blockPosition()),
               DrillerTunnelGoal.StepMode.FLAT,
               false,
               true
            );
         }
      }
   }

   private List<BlockPos> buildTargetBreachVolume(BlockPos fromStand, LivingEntity target) {
      List<BlockPos> out = new ArrayList<>();
      BlockPos targetPos = target.blockPosition();
      int halfWidth = this.getTunnelHalfWidthBlocks();
      int tunnelHeight = this.getCoreLaneHeightBlocks();
      int minX = Math.min(fromStand.getX(), targetPos.getX()) - halfWidth;
      int maxX = Math.max(fromStand.getX(), targetPos.getX()) + halfWidth;
      int minZ = Math.min(fromStand.getZ(), targetPos.getZ()) - halfWidth;
      int maxZ = Math.max(fromStand.getZ(), targetPos.getZ()) + halfWidth;
      int minY = Math.min(fromStand.getY(), targetPos.getY());
      int maxY = Math.max(fromStand.getY(), targetPos.getY()) + tunnelHeight;

      for (int x = minX; x <= maxX; x++) {
         for (int y = minY; y <= maxY; y++) {
            for (int z = minZ; z <= maxZ; z++) {
               BlockPos pos = new BlockPos(x, y, z);
               addUnique(out, pos);
            }
         }
      }

      return out;
   }

   private boolean needsVerticalStepPocket(DrillerTunnelGoal.StepMode mode) {
      return mode == DrillerTunnelGoal.StepMode.DOWN || mode == DrillerTunnelGoal.StepMode.UP;
   }

   private boolean stepStillPossible(DrillerTunnelGoal.TunnelStep step) {
      Level level = this.mob.level();
      if (!this.canStandAt(level, step.standPos)) {
         return false;
      } else {
         for (BlockPos pos : step.clearPositions) {
            if (!this.clearableForTunnel(level, pos)) {
               return false;
            }
         }

         return true;
      }
   }

   private DrillerTunnelGoal.CarveResult carveStep(DrillerTunnelGoal.TunnelStep step) {
      if (!this.mobGriefingAllowed()) {
         return DrillerTunnelGoal.CarveResult.BLOCKED;
      } else {
         Level level = this.mob.level();
         int brokenThisTick = 0;
         boolean anyRemaining = false;

         for (BlockPos pos : this.getBreakOrder(step)) {
            BlockState state = level.getBlockState(pos);
            if (!state.isAir() || !level.getFluidState(pos).isEmpty()) {
               if (!level.getFluidState(pos).isEmpty()) {
                  return DrillerTunnelGoal.CarveResult.BLOCKED;
               }

               if (!state.getCollisionShape(level, pos).isEmpty()) {
                  if (!this.canBreak(state, level, pos)) {
                     return DrillerTunnelGoal.CarveResult.BLOCKED;
                  }

                  anyRemaining = true;
                  if (brokenThisTick < 4) {
                     level.destroyBlock(pos, false, this.mob);
                     brokenThisTick++;
                  }
               }
            }
         }

         return !anyRemaining ? DrillerTunnelGoal.CarveResult.CLEAR : DrillerTunnelGoal.CarveResult.PARTIAL;
      }
   }

   private List<BlockPos> getBreakOrder(DrillerTunnelGoal.TunnelStep step) {
      List<BlockPos> ordered = new ArrayList<>();
      if (step.needsVerticalStepPocket) {
         this.addVerticalStepPocketBreakOrder(step, ordered);
      } else {
         int laneHeight = this.getCoreLaneHeightBlocks();

         for (int y = 0; y < laneHeight; y++) {
            addUnique(ordered, step.standPos.above(y));
         }
      }

      for (BlockPos pos : step.clearPositions) {
         addUnique(ordered, pos);
      }

      return ordered;
   }

   private void addVerticalStepPocketBreakOrder(DrillerTunnelGoal.TunnelStep step, List<BlockPos> ordered) {
      int laneHeight = this.getCoreLaneHeightBlocks();
      int tunnelHalfWidth = this.getTunnelHalfWidthBlocks();
      int forwardDepth = this.getVerticalStepForwardDepthBlocks();
      Direction sideA = sideAFor(step.travelDir);
      Direction sideB = sideBFor(step.travelDir);

      for (int f = 0; f < forwardDepth; f++) {
         BlockPos slice = step.standPos.relative(step.travelDir, f);

         for (int y = 0; y < laneHeight; y++) {
            BlockPos center = slice.above(y);
            addUnique(ordered, center);

            for (int i = 1; i <= tunnelHalfWidth; i++) {
               addUnique(ordered, center.relative(sideA, i));
               addUnique(ordered, center.relative(sideB, i));
            }
         }
      }
   }

   private static void addUnique(List<BlockPos> list, BlockPos pos) {
      if (!list.contains(pos)) {
         list.add(pos);
      }
   }

   private boolean canStandAt(Level level, BlockPos standPos) {
      int tunnelHeight = this.getTunnelHeightBlocks();
      BlockPos floorPos = standPos.below();
      BlockState floor = level.getBlockState(floorPos);
      if (!floor.isFaceSturdy(level, floorPos, Direction.UP)) {
         return false;
      } else if (!level.getFluidState(standPos).isEmpty()) {
         return false;
      } else {
         for (int y = 0; y < tunnelHeight; y++) {
            BlockPos test = standPos.above(y);
            if (!level.getFluidState(test).isEmpty()) {
               return false;
            }
         }

         return true;
      }
   }

   private boolean clearableForTunnel(Level level, BlockPos pos) {
      BlockState state = level.getBlockState(pos);
      if (state.isAir() && level.getFluidState(pos).isEmpty()) {
         return true;
      } else if (!level.getFluidState(pos).isEmpty()) {
         return false;
      } else {
         return state.getCollisionShape(level, pos).isEmpty() ? true : this.canBreak(state, level, pos);
      }
   }

   private boolean canBreak(BlockState state, Level level, BlockPos pos) {
      float hardness = state.getDestroySpeed(level, pos);
      if (hardness < 0.0F) {
         return false;
      } else if (hardness >= 9.0F) {
         return false;
      } else if (state.hasBlockEntity()) {
         return false;
      } else if (!level.getFluidState(pos).isEmpty()) {
         return false;
      } else {
         return level.getFluidState(pos.below()).is(FluidTags.LAVA) ? false : !this.isProtectedByThoriumCore(level, pos);
      }
   }

   private boolean isProtectedByThoriumCore(Level level, BlockPos pos) {
      long key = pos.asLong();
      Boolean cached = this.thoriumProtectionCache.get(key);
      if (cached != null) {
         return cached;
      } else {
         boolean protectedByCore = this.computeThoriumProtection(level, pos);
         this.thoriumProtectionCache.put(key, protectedByCore);
         return protectedByCore;
      }
   }

   private boolean computeThoriumProtection(Level level, BlockPos pos) {
      int r = 4;
      BlockPos min = pos.offset(-r, -r, -r);
      BlockPos max = pos.offset(r, r, r);

      for (BlockPos checkPos : BlockPos.betweenClosed(min, max)) {
         int dx = checkPos.getX() - pos.getX();
         int dy = checkPos.getY() - pos.getY();
         int dz = checkPos.getZ() - pos.getZ();
         if (dx * dx + dy * dy + dz * dz <= 16
            && level.getBlockState(checkPos).is((net.minecraft.world.level.block.Block)ThedullingModBlocks.THORIUM_CORE.get())) {
            return true;
         }
      }

      return false;
   }

   private List<BlockPos> buildClearVolume(BlockPos standPos, Direction travelDir, boolean verticalStepPocket) {
      List<BlockPos> out = new ArrayList<>();
      int tunnelHeight = this.getTunnelHeightBlocks();
      int tunnelHalfWidth = this.getTunnelHalfWidthBlocks();
      Direction sideA = sideAFor(travelDir);
      Direction sideB = sideBFor(travelDir);
      int forwardDepth = verticalStepPocket ? this.getVerticalStepForwardDepthBlocks() : this.getTunnelForwardDepthBlocks();

      for (int f = 0; f < forwardDepth; f++) {
         BlockPos slice = standPos.relative(travelDir, f);

         for (int y = 0; y < tunnelHeight; y++) {
            out.add(slice.above(y));

            for (int i = 1; i <= tunnelHalfWidth; i++) {
               out.add(slice.relative(sideA, i).above(y));
               out.add(slice.relative(sideB, i).above(y));
            }
         }
      }

      return out;
   }

   private boolean isCloseEnoughByBlock(BlockPos a, BlockPos b) {
      return Math.abs(a.getX() - b.getX()) <= 1 && Math.abs(a.getY() - b.getY()) <= 1 && Math.abs(a.getZ() - b.getZ()) <= 1;
   }

   private int manhattan(BlockPos a, BlockPos b) {
      return Math.abs(a.getX() - b.getX()) + Math.abs(a.getY() - b.getY()) + Math.abs(a.getZ() - b.getZ());
   }

   private DrillerTunnelGoal.StepMode preferredMode(BlockPos from, BlockPos target) {
      int dy = target.getY() - from.getY();
      if (dy > 1) {
         return DrillerTunnelGoal.StepMode.UP;
      } else {
         return dy < -1 ? DrillerTunnelGoal.StepMode.DOWN : DrillerTunnelGoal.StepMode.FLAT;
      }
   }

   private Direction primaryHorizontalDirection(BlockPos from, BlockPos to) {
      int dx = to.getX() - from.getX();
      int dz = to.getZ() - from.getZ();
      if (Math.abs(dx) >= Math.abs(dz)) {
         return dx >= 0 ? Direction.EAST : Direction.WEST;
      } else {
         return dz >= 0 ? Direction.SOUTH : Direction.NORTH;
      }
   }

   private Direction leftOf(Direction dir) {
      return switch (dir) {
         case NORTH -> Direction.WEST;
         case SOUTH -> Direction.EAST;
         case EAST -> Direction.NORTH;
         case WEST -> Direction.SOUTH;
         default -> Direction.NORTH;
      };
   }

   private Direction rightOf(Direction dir) {
      return switch (dir) {
         case NORTH -> Direction.EAST;
         case SOUTH -> Direction.WEST;
         case EAST -> Direction.SOUTH;
         case WEST -> Direction.NORTH;
         default -> Direction.SOUTH;
      };
   }

   private static enum CarveResult {
      BLOCKED,
      PARTIAL,
      CLEAR;
   }

   private static enum StepMode {
      FLAT,
      UP,
      DOWN;
   }

   private static class TunnelPlan {
      private final BlockPos targetPos;
      private final List<DrillerTunnelGoal.TunnelStep> steps;

      private TunnelPlan(BlockPos targetPos, List<DrillerTunnelGoal.TunnelStep> steps) {
         this.targetPos = targetPos;
         this.steps = steps;
      }
   }

   private static class TunnelStep {
      private final BlockPos standPos;
      private final List<BlockPos> clearPositions;
      private final Direction travelDir;
      private final DrillerTunnelGoal.StepMode mode;
      private final boolean needsVerticalStepPocket;
      private final boolean stationaryBreach;

      private TunnelStep(
         BlockPos standPos,
         List<BlockPos> clearPositions,
         Direction travelDir,
         DrillerTunnelGoal.StepMode mode,
         boolean needsVerticalStepPocket,
         boolean stationaryBreach
      ) {
         this.standPos = standPos;
         this.clearPositions = clearPositions;
         this.travelDir = travelDir;
         this.mode = mode;
         this.needsVerticalStepPocket = needsVerticalStepPocket;
         this.stationaryBreach = stationaryBreach;
      }
   }
}

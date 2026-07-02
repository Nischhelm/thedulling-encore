package net.mcreator.thedulling;

import net.mcreator.thedulling.entity.DemigodEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

public class DemigodDriver {
   private final DemigodEntity mob;
   private final MutableBlockPos probePos = new MutableBlockPos();
   private static final float TURN_DEG_PER_TICK = 4.0F;
   private static final float STEER_BIAS_DEG = 40.0F;
   private static final int STEER_BIAS_TICKS = 12;
   private static final float FULL_DRIVE_MAX_YAW_ERR = 25.0F;
   private static final float MIN_DRIVE_MAX_YAW_ERR = 75.0F;
   private static final float BLOCKED_DRIVE_MULT = 0.75F;
   private static final int PROGRESS_SAMPLE_INTERVAL = 4;
   private static final double MIN_PROGRESS_PER_SAMPLE = 0.18;
   private static final int STUCK_SCORE_TO_STEER = 3;
   private static final double PROBE_FORWARD_PAD = 1.25;
   private static final double PROBE_LATERAL_FRACTION = 0.35;
   private double lastSampleX;
   private double lastSampleZ;
   private int progressSampleCooldown = 0;
   private int stuckScore = 0;
   private int steerBias = 0;
   private int steerBiasTicks = 0;

   public DemigodDriver(DemigodEntity mob) {
      this.mob = mob;
      this.lastSampleX = mob.getX();
      this.lastSampleZ = mob.getZ();
   }

   public void reset() {
      this.stop();
      this.lastSampleX = this.mob.getX();
      this.lastSampleZ = this.mob.getZ();
      this.progressSampleCooldown = 0;
      this.stuckScore = 0;
      this.steerBias = 0;
      this.steerBiasTicks = 0;
   }

   public void stop() {
      this.mob.getNavigation().stop();
      this.mob.setSpeed(0.0F);
      this.mob.setZza(0.0F);
      this.mob.setXxa(0.0F);
      Vec3 dm = this.mob.getDeltaMovement();
      this.mob.setDeltaMovement(0.0, dm.y, 0.0);
   }

   public void tickChase(LivingEntity target, double speedMult) {
      if (target != null && target.isAlive()) {
         this.mob.getNavigation().stop();
         float desiredYaw = this.getDesiredYawTo(target);
         if (this.steerBiasTicks > 0 && this.steerBias != 0) {
            desiredYaw = Mth.wrapDegrees(desiredYaw + (float)this.steerBias * 40.0F);
            this.steerBiasTicks--;
            if (this.steerBiasTicks <= 0) {
               this.steerBiasTicks = 0;
               this.steerBias = 0;
            }
         }

         float newYaw = Mth.approachDegrees(this.mob.getYRot(), desiredYaw, 4.0F);
         this.applyYaw(newYaw);
         float yawErr = Math.abs(Mth.wrapDegrees(desiredYaw - newYaw));
         boolean blockedAhead = this.headingBlocked(newYaw);
         if (blockedAhead && this.steerBiasTicks <= 0) {
            this.chooseSteerBias(target);
            if (this.steerBias != 0) {
               desiredYaw = Mth.wrapDegrees(this.getDesiredYawTo(target) + (float)this.steerBias * 40.0F);
               newYaw = Mth.approachDegrees(this.mob.getYRot(), desiredYaw, 4.0F);
               this.applyYaw(newYaw);
               yawErr = Math.abs(Mth.wrapDegrees(desiredYaw - newYaw));
               blockedAhead = this.headingBlocked(newYaw);
            }
         }

         float drive = this.computeDrive(yawErr);
         if (blockedAhead) {
            drive *= 0.75F;
         }

         float baseSpeed = (float)this.mob.getAttributeValue(Attributes.MOVEMENT_SPEED) * (float)speedMult;
         this.mob.setSpeed(baseSpeed);
         double yawRad = Math.toRadians((double)newYaw);
         double fx = -Math.sin(yawRad);
         double fz = Math.cos(yawRad);
         double targetVx = fx * (double)baseSpeed * (double)drive;
         double targetVz = fz * (double)baseSpeed * (double)drive;
         Vec3 dm = this.mob.getDeltaMovement();
         double blend = this.mob.onGround() ? 0.35 : 0.15;
         double newVx = Mth.lerp(blend, dm.x, targetVx);
         double newVz = Mth.lerp(blend, dm.z, targetVz);
         this.mob.setDeltaMovement(newVx, dm.y, newVz);
         this.mob.hasImpulse = true;
         this.mob.setZza(drive);
         this.tickProgress(target, drive, yawErr);
      } else {
         this.stop();
      }
   }

   private void tickProgress(LivingEntity target, float drive, float yawErr) {
      if (this.progressSampleCooldown > 0) {
         this.progressSampleCooldown--;
      } else {
         double dx = this.mob.getX() - this.lastSampleX;
         double dz = this.mob.getZ() - this.lastSampleZ;
         double moved = Math.sqrt(dx * dx + dz * dz);
         boolean shouldEvaluate = drive > 0.65F && yawErr < 40.0F && this.mob.distanceToSqr(target) > 16.0;
         if (shouldEvaluate) {
            if (!(moved < 0.18) && !this.headingBlocked(this.mob.getYRot())) {
               this.stuckScore = Math.max(0, this.stuckScore - 1);
            } else {
               this.stuckScore++;
               if (this.stuckScore >= 3 && this.steerBiasTicks <= 0) {
                  this.chooseSteerBias(target);
                  this.stuckScore = 0;
               }
            }
         } else {
            this.stuckScore = Math.max(0, this.stuckScore - 1);
         }

         this.lastSampleX = this.mob.getX();
         this.lastSampleZ = this.mob.getZ();
         this.progressSampleCooldown = 4;
      }
   }

   private void chooseSteerBias(LivingEntity target) {
      float baseYaw = this.getDesiredYawTo(target);
      int leftScore = this.scoreHeading(Mth.wrapDegrees(baseYaw - 40.0F));
      int rightScore = this.scoreHeading(Mth.wrapDegrees(baseYaw + 40.0F));
      if (leftScore > rightScore) {
         this.steerBias = -1;
      } else if (rightScore > leftScore) {
         this.steerBias = 1;
      } else {
         this.steerBias = (this.mob.tickCount & 1) == 0 ? -1 : 1;
      }

      this.steerBiasTicks = 12;
   }

   private int scoreHeading(float yawDeg) {
      Level level = this.mob.level();
      double yawRad = Math.toRadians((double)yawDeg);
      double fx = -Math.sin(yawRad);
      double fz = Math.cos(yawRad);
      double rx = fz;
      double rz = -fx;
      double halfWidth = Math.max(0.75, (double)this.mob.getBbWidth() * 0.5);
      double probeForward = halfWidth + 1.25;
      double lateral = halfWidth * 0.35;
      double[] offsets = new double[]{-lateral, 0.0, lateral};
      int y0 = Mth.floor(this.mob.getBoundingBox().minY + 0.1);
      int score = 0;

      for (double off : offsets) {
         double px = this.mob.getX() + fx * probeForward + rx * off;
         double pz = this.mob.getZ() + fz * probeForward + rz * off;

         for (int dy = 0; dy <= 2; dy++) {
            this.probePos.set(Mth.floor(px), y0 + dy, Mth.floor(pz));
            BlockState bs = level.getBlockState(this.probePos);
            if (this.blocksMovement(level, this.probePos, bs)) {
               score -= 3;
            } else {
               score++;
            }
         }
      }

      return score;
   }

   private boolean headingBlocked(float yawDeg) {
      return this.scoreHeading(yawDeg) < 0;
   }

   private boolean blocksMovement(Level level, BlockPos pos, BlockState bs) {
      if (bs.isAir()) {
         return false;
      } else {
         return !bs.getFluidState().isEmpty() ? false : !bs.getCollisionShape(level, pos).isEmpty();
      }
   }

   private float computeDrive(float yawErr) {
      if (yawErr <= 25.0F) {
         return 1.0F;
      } else if (yawErr >= 75.0F) {
         return 0.18F;
      } else {
         float t = (yawErr - 25.0F) / 50.0F;
         return 1.0F - 0.82F * t;
      }
   }

   private float getDesiredYawTo(LivingEntity target) {
      double dx = target.getX() - this.mob.getX();
      double dz = target.getZ() - this.mob.getZ();
      return dx * dx + dz * dz < 1.0E-6 ? this.mob.getYRot() : (float)(Mth.atan2(dz, dx) * (180.0 / Math.PI)) - 90.0F;
   }

   private void applyYaw(float yaw) {
      this.mob.setYRot(yaw);
      this.mob.setYHeadRot(yaw);
      this.mob.yBodyRot = yaw;
      this.mob.yBodyRotO = yaw;
   }
}

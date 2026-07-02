package net.mcreator.thedulling;

import java.util.EnumSet;
import net.mcreator.thedulling.entity.ShatteredConstructEntity;
import net.mcreator.thedulling.event.IceSpikeScheduler;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.Goal.Flag;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

public class ShatteredConstructIceSpikeAttackGoal extends Goal {
   private static final double ATTACK_RANGE_SQR = 36.0;
   private static final int ATTACK_ANIM_TICKS_TOTAL = 40;
   private static final int STRIKE_FRAME = 30;
   private static final int MIN_AIM_TICKS = 8;
   private static final int MAX_AIM_TICKS = 20;
   private static final int POST_ATTACK_COOLDOWN_MIN = 10;
   private static final int POST_ATTACK_COOLDOWN_RANDOM = 8;
   private static final float AIM_TURN_SPEED_DEGREES = 18.0F;
   private static final float FACING_TOLERANCE_DEGREES = 12.0F;
   private final ShatteredConstructEntity mob;
   private final double speedModifier;
   private int attackCooldown;
   private int attackAnimTicks;
   private int aimTicks;
   private boolean strikeDone;
   private double lastTargetY;
   private double lockedDirX = 0.0;
   private double lockedDirZ = 1.0;
   private double lockedSearchStartY = 0.0;
   private float lockedYRot = 0.0F;
   private float lockedXRot = 0.0F;
   private float lockedYHeadRot = 0.0F;
   private float lockedYBodyRot = 0.0F;

   public ShatteredConstructIceSpikeAttackGoal(ShatteredConstructEntity mob, double speedModifier) {
      this.mob = mob;
      this.speedModifier = speedModifier;
      this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
   }

   public boolean canUse() {
      LivingEntity target = this.mob.getTarget();
      return target != null && target.isAlive();
   }

   public boolean canContinueToUse() {
      LivingEntity target = this.mob.getTarget();
      return target != null && target.isAlive();
   }

   public boolean requiresUpdateEveryTick() {
      return true;
   }

   public void stop() {
      this.mob.getNavigation().stop();
      this.attackAnimTicks = 0;
      this.attackCooldown = 0;
      this.aimTicks = 0;
      this.strikeDone = false;
   }

   public void tick() {
      LivingEntity target = this.mob.getTarget();
      if (target != null && target.isAlive()) {
         if (this.attackAnimTicks > 0) {
            this.tickAttackAnimation();
         } else {
            if (this.attackCooldown > 0) {
               this.attackCooldown--;
            }

            double distanceSqr = this.mob.distanceToSqr(target);
            if (distanceSqr > 36.0) {
               this.aimTicks = 0;
               this.mob.getLookControl().setLookAt(target, 30.0F, 30.0F);
               this.mob.getNavigation().moveTo(target, this.speedModifier);
            } else {
               this.mob.getNavigation().stop();
               this.freezeHorizontalMovement();
               this.lastTargetY = target.getBoundingBox().minY;
               this.turnTowardTarget(target);
               if (this.attackCooldown > 0) {
                  this.aimTicks = 0;
               } else {
                  this.aimTicks++;
                  boolean hasAimedLongEnough = this.aimTicks >= 8;
                  boolean facingTarget = this.isFacingTarget(target);
                  boolean timedOut = this.aimTicks >= 20;
                  if (hasAimedLongEnough && facingTarget || timedOut) {
                     this.startAttack();
                  }
               }
            }
         }
      }
   }

   private void startAttack() {
      this.lockCurrentFacingForAttack();
      this.attackAnimTicks = 40;
      this.aimTicks = 0;
      this.strikeDone = false;
      this.mob.swing(InteractionHand.MAIN_HAND, true);
   }

   private void tickAttackAnimation() {
      this.mob.getNavigation().stop();
      this.freezeHorizontalMovement();
      this.freezeRotation();
      int animProgress = 41 - this.attackAnimTicks;
      if (!this.strikeDone && animProgress >= 30) {
         this.strikeDone = true;
         this.fireSpikeRow();
      }

      this.attackAnimTicks--;
      if (this.attackAnimTicks <= 0) {
         this.attackAnimTicks = 0;
         this.strikeDone = false;
         this.attackCooldown = 10 + this.mob.getRandom().nextInt(9);
      }
   }

   private void turnTowardTarget(LivingEntity target) {
      double dx = target.getX() - this.mob.getX();
      double dz = target.getZ() - this.mob.getZ();
      if (!(dx * dx + dz * dz < 1.0E-6)) {
         float desiredYaw = yawFromDirection(dx, dz);
         float newYaw = Mth.approachDegrees(this.mob.yHeadRot, desiredYaw, 18.0F);
         this.mob.setYRot(newYaw);
         this.mob.yHeadRot = newYaw;
         this.mob.yBodyRot = newYaw;
         this.mob.setXRot(0.0F);
      }
   }

   private boolean isFacingTarget(LivingEntity target) {
      double dx = target.getX() - this.mob.getX();
      double dz = target.getZ() - this.mob.getZ();
      if (dx * dx + dz * dz < 1.0E-6) {
         return true;
      } else {
         float desiredYaw = yawFromDirection(dx, dz);
         float diff = Math.abs(Mth.wrapDegrees(this.mob.yHeadRot - desiredYaw));
         return diff <= 12.0F;
      }
   }

   private static float yawFromDirection(double dx, double dz) {
      return (float)(Mth.atan2(-dx, dz) * (180.0 / Math.PI));
   }

   private void lockCurrentFacingForAttack() {
      float visibleYaw = this.mob.yHeadRot;
      this.lockedYRot = visibleYaw;
      this.lockedXRot = this.mob.getXRot();
      this.lockedYHeadRot = visibleYaw;
      this.lockedYBodyRot = visibleYaw;
      double yawRad = (double)visibleYaw * (Math.PI / 180.0);
      this.lockedDirX = -Math.sin(yawRad);
      this.lockedDirZ = Math.cos(yawRad);
      double len = Math.sqrt(this.lockedDirX * this.lockedDirX + this.lockedDirZ * this.lockedDirZ);
      if (len < 1.0E-4) {
         this.lockedDirX = 0.0;
         this.lockedDirZ = 1.0;
         len = 1.0;
      }

      this.lockedDirX /= len;
      this.lockedDirZ /= len;
      this.lockedSearchStartY = Math.max(this.mob.getBoundingBox().maxY + 2.0, this.lastTargetY + 2.0);
   }

   private void freezeRotation() {
      this.mob.setYRot(this.lockedYRot);
      this.mob.setXRot(this.lockedXRot);
      this.mob.yHeadRot = this.lockedYHeadRot;
      this.mob.yBodyRot = this.lockedYBodyRot;
   }

   private void freezeHorizontalMovement() {
      Vec3 motion = this.mob.getDeltaMovement();
      this.mob.setDeltaMovement(0.0, motion.y, 0.0);
      this.mob.setSprinting(false);
   }

   private void fireSpikeRow() {
      if (this.mob.level() instanceof ServerLevel level) {
         level.playSound(null, this.mob.getX(), this.mob.getY(), this.mob.getZ(), SoundEvents.GENERIC_EXPLODE, SoundSource.HOSTILE, 1.0F, 1.8F);
         level.sendParticles(ParticleTypes.EXPLOSION, this.mob.getX(), this.mob.getY(0.6), this.mob.getZ(), 8, 0.35, 0.3, 0.35, 0.02);
         double var20 = this.lockedDirX;
         double dirZ = this.lockedDirZ;
         double len = Math.sqrt(var20 * var20 + dirZ * dirZ);
         if (!(len < 1.0E-4)) {
            var20 /= len;
            dirZ /= len;
            double searchStartY = this.lockedSearchStartY;

            for (int i = 0; i < 8; i++) {
               double dist = (double)i + 1.0;
               double spikeX = this.mob.getX() + var20 * dist;
               double spikeZ = this.mob.getZ() + dirZ * dist;
               Integer groundY = findGroundYBelow(level, spikeX, spikeZ, searchStartY);
               if (groundY != null) {
                  BlockPos supportPos = BlockPos.containing(spikeX, (double)groundY.intValue(), spikeZ);
                  BlockState supportState = level.getBlockState(supportPos);
                  if (!supportState.isAir() && supportState.isCollisionShapeFullBlock(level, supportPos)) {
                     IceSpikeScheduler.queue(level, spikeX, groundY, spikeZ, this.mob, i * 5, false);
                  }
               }
            }
         }
      }
   }

   private static Integer findGroundYBelow(ServerLevel level, double x, double z, double startY) {
      int bx = Mth.floor(x);
      int bz = Mth.floor(z);
      int yStart = Mth.floor(startY);
      int minY = level.getMinBuildHeight();

      for (int y = yStart; y >= minY; y--) {
         BlockPos pos = new BlockPos(bx, y, bz);
         if (!level.hasChunkAt(pos)) {
            return null;
         }

         BlockState state = level.getBlockState(pos);
         if (!state.isAir() && state.isCollisionShapeFullBlock(level, pos)) {
            return y;
         }
      }

      return null;
   }
}

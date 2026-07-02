package net.mcreator.thedulling;

import java.util.EnumSet;
import net.mcreator.thedulling.entity.FriendlyShatteredConstructEntity;
import net.mcreator.thedulling.event.IceSpikeScheduler;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.Goal.Flag;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

public class FriendlyShatteredConstructIceSpikeAttackGoal extends Goal {
   private final FriendlyShatteredConstructEntity mob;
   private final double speedModifier;
   private int attackCooldown;
   private int attackAnimTicks;
   private boolean strikeDone;
   private double lastTargetX;
   private double lastTargetY;
   private double lastTargetZ;

   public FriendlyShatteredConstructIceSpikeAttackGoal(FriendlyShatteredConstructEntity mob, double speedModifier) {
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
      this.strikeDone = false;
   }

   public void tick() {
      LivingEntity target = this.mob.getTarget();
      if (target != null) {
         this.lastTargetX = target.getX();
         this.lastTargetY = target.getBoundingBox().minY;
         this.lastTargetZ = target.getZ();
         this.mob.getLookControl().setLookAt(target, 30.0F, 30.0F);
         if (this.attackCooldown > 0) {
            this.attackCooldown--;
         }

         if (this.attackAnimTicks > 0) {
            this.tickAttackAnimation();
         } else {
            double distanceSqr = this.mob.distanceToSqr(target);
            if (distanceSqr > 36.0) {
               this.mob.getNavigation().moveTo(target, this.speedModifier);
            } else {
               this.mob.getNavigation().stop();
               this.freezeHorizontalMovement();
               if (this.attackCooldown <= 0) {
                  this.startAttack();
               }
            }
         }
      }
   }

   private void startAttack() {
      this.attackAnimTicks = 40;
      this.attackCooldown = 35 + this.mob.getRandom().nextInt(11);
      this.strikeDone = false;
      this.mob.swing(InteractionHand.MAIN_HAND, true);
   }

   private void tickAttackAnimation() {
      this.mob.getNavigation().stop();
      this.freezeHorizontalMovement();
      int animProgress = 41 - this.attackAnimTicks;
      if (!this.strikeDone && animProgress >= 30) {
         this.strikeDone = true;
         this.fireSpikeRow();
      }

      this.attackAnimTicks--;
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
         double var25 = this.lastTargetX - this.mob.getX();
         double dz = this.lastTargetZ - this.mob.getZ();
         double len = Math.sqrt(var25 * var25 + dz * dz);
         if (len < 1.0E-4) {
            Vec3 look = this.mob.getLookAngle();
            var25 = look.x;
            dz = look.z;
            len = Math.sqrt(var25 * var25 + dz * dz);
            if (len < 1.0E-4) {
               return;
            }
         }

         double dirX = var25 / len;
         double dirZ = dz / len;
         double searchStartY = Math.max(this.mob.getBoundingBox().maxY + 2.0, this.lastTargetY + 2.0);
         Entity spikeOwner = (Entity)(this.mob.getOwner() != null ? this.mob.getOwner() : this.mob);

         for (int i = 0; i < 8; i++) {
            double dist = (double)i + 1.0;
            double spikeX = this.mob.getX() + dirX * dist;
            double spikeZ = this.mob.getZ() + dirZ * dist;
            Integer groundY = findGroundYBelow(level, spikeX, spikeZ, searchStartY);
            if (groundY != null) {
               BlockPos supportPos = BlockPos.containing(spikeX, (double)groundY.intValue(), spikeZ);
               BlockState supportState = level.getBlockState(supportPos);
               if (!supportState.isAir() && supportState.isCollisionShapeFullBlock(level, supportPos)) {
                  IceSpikeScheduler.queue(level, spikeX, groundY, spikeZ, spikeOwner, i * 5, true);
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

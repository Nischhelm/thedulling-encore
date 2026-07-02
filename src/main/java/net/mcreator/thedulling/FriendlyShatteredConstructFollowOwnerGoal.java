package net.mcreator.thedulling;

import java.util.EnumSet;
import net.mcreator.thedulling.entity.FriendlyShatteredConstructEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.Goal.Flag;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

public class FriendlyShatteredConstructFollowOwnerGoal extends Goal {
   private final FriendlyShatteredConstructEntity mob;
   private final double speedModifier;
   private final float startDistance;
   private final float stopDistance;
   private int timeToRecalcPath;

   public FriendlyShatteredConstructFollowOwnerGoal(FriendlyShatteredConstructEntity mob, double speedModifier, float startDistance, float stopDistance) {
      this.mob = mob;
      this.speedModifier = speedModifier;
      this.startDistance = startDistance;
      this.stopDistance = stopDistance;
      this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
   }

   public boolean canUse() {
      if (this.mob.isOrderedToStay()) {
         return false;
      } else {
         LivingEntity owner = this.mob.getOwnerLiving();
         if (owner == null || !owner.isAlive()) {
            return false;
         } else {
            return this.mob.getTarget() != null ? false : this.mob.distanceToSqr(owner) > (double)(this.startDistance * this.startDistance);
         }
      }
   }

   public boolean canContinueToUse() {
      if (this.mob.isOrderedToStay()) {
         return false;
      } else {
         LivingEntity owner = this.mob.getOwnerLiving();
         if (owner == null || !owner.isAlive()) {
            return false;
         } else {
            return this.mob.getTarget() != null ? false : this.mob.distanceToSqr(owner) > (double)(this.stopDistance * this.stopDistance);
         }
      }
   }

   public boolean requiresUpdateEveryTick() {
      return true;
   }

   public void start() {
      this.timeToRecalcPath = 0;
   }

   public void stop() {
      this.mob.getNavigation().stop();
   }

   public void tick() {
      LivingEntity owner = this.mob.getOwnerLiving();
      if (owner != null) {
         this.mob.getLookControl().setLookAt(owner, 20.0F, 20.0F);
         if (--this.timeToRecalcPath <= 0) {
            this.timeToRecalcPath = 10;
            double distSqr = this.mob.distanceToSqr(owner);
            if (distSqr >= 196.0) {
               this.tryTeleportNearOwner(owner);
            } else {
               this.mob.getNavigation().moveTo(owner, this.speedModifier);
            }
         }
      }
   }

   private void tryTeleportNearOwner(LivingEntity owner) {
      BlockPos ownerPos = owner.blockPosition();

      for (int y = -1; y <= 1; y++) {
         for (int x = -2; x <= 2; x++) {
            for (int z = -2; z <= 2; z++) {
               if (Math.abs(x) >= 2 || Math.abs(z) >= 2) {
                  BlockPos pos = ownerPos.offset(x, y, z);
                  if (this.canTeleportTo(pos)) {
                     this.mob.moveTo((double)pos.getX() + 0.5, (double)pos.getY(), (double)pos.getZ() + 0.5, this.mob.getYRot(), this.mob.getXRot());
                     this.mob.getNavigation().stop();
                     return;
                  }
               }
            }
         }
      }
   }

   private boolean canTeleportTo(BlockPos pos) {
      BlockPos below = pos.below();
      BlockState belowState = this.mob.level().getBlockState(below);
      boolean validSupport = belowState.isCollisionShapeFullBlock(this.mob.level(), below)
         || belowState.getFluidState().is(FluidTags.WATER)
         || belowState.getFluidState().is(FluidTags.LAVA);
      if (!validSupport) {
         return false;
      } else {
         AABB box = this.mob.getDimensions(this.mob.getPose()).makeBoundingBox((double)pos.getX() + 0.5, (double)pos.getY(), (double)pos.getZ() + 0.5);
         return this.mob.level().noCollision(this.mob, box);
      }
   }
}

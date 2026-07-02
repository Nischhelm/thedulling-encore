package net.mcreator.thedulling;

import java.util.EnumSet;
import net.mcreator.thedulling.entity.VillageEaterEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.Goal.Flag;
import net.minecraft.world.entity.projectile.EvokerFangs;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.VoxelShape;

public class VillageEaterFangGoal extends Goal {
   private final VillageEaterEntity mob;
   private int cooldownTicks;
   private int castWarmupTicks;
   private boolean castDone;

   public VillageEaterFangGoal(VillageEaterEntity mob) {
      this.mob = mob;
      this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
      this.cooldownTicks = 50 + mob.getRandom().nextInt(21);
   }

   public boolean canUse() {
      LivingEntity target = this.mob.getTarget();
      if (target == null || !target.isAlive()) {
         return false;
      } else if (this.cooldownTicks > 0) {
         this.cooldownTicks--;
         return false;
      } else {
         return true;
      }
   }

   public boolean canContinueToUse() {
      LivingEntity target = this.mob.getTarget();
      return target != null && target.isAlive() && this.castWarmupTicks > 0;
   }

   public void start() {
      this.castWarmupTicks = 12;
      this.castDone = false;
      this.mob.getNavigation().stop();
   }

   public void stop() {
      this.castWarmupTicks = 0;
      this.castDone = false;
      this.cooldownTicks = 50 + this.mob.getRandom().nextInt(21);
   }

   public boolean requiresUpdateEveryTick() {
      return true;
   }

   public void tick() {
      LivingEntity target = this.mob.getTarget();
      if (target != null) {
         this.mob.getNavigation().stop();
         this.mob.getLookControl().setLookAt(target, 30.0F, 30.0F);
         this.castWarmupTicks--;
         if (!this.castDone && this.castWarmupTicks <= 0) {
            this.castDone = true;
            if (this.mob.getRandom().nextBoolean()) {
               this.castFangLine(target);
            } else {
               this.castFangRing();
            }
         }
      }
   }

   private void castFangLine(LivingEntity target) {
      double minY = Math.min(target.getY(), this.mob.getY());
      double maxY = Math.max(target.getY(), this.mob.getY()) + 1.0;
      float angle = (float)Mth.atan2(target.getZ() - this.mob.getZ(), target.getX() - this.mob.getX());

      for (int i = 0; i < 16; i++) {
         double distance = 1.25 * (double)(i + 1);
         int warmup = i * 2;
         double x = this.mob.getX() + (double)Mth.cos(angle) * distance;
         double z = this.mob.getZ() + (double)Mth.sin(angle) * distance;
         this.spawnFang(x, z, minY, maxY, angle, warmup);
      }
   }

   private void castFangRing() {
      double minY = this.mob.getY();
      double maxY = this.mob.getY() + 1.0;
      float baseAngle = (float)Mth.atan2(this.mob.getTarget().getZ() - this.mob.getZ(), this.mob.getTarget().getX() - this.mob.getX());

      for (int i = 0; i < 5; i++) {
         float angle = baseAngle + (float)i * (float) (Math.PI * 2.0 / 5.0);
         double x = this.mob.getX() + (double)Mth.cos(angle) * 1.5;
         double z = this.mob.getZ() + (double)Mth.sin(angle) * 1.5;
         this.spawnFang(x, z, minY, maxY, angle, 0);
      }

      for (int i = 0; i < 8; i++) {
         float angle = baseAngle + (float)i * (float) (Math.PI / 4) + (float) (Math.PI / 5);
         double x = this.mob.getX() + (double)Mth.cos(angle) * 2.5;
         double z = this.mob.getZ() + (double)Mth.sin(angle) * 2.5;
         this.spawnFang(x, z, minY, maxY, angle, 3);
      }
   }

   private void spawnFang(double x, double z, double minY, double maxY, float angle, int warmup) {
      Level level = this.mob.level();
      BlockPos pos = BlockPos.containing(x, maxY, z);
      boolean foundGround = false;
      double yOffset = 0.0;

      while (pos.getY() >= Mth.floor(minY) - 1) {
         BlockPos below = pos.below();
         BlockState belowState = level.getBlockState(below);
         if (belowState.isFaceSturdy(level, below, Direction.UP)) {
            if (!level.isEmptyBlock(pos)) {
               BlockState stateAtPos = level.getBlockState(pos);
               VoxelShape shape = stateAtPos.getCollisionShape(level, pos);
               if (!shape.isEmpty()) {
                  yOffset = shape.max(Axis.Y);
               }
            }

            foundGround = true;
            break;
         }

         pos = below;
      }

      if (foundGround && !level.isClientSide) {
         level.addFreshEntity(new EvokerFangs(level, x, (double)pos.getY() + yOffset, z, angle, warmup, this.mob));
      }
   }
}

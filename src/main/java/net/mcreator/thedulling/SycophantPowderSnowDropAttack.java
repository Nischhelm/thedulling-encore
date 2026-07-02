package net.mcreator.thedulling;

import net.mcreator.thedulling.entity.SycophantEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

public class SycophantPowderSnowDropAttack implements ISycophantAttack {
   private int castTicks;
   private BlockPos targetSnap;
   private BlockPos basePos;

   @Override
   public void start(SycophantEntity mob, LivingEntity target) {
      this.castTicks = 40;
      this.targetSnap = target.blockPosition();
      int y = this.targetSnap.getY() + 8;
      y = Math.max(mob.level().getMinBuildHeight() + 2, Math.min(y, mob.level().getMaxBuildHeight() - 5));
      this.basePos = new BlockPos(this.targetSnap.getX(), y, this.targetSnap.getZ());
      SycophantCastingSystem.setCasting(mob, true);
   }

   @Override
   public boolean tick(SycophantEntity mob) {
      if (mob.level().isClientSide) {
         return false;
      } else if (mob.level() instanceof ServerLevel level) {
         if ((this.castTicks & 1) == 0) {
            this.spawnEndRodSquare(level);
         }

         this.castTicks--;
         if (this.castTicks <= 0) {
            this.placeAndDropPowderSnow(level);
            SycophantCastingSystem.setCasting(mob, false);
            return true;
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   @Override
   public void finish(SycophantEntity mob) {
      SycophantCastingSystem.setCasting(mob, false);
   }

   private void spawnEndRodSquare(ServerLevel level) {
      for (int dx = -2; dx <= 2; dx++) {
         for (int dz = -2; dz <= 2; dz++) {
            double x = (double)this.basePos.getX() + 0.5 + (double)dx;
            double y = (double)this.basePos.getY() + 0.5;
            double z = (double)this.basePos.getZ() + 0.5 + (double)dz;
            level.sendParticles(ParticleTypes.END_ROD, x, y, z, 1, 0.0, 0.0, 0.0, 0.0);
         }
      }
   }

   private void placeAndDropPowderSnow(ServerLevel level) {
      BlockState snow = Blocks.POWDER_SNOW.defaultBlockState();

      for (int dx = -2; dx <= 2; dx++) {
         for (int dz = -2; dz <= 2; dz++) {
            for (int dy = 0; dy < 3; dy++) {
               BlockPos p = this.basePos.offset(dx, dy, dz);
               if (level.isEmptyBlock(p)) {
                  level.setBlock(p, snow, 3);
               }
            }
         }
      }

      for (int dx = -2; dx <= 2; dx++) {
         for (int dz = -2; dz <= 2; dz++) {
            for (int dyx = 0; dyx < 3; dyx++) {
               BlockPos p = this.basePos.offset(dx, dyx, dz);
               BlockState state = level.getBlockState(p);
               if (state.is(Blocks.POWDER_SNOW)) {
                  FallingBlockEntity falling = FallingBlockEntity.fall(level, p, state);
                  falling.dropItem = false;
               }
            }
         }
      }
   }
}

package net.mcreator.thedulling;

import net.mcreator.thedulling.entity.ColossusEntity;
import net.mcreator.thedulling.world.DarkEnergyAttackManager;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public class SpecialFireGrid implements IColossusSpecial {
   private boolean aborted = false;
   private boolean spawned = false;
   private int ticks = 0;
   private double teleX;
   private double teleY;
   private double teleZ;
   private BlockPos telePos;

   @Override
   public int id() {
      return 3;
   }

   @Override
   public int durationTicks(ColossusEntity col) {
      return 20;
   }

   @Override
   public void start(ColossusEntity col, LivingEntity target) {
      this.aborted = false;
      this.spawned = false;
      this.ticks = 0;
      this.telePos = null;
      if (target == null) {
         this.aborted = true;
      } else {
         Level lvl = col.level();
         BlockPos tpos = target.blockPosition();

         for (int i = 1; i <= 4; i++) {
            if (!lvl.getBlockState(tpos.above(i)).isAir()) {
               this.aborted = true;
               return;
            }
         }

         col.disableIdleGoals();
         col.hardStop();
         this.telePos = tpos.above(4);
         this.teleX = (double)this.telePos.getX() + 0.5;
         this.teleY = (double)this.telePos.getY() + 0.5;
         this.teleZ = (double)this.telePos.getZ() + 0.5;
      }
   }

   @Override
   public boolean tick(ColossusEntity col) {
      if (this.aborted) {
         return true;
      } else {
         col.hardStop();
         this.ticks++;
         if (!col.level().isClientSide && col.level() instanceof ServerLevel sl && this.telePos != null) {
            sl.sendParticles(ParticleTypes.END_ROD, this.teleX, this.teleY, this.teleZ, 2, 0.12, 0.25, 0.12, 0.02);
            if (this.ticks >= 20 && !this.spawned) {
               this.spawned = true;
               LivingEntity currentTarget = col.getTarget();
               if (currentTarget != null && currentTarget.isAlive() && !currentTarget.isRemoved()) {
                  DarkEnergyAttackManager.start(
                     sl,
                     new Vec3(this.teleX, this.teleY, this.teleZ),
                     new DarkEnergyAttackManager.Settings()
                        .owner(col)
                        .targetController(DarkEnergyAttackManager.trackEntity(currentTarget))
                        .sphereRadius(1.5)
                        .introTicks(10)
                        .firingTicks(15)
                        .outroTicks(10)
                        .projectileCount(3)
                        .projectileIntervalTicks(5)
                        .projectileSpeed(0.5)
                  );
               }
            }
         }

         return this.ticks >= 20;
      }
   }

   @Override
   public void finish(ColossusEntity col) {
      col.enableIdleGoals();
   }
}

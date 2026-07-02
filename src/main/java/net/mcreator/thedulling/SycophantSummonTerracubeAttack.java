package net.mcreator.thedulling;

import net.mcreator.thedulling.entity.SycophantEntity;
import net.mcreator.thedulling.init.ThedullingModEntities;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;

public class SycophantSummonTerracubeAttack implements ISycophantAttack {
   private int castTicks;
   private boolean finished;

   @Override
   public void start(SycophantEntity mob, LivingEntity target) {
      this.castTicks = 60;
      this.finished = false;
      SycophantCastingSystem.setCasting(mob, true);
   }

   @Override
   public boolean tick(SycophantEntity mob) {
      if (this.finished) {
         return true;
      } else if (this.castTicks > 0) {
         this.castTicks--;
         return false;
      } else {
         SycophantCastingSystem.setCasting(mob, false);
         if (!mob.level().isClientSide && mob.level() instanceof ServerLevel level) {
            Entity e = ((EntityType)ThedullingModEntities.PROBE.get()).create(level);
            if (e != null) {
               e.moveTo(mob.getX(), mob.getY(), mob.getZ(), mob.getYRot(), mob.getXRot());
               level.addFreshEntity(e);
               if (e instanceof Mob m) {
                  m.finalizeSpawn(level, level.getCurrentDifficultyAt(e.blockPosition()), MobSpawnType.MOB_SUMMONED, null, null);
               }
            }
         }

         this.finished = true;
         return true;
      }
   }

   @Override
   public void finish(SycophantEntity mob) {
      SycophantCastingSystem.setCasting(mob, false);
   }
}

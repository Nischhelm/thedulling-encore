package net.mcreator.thedulling.procedures;

import net.mcreator.thedulling.ThedullingMod;
import net.mcreator.thedulling.init.ThedullingModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.LevelAccessor;

public class ShamblerOnInitialEntitySpawnProcedure {
   public static void execute(LevelAccessor world, double x, double y, double z, Entity entity) {
      if (entity != null) {
         ThedullingMod.queueServerWork(
            5000,
            () -> {
               if (entity.isAlive()) {
                  if (Math.random() >= 0.5) {
                     if (entity instanceof LivingEntity _entity) {
                        _entity.setHealth(0.0F);
                     }

                     if (world instanceof ServerLevel _level) {
                        Entity entityToSpawn = ((EntityType)ThedullingModEntities.WATCHFUL_SHAMBLER.get())
                           .spawn(_level, BlockPos.containing(x, y, z), MobSpawnType.MOB_SUMMONED);
                        if (entityToSpawn != null) {
                           entityToSpawn.setYRot(world.getRandom().nextFloat() * 360.0F);
                        }
                     }
                  } else {
                     if (entity instanceof LivingEntity _entity) {
                        _entity.setHealth(0.0F);
                     }

                     if (world instanceof ServerLevel _levelx) {
                        Entity entityToSpawn = ((EntityType)ThedullingModEntities.WATCHFUL_SHAMBLER.get())
                           .spawn(_levelx, BlockPos.containing(x, y, z), MobSpawnType.MOB_SUMMONED);
                        if (entityToSpawn != null) {
                           entityToSpawn.setYRot(world.getRandom().nextFloat() * 360.0F);
                        }
                     }
                  }
               }
            }
         );
      }
   }
}

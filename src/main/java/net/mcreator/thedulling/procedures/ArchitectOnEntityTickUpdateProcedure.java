package net.mcreator.thedulling.procedures;

import net.mcreator.thedulling.init.ThedullingModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.LevelAccessor;

public class ArchitectOnEntityTickUpdateProcedure {
   public static void execute(LevelAccessor world, double x, double y, double z) {
      if (Math.random() > 0.9 && Math.random() > 0.9 && Math.random() > 0.9) {
         if (world instanceof ServerLevel _level) {
            Entity entityToSpawn = ((EntityType)ThedullingModEntities.SHAMBLER.get())
               .spawn(_level, BlockPos.containing(x + Math.random(), y, z), MobSpawnType.MOB_SUMMONED);
            if (entityToSpawn != null) {
               entityToSpawn.setYRot(world.getRandom().nextFloat() * 360.0F);
            }
         }

         if (world instanceof ServerLevel _levelx) {
            Entity entityToSpawn = ((EntityType)ThedullingModEntities.DULLHOVER.get())
               .spawn(_levelx, BlockPos.containing(x + Math.random(), y, z), MobSpawnType.MOB_SUMMONED);
            if (entityToSpawn != null) {
               entityToSpawn.setYRot(world.getRandom().nextFloat() * 360.0F);
            }
         }
      }
   }
}

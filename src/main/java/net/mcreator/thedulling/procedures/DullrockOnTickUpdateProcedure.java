package net.mcreator.thedulling.procedures;

import net.mcreator.thedulling.init.ThedullingModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.LevelAccessor;

public class DullrockOnTickUpdateProcedure {
   public static void execute(LevelAccessor world, double x, double y, double z) {
      if (Math.random() > 0.9) {
         if (Math.random() > 0.9
            && Math.random() > 0.9
            && Math.random() >= 0.85
            && (!world.getBlockState(BlockPos.containing(x, y + 1.0, z)).canOcclude() || !world.getBlockState(BlockPos.containing(x, y + 2.0, z)).canOcclude())
            && world instanceof ServerLevel _level) {
            Entity entityToSpawn = ((EntityType)ThedullingModEntities.SHAMBLING.get())
               .spawn(_level, BlockPos.containing(x, y + 1.0, z), MobSpawnType.MOB_SUMMONED);
            if (entityToSpawn != null) {
               entityToSpawn.setYRot(world.getRandom().nextFloat() * 360.0F);
            }
         }

         if (Math.random() > 0.9
            && Math.random() > 0.9
            && Math.random() >= 0.85
            && (!world.getBlockState(BlockPos.containing(x, y + 1.0, z)).canOcclude() || !world.getBlockState(BlockPos.containing(x, y + 2.0, z)).canOcclude())
            && world instanceof ServerLevel _levelx) {
            Entity entityToSpawn = ((EntityType)ThedullingModEntities.DULLHOVER.get())
               .spawn(_levelx, BlockPos.containing(x, y + 1.0, z), MobSpawnType.MOB_SUMMONED);
            if (entityToSpawn != null) {
               entityToSpawn.setYRot(world.getRandom().nextFloat() * 360.0F);
            }
         }

         if (Math.random() > 0.9
            && Math.random() > 0.9
            && Math.random() > 0.9
            && Math.random() >= 0.85
            && (!world.getBlockState(BlockPos.containing(x, y + 1.0, z)).canOcclude() || !world.getBlockState(BlockPos.containing(x, y + 2.0, z)).canOcclude())
            && world instanceof ServerLevel _levelxx) {
            Entity entityToSpawn = ((EntityType)ThedullingModEntities.SHAMBLER.get())
               .spawn(_levelxx, BlockPos.containing(x, y + 1.0, z), MobSpawnType.MOB_SUMMONED);
            if (entityToSpawn != null) {
               entityToSpawn.setYRot(world.getRandom().nextFloat() * 360.0F);
            }
         }

         if (Math.random() > 0.9
            && Math.random() > 0.9
            && Math.random() > 0.9
            && Math.random() >= 0.85
            && (!world.getBlockState(BlockPos.containing(x, y + 1.0, z)).canOcclude() || !world.getBlockState(BlockPos.containing(x, y + 2.0, z)).canOcclude())
            && world instanceof ServerLevel _levelxxx) {
            Entity entityToSpawn = ((EntityType)ThedullingModEntities.APOSTLE.get())
               .spawn(_levelxxx, BlockPos.containing(x, y + 1.0, z), MobSpawnType.MOB_SUMMONED);
            if (entityToSpawn != null) {
               entityToSpawn.setYRot(world.getRandom().nextFloat() * 360.0F);
            }
         }

         if (Math.random() > 0.9
            && Math.random() > 0.9
            && Math.random() > 0.9
            && Math.random() >= 0.85
            && (!world.getBlockState(BlockPos.containing(x, y + 1.0, z)).canOcclude() || !world.getBlockState(BlockPos.containing(x, y + 2.0, z)).canOcclude())
            && world instanceof ServerLevel _levelxxxx) {
            Entity entityToSpawn = ((EntityType)ThedullingModEntities.RUNNER.get())
               .spawn(_levelxxxx, BlockPos.containing(x, y + 1.0, z), MobSpawnType.MOB_SUMMONED);
            if (entityToSpawn != null) {
               entityToSpawn.setYRot(world.getRandom().nextFloat() * 360.0F);
            }
         }
      }
   }
}

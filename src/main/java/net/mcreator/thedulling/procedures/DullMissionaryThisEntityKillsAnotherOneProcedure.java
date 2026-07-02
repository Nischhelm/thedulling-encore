package net.mcreator.thedulling.procedures;

import net.mcreator.thedulling.init.ThedullingModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;

public class DullMissionaryThisEntityKillsAnotherOneProcedure {
   public static void execute(LevelAccessor world, double x, double y, double z, Entity sourceentity) {
      if (sourceentity != null) {
         if (sourceentity instanceof LivingEntity _entity && !_entity.level().isClientSide()) {
            _entity.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 200, 1, false, true));
         }

         world.setBlock(BlockPos.containing(x, y - 1.0, z), ((Block)ThedullingModBlocks.DULLSTONE.get()).defaultBlockState(), 3);
         world.setBlock(BlockPos.containing(x - 1.0, y - 1.0, z), ((Block)ThedullingModBlocks.DULLSTONE.get()).defaultBlockState(), 3);
         world.setBlock(BlockPos.containing(x + 1.0, y - 1.0, z), ((Block)ThedullingModBlocks.DULLSTONE.get()).defaultBlockState(), 3);
         world.setBlock(BlockPos.containing(x, y - 1.0, z + 1.0), ((Block)ThedullingModBlocks.DULLSTONE.get()).defaultBlockState(), 3);
         world.setBlock(BlockPos.containing(x, y - 1.0, z - 1.0), ((Block)ThedullingModBlocks.DULLSTONE.get()).defaultBlockState(), 3);
      }
   }
}

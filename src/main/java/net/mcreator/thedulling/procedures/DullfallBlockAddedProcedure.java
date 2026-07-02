package net.mcreator.thedulling.procedures;

import net.mcreator.thedulling.ThedullingMod;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelAccessor;

public class DullfallBlockAddedProcedure {
   public static void execute(LevelAccessor world, double x, double y, double z) {
      ThedullingMod.queueServerWork(60, () -> world.destroyBlock(BlockPos.containing(x, y, z), false));
   }
}

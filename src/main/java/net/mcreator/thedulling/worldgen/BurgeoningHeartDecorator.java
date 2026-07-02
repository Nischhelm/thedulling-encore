package net.mcreator.thedulling.worldgen;

import com.mojang.serialization.Codec;
import net.mcreator.thedulling.ThedullingTreeDecoratorTypes;
import net.mcreator.thedulling.init.ThedullingModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.levelgen.feature.treedecorators.TreeDecorator;
import net.minecraft.world.level.levelgen.feature.treedecorators.TreeDecoratorType;
import net.minecraft.world.level.levelgen.feature.treedecorators.TreeDecorator.Context;

public class BurgeoningHeartDecorator extends TreeDecorator {
   public static final BurgeoningHeartDecorator INSTANCE = new BurgeoningHeartDecorator();
   public static final Codec<BurgeoningHeartDecorator> CODEC = Codec.unit(() -> INSTANCE);

   protected TreeDecoratorType<?> type() {
      return ThedullingTreeDecoratorTypes.BURGEONING_HEART;
   }

   public void place(Context context) {
      if (!context.logs().isEmpty()) {
         if (context.random().nextInt(1) == 0) {
            BlockPos target = (BlockPos)context.logs().get(context.random().nextInt(context.logs().size()));
            context.setBlock(target, ((Block)ThedullingModBlocks.BURGEONING_HEART.get()).defaultBlockState());
         }
      }
   }
}

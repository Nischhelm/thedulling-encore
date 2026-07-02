package net.mcreator.thedulling.world.features.treedecorators;

import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.treedecorators.TreeDecoratorType;
import net.minecraft.world.level.levelgen.feature.treedecorators.TrunkVineDecorator;
import net.minecraft.world.level.levelgen.feature.treedecorators.TreeDecorator.Context;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import net.minecraftforge.registries.RegisterEvent;
import net.minecraftforge.registries.ForgeRegistries.Keys;

@EventBusSubscriber(
   bus = Bus.MOD
)
public class LostDullingTrunkDecorator extends TrunkVineDecorator {
   public static Codec<LostDullingTrunkDecorator> CODEC = Codec.unit(LostDullingTrunkDecorator::new);
   public static TreeDecoratorType<?> DECORATOR_TYPE = new TreeDecoratorType(CODEC);

   @SubscribeEvent
   public static void registerTreeDecorator(RegisterEvent event) {
      event.register(Keys.TREE_DECORATOR_TYPES, registerHelper -> registerHelper.register("lost_dulling_tree_trunk_decorator", DECORATOR_TYPE));
   }

   protected TreeDecoratorType<?> type() {
      return DECORATOR_TYPE;
   }

   public void place(Context context) {
      context.logs().forEach(blockpos -> {
         if (context.random().nextInt(3) > 0) {
            BlockPos pos = blockpos.west();
            if (context.isAir(pos)) {
               context.setBlock(pos, oriented(Blocks.AIR.defaultBlockState(), Direction.EAST));
            }
         }

         if (context.random().nextInt(3) > 0) {
            BlockPos pos = blockpos.east();
            if (context.isAir(pos)) {
               context.setBlock(pos, oriented(Blocks.AIR.defaultBlockState(), Direction.WEST));
            }
         }

         if (context.random().nextInt(3) > 0) {
            BlockPos pos = blockpos.north();
            if (context.isAir(pos)) {
               context.setBlock(pos, oriented(Blocks.AIR.defaultBlockState(), Direction.SOUTH));
            }
         }

         if (context.random().nextInt(3) > 0) {
            BlockPos pos = blockpos.south();
            if (context.isAir(pos)) {
               context.setBlock(pos, oriented(Blocks.AIR.defaultBlockState(), Direction.NORTH));
            }
         }
      });
   }

   private static BlockState oriented(BlockState blockstate, Direction direction) {
      return switch (direction) {
         case SOUTH -> blockstate.getBlock().rotate(blockstate, Rotation.CLOCKWISE_180);
         case EAST -> blockstate.getBlock().rotate(blockstate, Rotation.CLOCKWISE_90);
         case WEST -> blockstate.getBlock().rotate(blockstate, Rotation.COUNTERCLOCKWISE_90);
         default -> blockstate;
      };
   }
}

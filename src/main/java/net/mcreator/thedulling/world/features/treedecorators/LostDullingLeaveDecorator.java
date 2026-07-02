package net.mcreator.thedulling.world.features.treedecorators;

import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.treedecorators.LeaveVineDecorator;
import net.minecraft.world.level.levelgen.feature.treedecorators.TreeDecoratorType;
import net.minecraft.world.level.levelgen.feature.treedecorators.TreeDecorator.Context;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import net.minecraftforge.registries.RegisterEvent;
import net.minecraftforge.registries.ForgeRegistries.Keys;

@EventBusSubscriber(
   bus = Bus.MOD
)
public class LostDullingLeaveDecorator extends LeaveVineDecorator {
   public static Codec<LeaveVineDecorator> CODEC = Codec.unit(LostDullingLeaveDecorator::new);
   public static TreeDecoratorType<?> DECORATOR_TYPE = new TreeDecoratorType(CODEC);

   @SubscribeEvent
   public static void registerTreeDecorator(RegisterEvent event) {
      event.register(Keys.TREE_DECORATOR_TYPES, registerHelper -> registerHelper.register("lost_dulling_tree_leave_decorator", DECORATOR_TYPE));
   }

   public LostDullingLeaveDecorator() {
      super(0.25F);
   }

   protected TreeDecoratorType<?> type() {
      return DECORATOR_TYPE;
   }

   public void place(Context context) {
      context.leaves().forEach(blockpos -> {
         if (context.random().nextFloat() < 0.25F) {
            BlockPos pos = blockpos.west();
            if (context.isAir(pos)) {
               addVine(pos, Direction.WEST, context);
            }
         }

         if (context.random().nextFloat() < 0.25F) {
            BlockPos pos = blockpos.east();
            if (context.isAir(pos)) {
               addVine(pos, Direction.EAST, context);
            }
         }

         if (context.random().nextFloat() < 0.25F) {
            BlockPos pos = blockpos.north();
            if (context.isAir(pos)) {
               addVine(pos, Direction.NORTH, context);
            }
         }

         if (context.random().nextFloat() < 0.25F) {
            BlockPos pos = blockpos.south();
            if (context.isAir(pos)) {
               addVine(pos, Direction.SOUTH, context);
            }
         }
      });
   }

   private static void addVine(BlockPos pos, Direction direction, Context context) {
      context.setBlock(pos, Blocks.AIR.defaultBlockState());
      int i = 4;

      for (BlockPos blockpos = pos.below(); context.isAir(blockpos) && i > 0; i--) {
         context.setBlock(blockpos, oriented(Blocks.AIR.defaultBlockState(), direction));
         blockpos = blockpos.below();
      }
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

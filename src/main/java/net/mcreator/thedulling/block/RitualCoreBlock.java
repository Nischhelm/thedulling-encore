package net.mcreator.thedulling.block;

import java.util.List;
import javax.annotation.Nullable;
import net.mcreator.thedulling.ThedullingModBlockEntities;
import net.mcreator.thedulling.block.entity.RitualCoreBlockEntity;
import net.mcreator.thedulling.init.ThedullingModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.StateDefinition.Builder;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.Property;

public class RitualCoreBlock extends Block implements EntityBlock {
   public static final BooleanProperty RITUALREADY = BooleanProperty.create("ritualready");

   public RitualCoreBlock() {
      super(Properties.of().sound(SoundType.LODESTONE).strength(15.0F, 1200.0F).requiresCorrectToolForDrops());
      this.registerDefaultState((BlockState)((BlockState)this.stateDefinition.any()).setValue(RITUALREADY, false));
   }

   protected void createBlockStateDefinition(Builder<Block, BlockState> builder) {
      builder.add(new Property[]{RITUALREADY});
   }

   public int getLightBlock(BlockState state, BlockGetter worldIn, BlockPos pos) {
      return 15;
   }

   public void appendHoverText(ItemStack stack, @Nullable BlockGetter level, List<Component> tooltip, TooltipFlag flag) {
      tooltip.add(Component.literal("Can be used to perform rituals. Must be placed atop a pyramid of Dullstone Bricks."));
   }

   @Nullable
   public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
      return new RitualCoreBlockEntity(pos, state);
   }

   @Nullable
   public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
      if (level.isClientSide) {
         return null;
      } else {
         return type == ThedullingModBlockEntities.RITUAL_CORE.get() ? (lvl, p, st, be) -> {
            if (be instanceof RitualCoreBlockEntity core) {
               RitualCoreBlockEntity.serverTick((ServerLevel)lvl, p, st, core);
            }
         } : null;
      }
   }

   public void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean isMoving) {
      super.onPlace(state, level, pos, oldState, isMoving);
      if (!level.isClientSide && level.getBlockEntity(pos) instanceof RitualCoreBlockEntity core) {
         core.requestImmediateRecheck();
      }
   }

   public void neighborChanged(BlockState state, Level level, BlockPos pos, Block neighborBlock, BlockPos neighborPos, boolean isMoving) {
      super.neighborChanged(state, level, pos, neighborBlock, neighborPos, isMoving);
      if (!level.isClientSide && level.getBlockEntity(pos) instanceof RitualCoreBlockEntity core) {
         core.requestImmediateRecheck();
      }
   }

   public static boolean isValidRitualPyramidBlock(BlockState s) {
      return s.is((Block)ThedullingModBlocks.DULLSTONE_BRICKS.get()) || s.is((Block)ThedullingModBlocks.WATCHFUL_DULLSTONE_BRICKS.get());
   }

   public static int getPyramidLevel(Level level, BlockPos corePos) {
      int max = 0;

      for (int lvl = 1; lvl <= 4; max = lvl++) {
         int y = corePos.getY() - lvl;
         int r = lvl;
         boolean ok = true;

         for (int dx = -lvl; dx <= r && ok; dx++) {
            for (int dz = -r; dz <= r; dz++) {
               BlockPos p = new BlockPos(corePos.getX() + dx, y, corePos.getZ() + dz);
               if (!isValidRitualPyramidBlock(level.getBlockState(p))) {
                  ok = false;
                  break;
               }
            }
         }

         if (!ok) {
            break;
         }
      }

      return max;
   }
}

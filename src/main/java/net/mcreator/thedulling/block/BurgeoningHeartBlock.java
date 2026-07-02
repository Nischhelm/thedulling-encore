package net.mcreator.thedulling.block;

import net.mcreator.thedulling.ThedullingModBlockEntities;
import net.mcreator.thedulling.block.entity.BurgeoningHeartBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;

public class BurgeoningHeartBlock extends BaseEntityBlock implements EntityBlock {
   public BurgeoningHeartBlock() {
      super(Properties.of().sound(SoundType.NETHER_WOOD).strength(12.0F, 1200.0F).lightLevel(s -> 8));
   }

   public int getLightBlock(BlockState state, BlockGetter worldIn, BlockPos pos) {
      return 15;
   }

   public RenderShape getRenderShape(BlockState state) {
      return RenderShape.MODEL;
   }

   public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
      return new BurgeoningHeartBlockEntity(pos, state);
   }

   public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
      return level.isClientSide
         ? null
         : createTickerHelper(
            type,
            (BlockEntityType)ThedullingModBlockEntities.BURGEONING_HEART.get(),
            (level1, pos1, state1, blockEntity) -> BurgeoningHeartBlockEntity.serverTick(level1, pos1, state1, blockEntity)
         );
   }
}

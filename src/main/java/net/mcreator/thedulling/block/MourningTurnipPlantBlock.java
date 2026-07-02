package net.mcreator.thedulling.block;

import javax.annotation.Nullable;
import net.mcreator.thedulling.ThedullingModBlockEntities;
import net.mcreator.thedulling.block.entity.MourningTurnipPlantBlockEntity;
import net.mcreator.thedulling.init.ThedullingModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.FlowerBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.OffsetType;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;

public class MourningTurnipPlantBlock extends FlowerBlock implements BonemealableBlock, EntityBlock {
   public MourningTurnipPlantBlock() {
      super(
         () -> MobEffects.MOVEMENT_SPEED,
         100,
         Properties.of()
            .mapColor(MapColor.PLANT)
            .sound(SoundType.CROP)
            .instabreak()
            .noCollission()
            .offsetType(OffsetType.XZ)
            .pushReaction(PushReaction.DESTROY)
      );
   }

   public int getEffectDuration() {
      return 100;
   }

   public int getFlammability(BlockState state, BlockGetter world, BlockPos pos, Direction face) {
      return 100;
   }

   public int getFireSpreadSpeed(BlockState state, BlockGetter world, BlockPos pos, Direction face) {
      return 60;
   }

   protected boolean mayPlaceOn(BlockState state, BlockGetter world, BlockPos pos) {
      return state.is((Block)ThedullingModBlocks.BLACK_DIRT.get());
   }

   public boolean canSurvive(BlockState state, LevelReader world, BlockPos pos) {
      BlockPos below = pos.below();
      return this.mayPlaceOn(world.getBlockState(below), world, below);
   }

   public boolean isValidBonemealTarget(LevelReader world, BlockPos pos, BlockState state, boolean clientSide) {
      return world.getBlockEntity(pos) instanceof MourningTurnipPlantBlockEntity be ? be.canAcceptBonemeal() : false;
   }

   public boolean isBonemealSuccess(Level world, RandomSource random, BlockPos pos, BlockState state) {
      return true;
   }

   public void performBonemeal(ServerLevel world, RandomSource random, BlockPos pos, BlockState state) {
      if (world.getBlockEntity(pos) instanceof MourningTurnipPlantBlockEntity be) {
         be.applyBonemeal(world);
      }
   }

   public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
      return new MourningTurnipPlantBlockEntity(pos, state);
   }

   @Nullable
   public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
      if (level.isClientSide) {
         return null;
      } else {
         return type == ThedullingModBlockEntities.MOURNING_TURNIP_PLANT.get()
            ? (lvl, pos, st, be) -> MourningTurnipPlantBlockEntity.serverTick(lvl, pos, st, (MourningTurnipPlantBlockEntity)be)
            : null;
      }
   }
}

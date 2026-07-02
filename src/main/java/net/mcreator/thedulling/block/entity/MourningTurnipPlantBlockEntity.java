package net.mcreator.thedulling.block.entity;

import net.mcreator.thedulling.ThedullingModBlockEntities;
import net.mcreator.thedulling.init.ThedullingModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

public class MourningTurnipPlantBlockEntity extends BlockEntity {
   public static final int TOTAL_GROWTH_TICKS = 18000;
   public static final int BONEMEAL_REDUCTION_TICKS = 4000;
   public static final int BONEMEAL_STOP_THRESHOLD = 2000;
   private int remainingTicks = 18000;

   public MourningTurnipPlantBlockEntity(BlockPos pos, BlockState state) {
      super((BlockEntityType)ThedullingModBlockEntities.MOURNING_TURNIP_PLANT.get(), pos, state);
   }

   public int getRemainingTicks() {
      return this.remainingTicks;
   }

   public boolean canAcceptBonemeal() {
      return this.remainingTicks > 2000;
   }

   public void applyBonemeal(ServerLevel level) {
      if (this.canAcceptBonemeal()) {
         this.remainingTicks = Math.max(0, this.remainingTicks - 4000);
         this.setChanged();
         if (this.remainingTicks <= 0) {
            this.finishGrowing(level);
         }
      }
   }

   private void finishGrowing(ServerLevel level) {
      if (level != null && !level.isClientSide) {
         level.setBlock(this.worldPosition, ((Block)ThedullingModBlocks.MOURNING_TURNIP_BLOCK.get()).defaultBlockState(), 3);
      }
   }

   public static void serverTick(Level level, BlockPos pos, BlockState state, MourningTurnipPlantBlockEntity be) {
      if (level instanceof ServerLevel serverLevel) {
         if (state.is((Block)ThedullingModBlocks.MOURNING_TURNIP_PLANT.get())) {
            if (!state.canSurvive(level, pos)) {
               level.destroyBlock(pos, true);
            } else {
               be.remainingTicks--;
               if (be.remainingTicks <= 0) {
                  be.finishGrowing(serverLevel);
               } else {
                  if (serverLevel.getGameTime() % 20L == 0L) {
                     be.setChanged();
                  }
               }
            }
         }
      }
   }

   public void load(CompoundTag tag) {
      super.load(tag);
      if (tag.contains("RemainingTicks")) {
         this.remainingTicks = tag.getInt("RemainingTicks");
      } else {
         this.remainingTicks = 18000;
      }
   }

   protected void saveAdditional(CompoundTag tag) {
      super.saveAdditional(tag);
      tag.putInt("RemainingTicks", this.remainingTicks);
   }
}

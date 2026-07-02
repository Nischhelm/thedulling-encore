package net.mcreator.thedulling.block.entity;

import net.mcreator.thedulling.ThedullingModBlockEntities;
import net.mcreator.thedulling.block.RitualCoreBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

public class RitualCoreBlockEntity extends BlockEntity {
   private static final int RECHECK_INTERVAL_TICKS = 20;
   private int recheckTimer = 0;
   private boolean immediateRecheck = true;
   private BlockState sacrifice = Blocks.AIR.defaultBlockState();

   public RitualCoreBlockEntity(BlockPos pos, BlockState state) {
      super((BlockEntityType)ThedullingModBlockEntities.RITUAL_CORE.get(), pos, state);
   }

   public void requestImmediateRecheck() {
      this.immediateRecheck = true;
      this.recheckTimer = 0;
      this.setChanged();
   }

   public BlockState getSacrifice() {
      return this.sacrifice;
   }

   private void setSacrifice(BlockState s) {
      if (s == null) {
         s = Blocks.AIR.defaultBlockState();
      }

      if (this.sacrifice != s) {
         this.sacrifice = s;
         this.setChanged();
      }
   }

   public static void serverTick(ServerLevel level, BlockPos pos, BlockState state, RitualCoreBlockEntity be) {
      if (!be.immediateRecheck) {
         be.recheckTimer++;
         if (be.recheckTimer < 20) {
            return;
         }
      }

      be.recheckTimer = 0;
      be.immediateRecheck = false;
      BlockState above = level.getBlockState(pos.above());
      be.setSacrifice(above);
      int pyramidLevel = RitualCoreBlock.getPyramidLevel(level, pos);
      boolean ready = pyramidLevel >= 1;
      if (state.hasProperty(RitualCoreBlock.RITUALREADY)) {
         boolean current = (Boolean)state.getValue(RitualCoreBlock.RITUALREADY);
         if (current != ready) {
            level.setBlock(pos, (BlockState)state.setValue(RitualCoreBlock.RITUALREADY, ready), 2);
         }
      }
   }

   protected void saveAdditional(CompoundTag tag) {
      super.saveAdditional(tag);
      tag.putInt("RecheckTimer", this.recheckTimer);
      tag.putBoolean("ImmediateRecheck", this.immediateRecheck);
      tag.put("Sacrifice", NbtUtils.writeBlockState(this.sacrifice));
   }

   public void load(CompoundTag tag) {
      super.load(tag);
      this.recheckTimer = tag.getInt("RecheckTimer");
      this.immediateRecheck = tag.getBoolean("ImmediateRecheck");
      if (tag.contains("Sacrifice")) {
         this.sacrifice = NbtUtils.readBlockState(this.level != null ? this.level.holderLookup(Registries.BLOCK) : null, tag.getCompound("Sacrifice"));
         if (this.sacrifice == null) {
            this.sacrifice = Blocks.AIR.defaultBlockState();
         }
      } else {
         this.sacrifice = Blocks.AIR.defaultBlockState();
      }
   }
}

package net.mcreator.thedulling.block.entity;

import net.mcreator.thedulling.ThedullingModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LecternBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.LecternBlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public class RedstoneCogboxBlockEntity extends BlockEntity {
   private static final int PULSE_TICKS = 10;
   private int intervalTicks = 0;
   private int tickCounter = 0;
   private boolean powered = false;
   private int pulseTicksRemaining = 0;

   public RedstoneCogboxBlockEntity(BlockPos pos, BlockState state) {
      super((BlockEntityType)ThedullingModBlockEntities.REDSTONE_COGBOX.get(), pos, state);
   }

   public static void serverTick(Level level, BlockPos pos, BlockState state, RedstoneCogboxBlockEntity be) {
      if (!level.isClientSide) {
         if (be.pulseTicksRemaining > 0) {
            be.pulseTicksRemaining--;
            if (be.pulseTicksRemaining <= 0 && be.powered) {
               be.powered = false;
               be.setChanged();
               level.updateNeighborsAt(pos, state.getBlock());
            }
         }

         if (be.intervalTicks > 0) {
            be.tickCounter++;
            if (be.tickCounter >= be.intervalTicks) {
               be.tickCounter = 0;
               be.firePulse(level, pos, state);
            }
         }
      }
   }

   private void firePulse(Level level, BlockPos pos, BlockState state) {
      if (!level.isClientSide) {
         this.pulseTicksRemaining = 10;
         if (!this.powered) {
            this.powered = true;
            level.updateNeighborsAt(pos, state.getBlock());
         }

         this.setChanged();
      }
   }

   public boolean isPowered() {
      return this.powered;
   }

   public void setIntervalSeconds(int seconds) {
      int newInterval = Math.max(0, seconds) * 20;
      if (newInterval != this.intervalTicks) {
         this.intervalTicks = newInterval;
         this.tickCounter = 0;
         this.setChanged();
      }
   }

   public void disable() {
      this.intervalTicks = 0;
      this.tickCounter = 0;
      this.pulseTicksRemaining = 0;
      boolean wasPowered = this.powered;
      this.powered = false;
      this.setChanged();
      if (this.level != null && !this.level.isClientSide && wasPowered) {
         this.level.updateNeighborsAt(this.worldPosition, this.getBlockState().getBlock());
      }
   }

   public void updateFromLecterns() {
      if (this.level != null && !this.level.isClientSide) {
         int foundSeconds = 0;

         for (Direction dir : Direction.values()) {
            BlockPos neighborPos = this.worldPosition.relative(dir);
            BlockState neighborState = this.level.getBlockState(neighborPos);
            Block facing = neighborState.getBlock();
            if (facing instanceof LecternBlock) {
               LecternBlock lecternBlock = (LecternBlock)facing;
               Direction facingx = (Direction)neighborState.getValue(LecternBlock.FACING);
               if (facingx == dir && this.level.getBlockEntity(neighborPos) instanceof LecternBlockEntity lecternBE) {
                  ItemStack book = lecternBE.getBook();
                  int val = extractFirstNumberFromBook(book);
                  if (val > 0) {
                     foundSeconds = val;
                     break;
                  }
               }
            }
         }

         if (foundSeconds > 0) {
            this.setIntervalSeconds(foundSeconds);
         } else {
            this.disable();
         }
      }
   }

   private static int extractFirstNumberFromBook(ItemStack stack) {
      if (stack.isEmpty()) {
         return 0;
      } else {
         CompoundTag tag = stack.getTag();
         if (tag == null) {
            return 0;
         } else {
            ListTag pages = tag.getList("pages", 8);
            if (pages.isEmpty()) {
               return 0;
            } else {
               String raw = pages.getString(0);
               StringBuilder sb = new StringBuilder();

               for (int i = 0; i < raw.length(); i++) {
                  char c = raw.charAt(i);
                  if (Character.isDigit(c)) {
                     sb.append(c);
                  } else if (sb.length() > 0) {
                     break;
                  }
               }

               if (sb.length() == 0) {
                  return 0;
               } else {
                  try {
                     int value = Integer.parseInt(sb.toString());
                     return Math.max(0, value);
                  } catch (NumberFormatException var7) {
                     return 0;
                  }
               }
            }
         }
      }
   }

   public void onLoad() {
      super.onLoad();
      if (this.level != null && !this.level.isClientSide) {
         this.updateFromLecterns();
      }
   }

   public void load(CompoundTag tag) {
      super.load(tag);
      this.intervalTicks = tag.getInt("IntervalTicks");
      this.tickCounter = tag.getInt("TickCounter");
      this.powered = tag.getBoolean("Powered");
      this.pulseTicksRemaining = tag.getInt("PulseTicksRemaining");
   }

   protected void saveAdditional(CompoundTag tag) {
      super.saveAdditional(tag);
      tag.putInt("IntervalTicks", this.intervalTicks);
      tag.putInt("TickCounter", this.tickCounter);
      tag.putBoolean("Powered", this.powered);
      tag.putInt("PulseTicksRemaining", this.pulseTicksRemaining);
   }
}

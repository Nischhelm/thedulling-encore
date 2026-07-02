package net.mcreator.thedulling.block.entity;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import net.mcreator.thedulling.ThedullingModBlockEntities;
import net.mcreator.thedulling.init.ThedullingModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

public class LlwydCoreBlockEntity extends BlockEntity {
   private static final int MAX_TIPS = 24;
   private static final int MAX_ROOTS = 1024;
   private static final int MAX_RANGE = 48;
   private static final int GROWTHS_PER_RANDOM_TICK = 2;
   private static final int BRANCH_CHANCE = 2;
   private static final int STUCK_LIMIT = 6;
   private final List<LlwydCoreBlockEntity.RootTip> tips = new ArrayList<>();
   private int rootCount = 0;
   private int lazyInitTicks = 0;

   public LlwydCoreBlockEntity(BlockPos pos, BlockState state) {
      super((BlockEntityType)ThedullingModBlockEntities.LLWYD_CORE.get(), pos, state);
   }

   public void initializeIfNeeded() {
      if (this.tips.isEmpty()) {
         this.tips.add(new LlwydCoreBlockEntity.RootTip(this.worldPosition, Direction.DOWN, 0));
         this.setChanged();
      }
   }

   public static void serverTick(Level level, BlockPos pos, BlockState state, LlwydCoreBlockEntity be) {
      if (!level.isClientSide) {
         if (be.tips.isEmpty() && ++be.lazyInitTicks >= 20) {
            be.initializeIfNeeded();
            be.lazyInitTicks = 0;
         }
      }
   }

   public void onRandomGrowthTick() {
      if (this.level != null && !this.level.isClientSide) {
         if (this.tips.isEmpty()) {
            this.initializeIfNeeded();
         }

         if (this.rootCount < 1024) {
            for (int i = 0; i < 2 && !this.tips.isEmpty() && this.rootCount < 1024; i++) {
               this.growOnce(this.level.random);
            }

            this.setChanged();
         }
      }
   }

   private void growOnce(RandomSource random) {
      if (!this.tips.isEmpty()) {
         int idx = random.nextInt(this.tips.size());
         LlwydCoreBlockEntity.RootTip tip = this.tips.get(idx);
         BlockPos next = this.pickBestNextPos(tip, random);
         if (next == null) {
            tip.stuckTicks++;
            if (tip.stuckTicks >= 6) {
               this.tips.remove(idx);
            }
         } else if (!this.canGrowInto(next)) {
            tip.stuckTicks++;
            if (tip.stuckTicks >= 6) {
               this.tips.remove(idx);
            }
         } else {
            this.level.setBlock(next, ((Block)ThedullingModBlocks.LLWYD_ROOT.get()).defaultBlockState(), 3);
            this.rootCount++;
            Direction newDir = this.directionFromTo(tip.pos, next);
            BlockPos oldPos = tip.pos;
            tip.pos = next;
            tip.dir = newDir;
            tip.stuckTicks = 0;
            if (this.tips.size() < 24 && random.nextInt(2) == 0) {
               Direction branchDir = this.pickBranchDirection(oldPos, newDir, random);
               if (branchDir != null) {
                  this.tips.add(new LlwydCoreBlockEntity.RootTip(oldPos, branchDir, 0));
               }
            }

            this.pruneInvalidTips();
         }
      }
   }

   private BlockPos pickBestNextPos(LlwydCoreBlockEntity.RootTip tip, RandomSource random) {
      BlockPos bestPos = null;
      int bestScore = Integer.MIN_VALUE;
      Direction[] dirs = Direction.values();

      for (Direction dir : dirs) {
         BlockPos candidate = tip.pos.relative(dir);
         if (this.withinRange(candidate) && this.canGrowInto(candidate)) {
            int score = 0;
            if (dir == tip.dir) {
               score += 6;
            }

            if (dir.getAxis().isHorizontal()) {
               score += 3;
            }

            if (dir == Direction.DOWN) {
               score += 2;
            }

            if (dir == Direction.UP) {
               score -= 3;
            }

            int touchingRoots = this.countAdjacentRootsOrCore(candidate);
            if (touchingRoots < 3) {
               score -= touchingRoots * 3;
               int oldDist = this.manhattanToCore(tip.pos);
               int newDist = this.manhattanToCore(candidate);
               if (newDist > oldDist) {
                  score += 2;
               } else if (newDist < oldDist) {
                  score -= 2;
               }

               score += random.nextInt(3);
               if (score > bestScore) {
                  bestScore = score;
                  bestPos = candidate;
               }
            }
         }
      }

      return bestPos;
   }

   private Direction pickBranchDirection(BlockPos from, Direction currentDir, RandomSource random) {
      List<Direction> valid = new ArrayList<>();

      for (Direction dir : Direction.values()) {
         if (dir != currentDir && dir != currentDir.getOpposite()) {
            BlockPos p = from.relative(dir);
            if (this.withinRange(p) && this.canGrowInto(p)) {
               int touchingRoots = this.countAdjacentRootsOrCore(p);
               if (touchingRoots < 3) {
                  valid.add(dir);
               }
            }
         }
      }

      return valid.isEmpty() ? null : valid.get(random.nextInt(valid.size()));
   }

   private boolean canGrowInto(BlockPos pos) {
      if (this.level == null) {
         return false;
      } else {
         BlockState state = this.level.getBlockState(pos);
         if (state.is((Block)ThedullingModBlocks.LLWYD_ROOT.get())) {
            return false;
         } else if (state.is((Block)ThedullingModBlocks.LLWYD_CORE.get())) {
            return false;
         } else if (state.isAir()) {
            return true;
         } else {
            return state.canBeReplaced() ? true : !state.getFluidState().isEmpty();
         }
      }
   }

   private int countAdjacentRootsOrCore(BlockPos pos) {
      int count = 0;

      for (Direction dir : Direction.values()) {
         BlockState s = this.level.getBlockState(pos.relative(dir));
         if (s.is((Block)ThedullingModBlocks.LLWYD_ROOT.get()) || s.is((Block)ThedullingModBlocks.LLWYD_CORE.get())) {
            count++;
         }
      }

      return count;
   }

   private boolean withinRange(BlockPos pos) {
      return pos.closerThan(this.worldPosition, 48.0);
   }

   private int manhattanToCore(BlockPos pos) {
      return Math.abs(pos.getX() - this.worldPosition.getX())
         + Math.abs(pos.getY() - this.worldPosition.getY())
         + Math.abs(pos.getZ() - this.worldPosition.getZ());
   }

   private Direction directionFromTo(BlockPos from, BlockPos to) {
      int dx = Integer.compare(to.getX(), from.getX());
      int dy = Integer.compare(to.getY(), from.getY());
      int dz = Integer.compare(to.getZ(), from.getZ());

      for (Direction dir : Direction.values()) {
         if (dir.getStepX() == dx && dir.getStepY() == dy && dir.getStepZ() == dz) {
            return dir;
         }
      }

      return Direction.DOWN;
   }

   private void pruneInvalidTips() {
      Iterator<LlwydCoreBlockEntity.RootTip> it = this.tips.iterator();

      while (it.hasNext()) {
         LlwydCoreBlockEntity.RootTip tip = it.next();
         BlockState state = this.level.getBlockState(tip.pos);
         if (!tip.pos.equals(this.worldPosition) && !state.is((Block)ThedullingModBlocks.LLWYD_ROOT.get())) {
            it.remove();
         }
      }
   }

   protected void saveAdditional(CompoundTag tag) {
      super.saveAdditional(tag);
      tag.putInt("RootCount", this.rootCount);
      ListTag list = new ListTag();

      for (LlwydCoreBlockEntity.RootTip tip : this.tips) {
         CompoundTag t = new CompoundTag();
         t.putInt("X", tip.pos.getX());
         t.putInt("Y", tip.pos.getY());
         t.putInt("Z", tip.pos.getZ());
         t.putInt("Dir", tip.dir.get3DDataValue());
         t.putInt("Stuck", tip.stuckTicks);
         list.add(t);
      }

      tag.put("Tips", list);
   }

   public void load(CompoundTag tag) {
      super.load(tag);
      this.rootCount = tag.getInt("RootCount");
      this.tips.clear();
      ListTag list = tag.getList("Tips", 10);

      for (int i = 0; i < list.size(); i++) {
         CompoundTag t = list.getCompound(i);
         BlockPos pos = new BlockPos(t.getInt("X"), t.getInt("Y"), t.getInt("Z"));
         Direction dir = Direction.from3DDataValue(t.getInt("Dir"));
         int stuck = t.getInt("Stuck");
         this.tips.add(new LlwydCoreBlockEntity.RootTip(pos, dir, stuck));
      }
   }

   private static class RootTip {
      BlockPos pos;
      Direction dir;
      int stuckTicks;

      RootTip(BlockPos pos, Direction dir, int stuckTicks) {
         this.pos = pos;
         this.dir = dir;
         this.stuckTicks = stuckTicks;
      }
   }
}

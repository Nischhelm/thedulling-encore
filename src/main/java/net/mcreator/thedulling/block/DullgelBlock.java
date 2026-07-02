package net.mcreator.thedulling.block;

import java.util.concurrent.ConcurrentHashMap;
import net.mcreator.thedulling.init.ThedullingModBlocks;
import net.mcreator.thedulling.init.ThedullingModFluids;
import net.mcreator.thedulling.procedures.DullgelMobplayerCollidesBlockProcedure;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;

public class DullgelBlock extends LiquidBlock {
   private static final int CONVERT_DELAY_TICKS = 20;
   private static final ConcurrentHashMap<Long, Long> PENDING = new ConcurrentHashMap<>();

   public DullgelBlock() {
      super(
         () -> (FlowingFluid)ThedullingModFluids.DULLGEL.get(),
         Properties.of()
            .mapColor(MapColor.FIRE)
            .strength(100.0F)
            .hasPostProcess((bs, br, bp) -> true)
            .emissiveRendering((bs, br, bp) -> true)
            .noCollission()
            .noLootTable()
            .liquid()
            .pushReaction(PushReaction.DESTROY)
            .sound(SoundType.EMPTY)
            .replaceable()
      );
   }

   public void entityInside(BlockState blockstate, Level world, BlockPos pos, Entity entity) {
      super.entityInside(blockstate, world, pos, entity);
      DullgelMobplayerCollidesBlockProcedure.execute(entity);
   }

   public void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean isMoving) {
      super.onPlace(state, level, pos, oldState, isMoving);
      if (!level.isClientSide && hasNonDullgelLiquidNeighbor(level, pos)) {
         scheduleDelayedConversion((ServerLevel)level, pos);
      }
   }

   public void neighborChanged(BlockState state, Level level, BlockPos pos, Block neighborBlock, BlockPos fromPos, boolean isMoving) {
      super.neighborChanged(state, level, pos, neighborBlock, fromPos, isMoving);
      if (!level.isClientSide) {
         BlockState neighborState = level.getBlockState(fromPos);
         if (isNonDullgelLiquidBlock(neighborState)) {
            scheduleDelayedConversion((ServerLevel)level, pos);
         }
      }
   }

   public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
      super.tick(state, level, pos, random);
      long key = makeKey(level, pos);
      Long due = PENDING.get(key);
      if (level.getBlockState(pos).getBlock() != this) {
         PENDING.remove(key);
      } else if (due != null) {
         long now = level.getGameTime();
         if (now >= due) {
            boolean convertedAny = false;

            for (Direction dir : Direction.values()) {
               BlockPos npos = pos.relative(dir);
               if (level.isLoaded(npos)) {
                  BlockState neighbor = level.getBlockState(npos);
                  if (isNonDullgelLiquidBlock(neighbor)) {
                     level.setBlock(npos, ((Block)ThedullingModBlocks.DULLSLAG.get()).defaultBlockState(), 3);
                     convertedAny = true;
                  }
               }
            }

            PENDING.remove(key);
            if (convertedAny && hasNonDullgelLiquidNeighbor(level, pos)) {
               scheduleDelayedConversion(level, pos);
            }
         }
      }
   }

   private static boolean hasNonDullgelLiquidNeighbor(Level level, BlockPos pos) {
      for (Direction dir : Direction.values()) {
         BlockState s = level.getBlockState(pos.relative(dir));
         if (isNonDullgelLiquidBlock(s)) {
            return true;
         }
      }

      return false;
   }

   private static boolean isNonDullgelLiquidBlock(BlockState state) {
      return !(state.getBlock() instanceof LiquidBlock) ? false : !(state.getBlock() instanceof DullgelBlock);
   }

   private static void scheduleDelayedConversion(ServerLevel level, BlockPos pos) {
      long key = makeKey(level, pos);
      PENDING.putIfAbsent(key, level.getGameTime() + 20L);
      level.scheduleTick(pos, level.getBlockState(pos).getBlock(), 20);
   }

   private static long makeKey(Level level, BlockPos pos) {
      long dim = (long)level.dimension().location().hashCode();
      return dim << 32 ^ pos.asLong();
   }
}

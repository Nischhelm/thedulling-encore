package net.mcreator.thedulling.block;

import net.mcreator.thedulling.init.ThedullingModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Plane;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraftforge.common.IPlantable;

public class DullstoneBlock extends Block {
   private static final TagKey<Block> DULLBLOCK_TAG = TagKey.create(Registries.BLOCK, ResourceLocation.fromNamespaceAndPath("minecraft", "dullblock"));
   private static final TagKey<Block> BLOCKIMMUNE_TAG = TagKey.create(Registries.BLOCK, ResourceLocation.fromNamespaceAndPath("thedulling", "blockimmune"));
   private static final float MAX_CONVERT_HARDNESS = 9.0F;
   private static final int SPREAD_CHANCE = 2;

   public DullstoneBlock() {
      super(Properties.of().sound(SoundType.STONE).strength(1.5F, 6.0F).requiresCorrectToolForDrops().randomTicks());
   }

   public int getLightBlock(BlockState state, BlockGetter worldIn, BlockPos pos) {
      return 15;
   }

   public boolean canSustainPlant(BlockState state, BlockGetter world, BlockPos pos, Direction direction, IPlantable plantable) {
      return true;
   }

   public void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean isMoving) {
      super.onPlace(state, level, pos, oldState, isMoving);
      if (!level.isClientSide()) {
         if (state.is(this)) {
            RandomSource rng = level.getRandom();
            int delay = 20 + rng.nextInt(61);
            ((ServerLevel)level).scheduleTick(pos, this, delay);
         }
      }
   }

   public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource rng) {
      if (level.getBlockState(pos).is(this)) {
         if (rng.nextInt(5) == 0) {
            level.setBlock(pos, ((Block)ThedullingModBlocks.DULLROCK.get()).defaultBlockState(), 3);
         }

         BlockPos above = pos.above();
         BlockPos above2 = above.above();
         if (rng.nextInt(8) == 0 && level.isEmptyBlock(above)) {
            BlockState plant = switch (rng.nextInt(5)) {
               case 1 -> ((Block)ThedullingModBlocks.DULLSPRIG.get()).defaultBlockState();
               case 2 -> ((Block)ThedullingModBlocks.DULLGROWTH.get()).defaultBlockState();
               case 3 -> ((Block)ThedullingModBlocks.DULLZOME.get()).defaultBlockState();
               case 4 -> ((Block)ThedullingModBlocks.VEILMAW.get()).defaultBlockState();
               default -> ((Block)ThedullingModBlocks.DULLSPROUT.get()).defaultBlockState();
            };
            if (plant.canSurvive(level, above)) {
               level.setBlock(above, plant, 3);
            }
         }
      }
   }

   public void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource rng) {
      if (rng.nextInt(2) == 0) {
         Direction dir;
         if (rng.nextInt(6) == 0) {
            dir = rng.nextBoolean() ? Direction.UP : Direction.DOWN;
         } else {
            dir = Plane.HORIZONTAL.getRandomDirection(rng);
         }

         BlockPos npos = pos.relative(dir);
         if (level.hasChunkAt(npos)) {
            BlockState ns = level.getBlockState(npos);
            if (ns.isCollisionShapeFullBlock(level, npos)) {
               if (!ns.is(DULLBLOCK_TAG) && !ns.is(BLOCKIMMUNE_TAG)) {
                  if (ns.getFluidState().isEmpty()) {
                     if (!ns.hasBlockEntity()) {
                        float hardness = ns.getDestroySpeed(level, npos);
                        if (!(hardness < 0.0F)) {
                           if (!(hardness >= 9.0F)) {
                              level.setBlock(npos, this.defaultBlockState(), 3);
                           }
                        }
                     }
                  }
               }
            }
         }
      }
   }
}

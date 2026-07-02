package net.mcreator.thedulling.block;

import net.mcreator.thedulling.init.ThedullingModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.gameevent.GameEvent.Context;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.BlockHitResult;

public class DarkslateBlock extends Block {
   public DarkslateBlock() {
      super(Properties.of().sound(SoundType.DEEPSLATE).strength(5.0F, 10.0F).requiresCorrectToolForDrops());
   }

   public void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean isMoving) {
      super.onPlace(state, level, pos, oldState, isMoving);
      if (!level.isClientSide) {
         if (oldState.getBlock() != this) {
            if (level.getRandom().nextInt(4) == 0) {
               int delayTicks = 40 + level.getRandom().nextInt(41);
               level.scheduleTick(pos, this, delayTicks);
            }
         }
      }
   }

   public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
      if (level.getBlockState(pos).getBlock() == this) {
         BlockPos above = pos.above();
         if (canPlaceDullfireInto(level, above)) {
            level.setBlock(above, buildDullfireStateFor(level, above), 11);
            level.playSound(null, above, SoundEvents.FIRECHARGE_USE, SoundSource.BLOCKS, 0.6F, random.nextFloat() * 0.4F + 0.8F);
            level.gameEvent(GameEvent.BLOCK_PLACE, above, Context.of(state));
         }
      }
   }

   public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
      ItemStack stack = player.getItemInHand(hand);
      if (stack.is(Items.FLINT_AND_STEEL) && hit.getDirection() == Direction.UP) {
         BlockPos above = pos.above();
         if (canPlaceDullfireInto(level, above)) {
            if (!level.isClientSide) {
               level.setBlock(above, buildDullfireStateFor(level, above), 11);
               level.playSound(null, above, SoundEvents.FLINTANDSTEEL_USE, SoundSource.BLOCKS, 1.0F, level.getRandom().nextFloat() * 0.4F + 0.8F);
               level.gameEvent(player, GameEvent.BLOCK_PLACE, above);
               stack.hurtAndBreak(1, player, p -> p.broadcastBreakEvent(hand));
            }

            return InteractionResult.sidedSuccess(level.isClientSide);
         }
      }

      return super.use(state, level, pos, player, hand, hit);
   }

   public int getLightBlock(BlockState state, BlockGetter worldIn, BlockPos pos) {
      return 15;
   }

   private static boolean isDullgelFluid(Fluid fluid) {
      ResourceLocation id = BuiltInRegistries.FLUID.getKey(fluid);
      return id != null && "thedulling".equals(id.getNamespace()) && id.getPath().contains("dullgel");
   }

   private static boolean canPlaceDullfireInto(Level level, BlockPos pos) {
      if (level.isEmptyBlock(pos)) {
         return true;
      } else if (!(level.getBlockState(pos).getBlock() instanceof LiquidBlock)) {
         return false;
      } else {
         FluidState fs = level.getFluidState(pos);
         return fs.isEmpty() ? false : fs.is(FluidTags.WATER) || isDullgelFluid(fs.getType());
      }
   }

   private static BlockState buildDullfireStateFor(Level level, BlockPos pos) {
      BlockState fire = ((Block)ThedullingModBlocks.DULLFIRE.get()).defaultBlockState();
      FluidState fs = level.getFluidState(pos);
      if (fs.isEmpty()) {
         return fire;
      } else if (fs.is(FluidTags.WATER)) {
         return (BlockState)((BlockState)fire.setValue(BlockStateProperties.WATERLOGGED, true)).setValue(DullfireBlock.DULLGELLOGGED, false);
      } else {
         return isDullgelFluid(fs.getType())
            ? (BlockState)((BlockState)fire.setValue(BlockStateProperties.WATERLOGGED, true)).setValue(DullfireBlock.DULLGELLOGGED, true)
            : fire;
      }
   }
}

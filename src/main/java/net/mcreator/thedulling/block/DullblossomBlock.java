package net.mcreator.thedulling.block;

import net.mcreator.thedulling.init.ThedullingModBlocks;
import net.mcreator.thedulling.init.ThedullingModMobEffects;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.FlowerBlock;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.OffsetType;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.StateDefinition.Builder;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraftforge.common.PlantType;

public class DullblossomBlock extends FlowerBlock implements SimpleWaterloggedBlock {
   public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;

   public DullblossomBlock() {
      super(
         () -> (MobEffect)ThedullingModMobEffects.CONDEMNATION.get(),
         100,
         Properties.of()
            .mapColor(MapColor.DIAMOND)
            .sound(SoundType.AMETHYST_CLUSTER)
            .strength(0.0F, 1.0F)
            .hasPostProcess((bs, br, bp) -> true)
            .emissiveRendering((bs, br, bp) -> true)
            .lightLevel(s -> 10)
            .noCollission()
            .offsetType(OffsetType.XZ)
            .pushReaction(PushReaction.DESTROY)
      );
      this.registerDefaultState((BlockState)((BlockState)this.stateDefinition.any()).setValue(WATERLOGGED, false));
   }

   protected void createBlockStateDefinition(Builder<Block, BlockState> builder) {
      super.createBlockStateDefinition(builder);
      builder.add(new Property[]{WATERLOGGED});
   }

   public BlockState getStateForPlacement(BlockPlaceContext context) {
      return (BlockState)super.getStateForPlacement(context)
         .setValue(WATERLOGGED, context.getLevel().getFluidState(context.getClickedPos()).getType() == Fluids.WATER);
   }

   public FluidState getFluidState(BlockState state) {
      return state.getValue(WATERLOGGED) ? Fluids.WATER.getSource(false) : super.getFluidState(state);
   }

   public BlockState updateShape(BlockState state, Direction facing, BlockState facingState, LevelAccessor world, BlockPos currentPos, BlockPos facingPos) {
      if ((Boolean)state.getValue(WATERLOGGED)) {
         world.scheduleTick(currentPos, Fluids.WATER, Fluids.WATER.getTickDelay(world));
      }

      return super.updateShape(state, facing, facingState, world, currentPos, facingPos);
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

   public boolean mayPlaceOn(BlockState groundState, BlockGetter worldIn, BlockPos pos) {
      return groundState.is((Block)ThedullingModBlocks.DULLSTONE.get())
         || groundState.is((Block)ThedullingModBlocks.DULLROCK.get())
         || groundState.is((Block)ThedullingModBlocks.PACKED_DULLSTONE.get())
         || groundState.is((Block)ThedullingModBlocks.WEATHERED_DULLSTONE.get())
         || groundState.is((Block)ThedullingModBlocks.MARKED_DULLSTONE.get())
         || groundState.is((Block)ThedullingModBlocks.DULLNODE.get())
         || groundState.is((Block)ThedullingModBlocks.PORESTONE.get())
         || groundState.is((Block)ThedullingModBlocks.STORED_NUTRIENTS.get())
         || groundState.is((Block)ThedullingModBlocks.DULLSTONE_BRICKS.get())
         || groundState.is((Block)ThedullingModBlocks.CRACKED_DULLSTONE_BRICKS.get())
         || groundState.is((Block)ThedullingModBlocks.CHISELED_DULLSTONE.get())
         || groundState.is((Block)ThedullingModBlocks.DULLSTONE_PILLAR.get())
         || groundState.is((Block)ThedullingModBlocks.WATCHFUL_DULLSTONE.get())
         || groundState.is((Block)ThedullingModBlocks.CORNER_DULLSTONE.get())
         || groundState.is((Block)ThedullingModBlocks.WATCHFUL_CORNER_DULLSTONE.get())
         || groundState.is((Block)ThedullingModBlocks.WATCHFUL_DULLSTONE_PILLAR.get())
         || groundState.is((Block)ThedullingModBlocks.WATCHFUL_DULLSTONE_BRICKS.get())
         || groundState.is((Block)ThedullingModBlocks.BLOOMSTONE.get())
         || groundState.is((Block)ThedullingModBlocks.SWARDSTONE.get())
         || groundState.is((Block)ThedullingModBlocks.DARKSLATE.get())
         || groundState.is((Block)ThedullingModBlocks.DARKSLATE_BRICKS.get())
         || groundState.is((Block)ThedullingModBlocks.POLISHED_DARKSLATE.get())
         || groundState.is((Block)ThedullingModBlocks.CHISELED_DARKSLATE.get())
         || groundState.is((Block)ThedullingModBlocks.WATCHFUL_DARKSLATE.get())
         || groundState.is((Block)ThedullingModBlocks.WEEPERS_LANTERN.get())
         || groundState.is((Block)ThedullingModBlocks.DARKSLATE_PILLAR.get())
         || groundState.is((Block)ThedullingModBlocks.POLISHED_BLOOMSTONE.get())
         || groundState.is((Block)ThedullingModBlocks.BLOOMSTONE_BRICKS.get())
         || groundState.is((Block)ThedullingModBlocks.BLOOMSTONE_PILLAR.get())
         || groundState.is((Block)ThedullingModBlocks.CHISELED_BLOOMSTONE.get())
         || groundState.is((Block)ThedullingModBlocks.DARKSLATE_TILES.get())
         || groundState.is((Block)ThedullingModBlocks.EMBERSTONE.get())
         || groundState.is((Block)ThedullingModBlocks.CARMINE_ORE.get())
         || groundState.is((Block)ThedullingModBlocks.DULLSOIL.get())
         || groundState.is((Block)ThedullingModBlocks.THEOLITH.get())
         || groundState.is((Block)ThedullingModBlocks.SMOOTH_THEOLITH.get())
         || groundState.is((Block)ThedullingModBlocks.ENDULLSTONE.get())
         || groundState.is((Block)ThedullingModBlocks.ENDULLSTONE_BRICKS.get())
         || groundState.is((Block)ThedullingModBlocks.WATCHFUL_ENDULLSTONE_BRICKS.get())
         || groundState.is((Block)ThedullingModBlocks.ENDULLURGH.get())
         || groundState.is((Block)ThedullingModBlocks.ENTROPITE_BLOCK.get())
         || groundState.is((Block)ThedullingModBlocks.DULLSLAG.get())
         || groundState.is((Block)ThedullingModBlocks.FORAMINITE.get())
         || groundState.is((Block)ThedullingModBlocks.RITUAL_CORE.get())
         || groundState.is((Block)ThedullingModBlocks.RESTORING_SACRIFICE.get())
         || groundState.is((Block)ThedullingModBlocks.REPAIRING_SACRIFICE.get())
         || groundState.is((Block)ThedullingModBlocks.REVEALING_SACRIFICE.get())
         || groundState.is((Block)ThedullingModBlocks.CONFORMING_SACRIFICE.get())
         || groundState.is((Block)ThedullingModBlocks.MARINE_SACRIFICE.get())
         || groundState.is((Block)ThedullingModBlocks.FREEZING_SACRIFICE.get())
         || groundState.is((Block)ThedullingModBlocks.EXPERIENCE_SACRIFICE.get())
         || groundState.is((Block)ThedullingModBlocks.WARP_SACRIFICE.get())
         || groundState.is((Block)ThedullingModBlocks.WARRIOR_SACRIFICE.get())
         || groundState.is((Block)ThedullingModBlocks.LUST_SACRIFICE.get())
         || groundState.is((Block)ThedullingModBlocks.CONTAINMENT_SACRIFICE.get())
         || groundState.is((Block)ThedullingModBlocks.ANCIENT_REACTOR.get())
         || groundState.is((Block)ThedullingModBlocks.FLESHKIN_SACRIFICE.get());
   }

   public boolean canSurvive(BlockState blockstate, LevelReader worldIn, BlockPos pos) {
      BlockPos blockpos = pos.below();
      BlockState groundState = worldIn.getBlockState(blockpos);
      return this.mayPlaceOn(groundState, worldIn, blockpos);
   }

   public PlantType getPlantType(BlockGetter world, BlockPos pos) {
      return PlantType.CAVE;
   }
}

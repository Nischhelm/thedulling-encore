package net.mcreator.thedulling.block;

import net.mcreator.thedulling.init.ThedullingModFluids;
import net.mcreator.thedulling.system.SkycallerAscensionHandler;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraftforge.common.IPlantable;

public class DullbloomBlock extends Block {
   public DullbloomBlock() {
      super(Properties.of().sound(SoundType.SHROOMLIGHT).strength(4.0F, 6.0F).lightLevel(s -> 4).requiresCorrectToolForDrops());
   }

   public int getLightBlock(BlockState state, BlockGetter worldIn, BlockPos pos) {
      return 15;
   }

   public boolean canSustainPlant(BlockState state, BlockGetter world, BlockPos pos, Direction direction, IPlantable plantable) {
      return true;
   }

   public float getExplosionResistance(BlockState state, BlockGetter level, BlockPos pos, Explosion explosion) {
      if (level instanceof ServerLevel sLevel && !SkycallerAscensionHandler.isGloballyDefeated(sLevel)) {
         return 1200.0F;
      }

      return super.getExplosionResistance(state, level, pos, explosion);
   }

   public void playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
      if (!level.isClientSide && level instanceof ServerLevel sLevel && !SkycallerAscensionHandler.isGloballyDefeated(sLevel)) {
         player.displayClientMessage(Component.literal("A ward binds the bloom until the Skycaller falls."), true);
         return;
      }

      super.playerWillDestroy(level, pos, state, player);
   }

   public boolean onDestroyedByPlayer(BlockState state, Level level, BlockPos pos, Player player, boolean willHarvest, FluidState fluid) {
      if (!level.isClientSide && level instanceof ServerLevel sLevel && !SkycallerAscensionHandler.isGloballyDefeated(sLevel)) {
         return false;
      }

      boolean result = super.onDestroyedByPlayer(state, level, pos, player, willHarvest, fluid);
      if (!level.isClientSide && level.random.nextBoolean()) {
         FlowingFluid dullgel = (FlowingFluid)ThedullingModFluids.DULLGEL.get();
         if (dullgel != null) {
            level.setBlock(pos, dullgel.defaultFluidState().createLegacyBlock(), 3);
         }
      }

      return result;
   }
}

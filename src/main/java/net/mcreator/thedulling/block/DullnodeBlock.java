package net.mcreator.thedulling.block;

import net.mcreator.thedulling.init.ThedullingModItems;
import net.mcreator.thedulling.world.DullingWorldData;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraftforge.registries.ForgeRegistries;

public class DullnodeBlock extends Block {
   private static final int HEARTBEAT_MIN_TICKS = 80;
   private static final int HEARTBEAT_JITTER_TICKS = 40;
   private static final ResourceLocation NODE_HEARTBEAT_SOUND = ResourceLocation.fromNamespaceAndPath("thedulling", "node_heartbeat");

   public DullnodeBlock() {
      super(Properties.of().sound(SoundType.LODESTONE).strength(25.0F, 300.0F).requiresCorrectToolForDrops());
   }

   public int getLightBlock(BlockState state, BlockGetter worldIn, BlockPos pos) {
      return 15;
   }

   public void spawnAfterBreak(BlockState state, ServerLevel level, BlockPos pos, ItemStack tool, boolean dropExperience) {
      super.spawnAfterBreak(state, level, pos, tool, dropExperience);
      if (!state.requiresCorrectToolForDrops() || tool.isCorrectToolForDrops(state)) {
         popResource(level, pos, new ItemStack((ItemLike)ThedullingModItems.NODE_CORE.get()));
      }
   }

   public void onPlace(BlockState blockstate, Level world, BlockPos pos, BlockState oldState, boolean moving) {
      super.onPlace(blockstate, world, pos, oldState, moving);
      if (!world.isClientSide && world instanceof ServerLevel serverLevel) {
         DullingWorldData.get(serverLevel).onBlockChanged(serverLevel, pos, oldState, blockstate);
         scheduleHeartbeat(serverLevel, pos);
      }
   }

   public void onRemove(BlockState state, Level world, BlockPos pos, BlockState newState, boolean moving) {
      if (!world.isClientSide && world instanceof ServerLevel serverLevel && state.getBlock() != newState.getBlock()) {
         DullingWorldData.get(serverLevel).onBlockChanged(serverLevel, pos, state, newState);
      }

      super.onRemove(state, world, pos, newState, moving);
   }

   public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
      if (level.getBlockState(pos).getBlock() == this) {
         DullingWorldData.get(level).onDullnodeHeartbeat(level, pos);
         SoundEvent sound = (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(NODE_HEARTBEAT_SOUND);
         if (sound != null) {
            float pitch = 0.85F + random.nextFloat() * 0.3F;
            level.playSound(null, pos, sound, SoundSource.BLOCKS, 3.0F, pitch);
         }

         scheduleHeartbeat(level, pos);
      }
   }

   private static void scheduleHeartbeat(ServerLevel level, BlockPos pos) {
      if (level.getBlockState(pos).getBlock() instanceof DullnodeBlock block) {
         int var4 = 80 + level.random.nextInt(41);
         level.scheduleTick(pos, block, var4);
      }
   }
}

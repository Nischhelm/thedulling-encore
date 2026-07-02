package net.mcreator.thedullingmixin;

import net.mcreator.thedulling.world.DullingWorldData;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin({LevelChunk.class})
public abstract class LevelChunkMixin {
   @Shadow
   @Final
   private Level level;

   @Inject(
      method = {"setBlockState(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;Z)Lnet/minecraft/world/level/block/state/BlockState;"},
      at = {@At("RETURN")}
   )
   private void thedulling$trackDullingBlockChanges(BlockPos pos, BlockState newState, boolean isMoving, CallbackInfoReturnable<BlockState> cir) {
      if (this.level instanceof ServerLevel serverLevel) {
         BlockState oldState = (BlockState)cir.getReturnValue();
         if (oldState != null) {
            if (oldState != newState) {
               DullingWorldData.get(serverLevel).onBlockChanged(serverLevel, pos, oldState, newState);
            }
         }
      }
   }
}

package net.mcreator.thedullingmixin;

import net.mcreator.thedulling.init.ThedullingModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.TntBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({TntBlock.class})
public class MegaTntTntBlockMixin {
   private static final String MEGA_TAG = "thedulling_mega_tnt";

   @Inject(
      method = {"explode(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/entity/LivingEntity;)V"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private static void thedulling$explode_tagged(Level level, BlockPos pos, LivingEntity igniter, CallbackInfo ci) {
      BlockState state = level.getBlockState(pos);
      if (state.is((Block)ThedullingModBlocks.MEGA_TNT.get())) {
         if (!level.isClientSide) {
            level.removeBlock(pos, false);
            PrimedTnt tnt = new PrimedTnt(level, (double)pos.getX() + 0.5, (double)pos.getY(), (double)pos.getZ() + 0.5, igniter);
            int f = tnt.getFuse();
            tnt.setFuse(level.random.nextInt(f / 4) + f / 8);
            tnt.getPersistentData().putBoolean("thedulling_mega_tnt", true);
            level.addFreshEntity(tnt);
            level.playSound(null, tnt.getX(), tnt.getY(), tnt.getZ(), SoundEvents.TNT_PRIMED, SoundSource.BLOCKS, 1.0F, 1.0F);
            level.gameEvent(igniter, GameEvent.PRIME_FUSE, pos);
         }

         ci.cancel();
      }
   }

   @Inject(
      method = {"explode(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;)V"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private static void thedulling$explode_tagged_noigniter(Level level, BlockPos pos, CallbackInfo ci) {
      BlockState state = level.getBlockState(pos);
      if (state.is((Block)ThedullingModBlocks.MEGA_TNT.get())) {
         if (!level.isClientSide) {
            level.removeBlock(pos, false);
            PrimedTnt tnt = new PrimedTnt(level, (double)pos.getX() + 0.5, (double)pos.getY(), (double)pos.getZ() + 0.5, null);
            int f = tnt.getFuse();
            tnt.setFuse(level.random.nextInt(f / 4) + f / 8);
            tnt.getPersistentData().putBoolean("thedulling_mega_tnt", true);
            level.addFreshEntity(tnt);
            level.playSound(null, tnt.getX(), tnt.getY(), tnt.getZ(), SoundEvents.TNT_PRIMED, SoundSource.BLOCKS, 1.0F, 1.0F);
            level.gameEvent(null, GameEvent.PRIME_FUSE, pos);
         }

         ci.cancel();
      }
   }

   @Inject(
      method = {"wasExploded(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/Explosion;)V"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void thedulling$wasExploded_tag(Level level, BlockPos pos, Explosion explosion, CallbackInfo ci) {
      Object self = this;
      TntBlock tnt = (TntBlock)self;
      if (tnt == ThedullingModBlocks.MEGA_TNT.get()) {
         if (!level.isClientSide()) {
            level.removeBlock(pos, false);
            Entity src = explosion.getIndirectSourceEntity();
            LivingEntity igniter = src instanceof LivingEntity le ? le : null;
            PrimedTnt tntp = new PrimedTnt(level, (double)pos.getX() + 0.5, (double)pos.getY(), (double)pos.getZ() + 0.5, igniter);
            int f = tntp.getFuse();
            tntp.setFuse(level.random.nextInt(f / 4) + f / 8);
            tntp.getPersistentData().putBoolean("thedulling_mega_tnt", true);
            level.addFreshEntity(tntp);
            level.playSound(null, tntp.getX(), tntp.getY(), tntp.getZ(), SoundEvents.TNT_PRIMED, SoundSource.BLOCKS, 1.0F, 1.0F);
            level.gameEvent(igniter, GameEvent.PRIME_FUSE, pos);
         }

         ci.cancel();
      }
   }
}

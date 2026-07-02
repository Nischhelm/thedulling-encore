package net.mcreator.thedullingmixin;

import net.mcreator.thedulling.DeadFoliageState;
import net.mcreator.thedulling.OverworldBiomeCache;
import net.mcreator.thedulling.SnowstormState;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biome.Precipitation;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin({Biome.class})
public abstract class SnowstormBiomeMixin {
   private boolean thedulling$isOverworldBiome() {
      Object self = this;
      return OverworldBiomeCache.isOverworldBiome((Biome) self);
   }

   @Inject(
      method = {"hasPrecipitation"},
      at = {@At("RETURN")},
      cancellable = true
   )
   private void thedulling$forceHasPrecipitation(CallbackInfoReturnable<Boolean> cir) {
      Object self = (Object)this;
      if (SnowstormState.isActive() && OverworldBiomeCache.isOverworldBiome((Biome)self)) {
         cir.setReturnValue(true);
      }
   }

   @Inject(
      method = {"getPrecipitationAt"},
      at = {@At("RETURN")},
      cancellable = true
   )
   private void thedulling$forceSnowEverywhere(BlockPos pos, CallbackInfoReturnable<Precipitation> cir) {
      Object self = this;
      if (SnowstormState.isActive() && OverworldBiomeCache.isOverworldBiome((Biome)self)) {
         cir.setReturnValue(Precipitation.SNOW);
      }
   }

   @Inject(
      method = {"coldEnoughToSnow"},
      at = {@At("RETURN")},
      cancellable = true
   )
   private void thedulling$forceColdEverywhere(BlockPos pos, CallbackInfoReturnable<Boolean> cir) {
      Object self = this;
      if (SnowstormState.isActive() && OverworldBiomeCache.isOverworldBiome((Biome)self)) {
         cir.setReturnValue(true);
      }
   }

   @Inject(
      method = {"warmEnoughToRain"},
      at = {@At("RETURN")},
      cancellable = true
   )
   private void thedulling$forceNotWarmEnoughToRain(BlockPos pos, CallbackInfoReturnable<Boolean> cir) {
      Object self = this;
      if (SnowstormState.isActive() && OverworldBiomeCache.isOverworldBiome((Biome)self)) {
         cir.setReturnValue(false);
      }
   }

   @Inject(
      method = {"shouldFreeze(Lnet/minecraft/world/level/LevelReader;Lnet/minecraft/core/BlockPos;)Z"},
      at = {@At("RETURN")},
      cancellable = true
   )
   private void thedulling$forceShouldFreezeOnlyWater(LevelReader level, BlockPos pos, CallbackInfoReturnable<Boolean> cir) {
      if (SnowstormState.isActive()) {
         if (this.thedulling$isOverworldBiome()) {
            cir.setReturnValue(isFreezableWater(level, pos));
         }
      }
   }

   @Inject(
      method = {"shouldFreeze(Lnet/minecraft/world/level/LevelReader;Lnet/minecraft/core/BlockPos;Z)Z"},
      at = {@At("RETURN")},
      cancellable = true
   )
   private void thedulling$forceShouldFreezeOnlyWater2(LevelReader level, BlockPos pos, boolean doWaterCheck, CallbackInfoReturnable<Boolean> cir) {
      if (SnowstormState.isActive()) {
         if (this.thedulling$isOverworldBiome()) {
            cir.setReturnValue(isFreezableWater(level, pos));
         }
      }
   }

   private static boolean isFreezableWater(LevelReader level, BlockPos pos) {
      BlockState state = level.getBlockState(pos);
      return state.is(Blocks.WATER) && state.getFluidState().is(FluidTags.WATER);
   }

   @Inject(
      method = {"getGrassColor"},
      at = {@At("RETURN")},
      cancellable = true
   )
   private void thedulling$deadGrass(double x, double z, CallbackInfoReturnable<Integer> cir) {
      if (DeadFoliageState.isActive()) {
         if (this.thedulling$isOverworldBiome()) {
            int original = (Integer)cir.getReturnValue();
            cir.setReturnValue(thedulling$tintDead(original));
         }
      }
   }

   @Inject(
      method = {"getFoliageColor"},
      at = {@At("RETURN")},
      cancellable = true
   )
   private void thedulling$deadFoliage(CallbackInfoReturnable<Integer> cir) {
      if (DeadFoliageState.isActive()) {
         if (this.thedulling$isOverworldBiome()) {
            int original = (Integer)cir.getReturnValue();
            cir.setReturnValue(thedulling$tintDead(original));
         }
      }
   }

   private static int thedulling$tintDead(int rgb) {
      int r = rgb >> 16 & 0xFF;
      int g = rgb >> 8 & 0xFF;
      int b = rgb & 0xFF;
      float rf = (float)r / 255.0F;
      float gf = (float)g / 255.0F;
      float bf = (float)b / 255.0F;
      float gray = (rf + gf + bf) / 3.0F;
      float deadR = gray * 0.6F + 0.25F;
      float deadG = gray * 0.55F + 0.18F;
      float deadB = gray * 0.45F + 0.1F;
      int nr = (int)(Math.min(1.0F, deadR) * 255.0F);
      int ng = (int)(Math.min(1.0F, deadG) * 255.0F);
      int nb = (int)(Math.min(1.0F, deadB) * 255.0F);
      return nr << 16 | ng << 8 | nb;
   }
}

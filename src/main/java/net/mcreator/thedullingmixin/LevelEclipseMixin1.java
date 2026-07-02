package net.mcreator.thedullingmixin;

import net.mcreator.thedulling.DullingEclipseState;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;

@Mixin({Level.class})
public abstract class LevelEclipseMixin1 {
   public int getMaxLocalRawBrightness(BlockPos pos) {
      Object self = this;
      Level level = (Level)self;
      int original = level.getLightEngine().getRawBrightness(pos, level.getSkyDarken());
      if (!DullingEclipseState.shouldClamp(level)) {
         return original;
      } else {
         int maxBrightness = 7;
         return Math.min(original, maxBrightness);
      }
   }

   public int getMaxLocalRawBrightness(BlockPos pos, int ambientDarkness) {
      Object self = this;
      Level level = (Level)self;
      int original = level.getLightEngine().getRawBrightness(pos, ambientDarkness);
      if (!DullingEclipseState.shouldClamp(level)) {
         return original;
      } else {
         int maxBrightness = 7;
         return Math.min(original, maxBrightness);
      }
   }
}

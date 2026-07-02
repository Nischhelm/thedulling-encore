package net.mcreator.thedulling.procedures;

import net.mcreator.thedulling.init.ThedullingModParticleTypes;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.LevelAccessor;

public class DarkCauldronOnEntityTickUpdateProcedure {
   public static void execute(LevelAccessor world, double x, double y, double z) {
      double particleRadius = 0.0;
      double particleAmount = 0.0;
      particleAmount = 1.0;
      particleRadius = 1.5;

      for (int index0 = 0; index0 < (int)particleAmount; index0++) {
         world.addParticle(
            (SimpleParticleType)ThedullingModParticleTypes.YVXZPARTICLE.get(),
            x + 0.0 + Mth.nextDouble(RandomSource.create(), -1.0, 1.0) * particleRadius,
            y + 0.0 + Mth.nextDouble(RandomSource.create(), -1.0, 1.0) * particleRadius,
            z + 0.0 + Mth.nextDouble(RandomSource.create(), -1.0, 1.0) * particleRadius,
            Mth.nextDouble(RandomSource.create(), -0.001, 0.001),
            Mth.nextDouble(RandomSource.create(), -0.001, 0.001),
            Mth.nextDouble(RandomSource.create(), -0.001, 0.001)
         );
      }
   }
}

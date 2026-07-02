package net.mcreator.thedulling.potion;

import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.Level.ExplosionInteraction;

public class ReactiveMobEffect extends MobEffect {
   private static final double BASE_RATE_PER_SEC = 0.5;
   private static final double RATE_PER_LEVEL = 0.75;

   public ReactiveMobEffect() {
      super(MobEffectCategory.HARMFUL, 16750848);
   }

   public boolean isDurationEffectTick(int duration, int amplifier) {
      return true;
   }

   public void applyEffectTick(LivingEntity entity, int amplifier) {
      Level level = entity.level();
      if (!level.isClientSide) {
         RandomSource rng = entity.getRandom();
         double lambdaPerSec = 0.5 + 0.75 * (double)Math.max(amplifier, 0);
         double meanPerTick = lambdaPerSec / 20.0;
         int events = samplePoisson(meanPerTick, rng);

         for (int i = 0; i < events; i++) {
            double dx;
            double dy;
            double dz;
            do {
               dx = rng.nextDouble() * 2.0 - 1.0;
               dy = rng.nextDouble() * 2.0 - 1.0;
               dz = rng.nextDouble() * 2.0 - 1.0;
            } while (dx * dx + dy * dy + dz * dz > 1.0);

            double x = entity.getX() + dx;
            double y = entity.getY() + (double)entity.getBbHeight() * 0.5 + dy;
            double z = entity.getZ() + dz;
            float power = (float)(1 + rng.nextInt(3));
            level.explode(null, x, y, z, power, ExplosionInteraction.MOB);
         }
      }
   }

   private static int samplePoisson(double mean, RandomSource rng) {
      if (mean <= 0.0) {
         return 0;
      } else {
         double L = Math.exp(-mean);
         int k = 0;
         double p = 1.0;

         do {
            k++;
            p *= rng.nextDouble();
         } while (p > L);

         return k - 1;
      }
   }
}

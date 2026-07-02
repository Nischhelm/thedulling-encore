package net.mcreator.thedulling.potion;

import java.util.ArrayList;
import java.util.List;
import net.mcreator.thedulling.init.ThedullingModParticleTypes;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public class BleedingMobEffect extends MobEffect {
   public BleedingMobEffect() {
      super(MobEffectCategory.HARMFUL, -10747898);
   }

   public void applyEffectTick(LivingEntity entity, int amplifier) {
      if (entity.level() instanceof ServerLevel level) {
         if ((entity.tickCount & 1) == 0) {
            double x = entity.getX();
            double y = entity.getY() + (double)entity.getBbHeight() * 0.5;
            double z = entity.getZ();
            int particleCount = 2 + amplifier;

            for (int i = 0; i < particleCount; i++) {
               double angle = level.random.nextDouble() * (Math.PI * 2);
               double horizontalSpeed = 0.2 + level.random.nextDouble() * 0.18 + (double)amplifier * 0.03;
               double vx = Math.cos(angle) * horizontalSpeed;
               double vy = (level.random.nextDouble() - 0.5) * 0.04;
               double vz = Math.sin(angle) * horizontalSpeed;
               level.sendParticles((SimpleParticleType)ThedullingModParticleTypes.BLOOD.get(), x, y, z, 0, vx, vy, vz, 1.0);
            }
         }
      }
   }

   public List<ItemStack> getCurativeItems() {
      ArrayList<ItemStack> cures = new ArrayList<>();
      cures.add(new ItemStack(Items.TOTEM_OF_UNDYING));
      return cures;
   }

   public boolean isDurationEffectTick(int duration, int amplifier) {
      return true;
   }
}

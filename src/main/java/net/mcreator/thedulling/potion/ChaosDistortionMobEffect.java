package net.mcreator.thedulling.potion;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;

public class ChaosDistortionMobEffect extends MobEffect {
   private static final String NBT_NEXT_TP_TICK = "thedulling_chaosdist_next";

   public ChaosDistortionMobEffect() {
      super(MobEffectCategory.HARMFUL, 268221628);
   }

   public boolean isDurationEffectTick(int duration, int amplifier) {
      return true;
   }

   public void applyEffectTick(LivingEntity entity, int amplifier) {
      if (!entity.level().isClientSide) {
         ServerLevel level = (ServerLevel)entity.level();
         long now = level.getGameTime();
         CompoundTag tag = entity.getPersistentData();
         long next = tag.getLong("thedulling_chaosdist_next");
         if (now >= next) {
            RandomSource rng = entity.getRandom();
            double ox = rng.nextDouble() * 2.0 - 1.0;
            double oy = rng.nextDouble() * 2.0 - 1.0;
            double oz = rng.nextDouble() * 2.0 - 1.0;
            double nx = entity.getX() + ox;
            double ny = Mth.clamp(entity.getY() + oy, (double)level.getMinBuildHeight(), (double)(level.getMaxBuildHeight() - 1));
            double nz = entity.getZ() + oz;
            if (entity instanceof ServerPlayer sp) {
               sp.teleportTo(level, nx, ny, nz, sp.getYRot(), sp.getXRot());
            } else {
               entity.teleportTo(nx, ny, nz);
            }

            float pitch = 0.95F + rng.nextFloat() * 0.1F;
            level.playSound(null, nx, ny, nz, SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1.0F, pitch);
            float dmg = 1.0F + (float)rng.nextInt(2);
            entity.hurt(entity.damageSources().magic(), dmg);
            int baseTicks = 8 + rng.nextInt(5);
            int interval = Math.max(2, baseTicks / (1 + Math.max(0, amplifier)));
            tag.putLong("thedulling_chaosdist_next", now + (long)interval);
         }
      }
   }
}

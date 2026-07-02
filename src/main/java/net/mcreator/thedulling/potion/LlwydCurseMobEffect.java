package net.mcreator.thedulling.potion;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;

public class LlwydCurseMobEffect extends MobEffect {
   private static final ResourceKey<DamageType> LLWYD_DAMAGE = ResourceKey.create(Registries.DAMAGE_TYPE, ResourceLocation.fromNamespaceAndPath("thedulling", "llwyd_damage"));

   public LlwydCurseMobEffect() {
      super(MobEffectCategory.NEUTRAL, -13851247);
   }

   public void applyEffectTick(LivingEntity entity, int amplifier) {
      if (entity.level() instanceof ServerLevel serverLevel) {
         if (entity.isAlive() && !entity.isInvulnerable()) {
            DamageSource source = new DamageSource(serverLevel.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(LLWYD_DAMAGE));
            entity.hurt(source, 1.0F);
         }
      }
   }

   public boolean isDurationEffectTick(int duration, int amplifier) {
      return duration % 4 == 0;
   }
}

package net.mcreator.thedulling.potion;

import net.mcreator.thedulling.init.ThedullingModParticleTypes;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;

public class ViralPlagueMobEffect extends MobEffect {
   private static final int BASE_DAMAGE_INTERVAL = 30;
   private static final TagKey<EntityType<?>> DULL_TAG = TagKey.create(Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath("minecraft", "dull"));

   public ViralPlagueMobEffect() {
      super(MobEffectCategory.HARMFUL, -6010188);
   }

   public void applyEffectTick(LivingEntity entity, int amplifier) {
      if (!entity.level().isClientSide) {
         MobEffectInstance selfEffect = entity.getEffect(this);
         if (selfEffect != null) {
            if (!this.isDullTagged(entity)
               && this.shouldDamageThisTick(selfEffect.getDuration(), amplifier)
               && entity.getHealth() > entity.getMaxHealth() * 0.2F) {
               entity.hurt(entity.damageSources().magic(), 1.0F);
            }

            this.spreadByContact(entity);
         }
      }
   }

   public boolean isDurationEffectTick(int duration, int amplifier) {
      return true;
   }

   private void spreadByContact(LivingEntity host) {
      ServerLevel level = (ServerLevel)host.level();
      MobEffectInstance current = host.getEffect(this);
      if (current != null && current.getDuration() > 1) {
         AABB hostBox = host.getBoundingBox();

         for (LivingEntity other : level.getEntitiesOfClass(
            LivingEntity.class,
            hostBox.inflate(0.05),
            otherx -> otherx != host && otherx.isAlive() && otherx.getBoundingBox().intersects(hostBox) && !otherx.hasEffect(this)
         )) {
            MobEffectInstance latest = host.getEffect(this);
            if (latest == null || latest.getDuration() <= 1) {
               break;
            }

            int currentDuration = latest.getDuration();
            int spreadDuration = Math.max(1, currentDuration / 2);
            other.addEffect(new MobEffectInstance(this, spreadDuration, latest.getAmplifier(), latest.isAmbient(), latest.isVisible(), latest.showIcon()));
            int extendedDuration = this.safeDoubleDuration(currentDuration);
            host.addEffect(new MobEffectInstance(this, extendedDuration, latest.getAmplifier(), latest.isAmbient(), latest.isVisible(), latest.showIcon()));
            this.spawnSpreadParticles(level, host, other);
         }
      }
   }

   private boolean shouldDamageThisTick(int duration, int amplifier) {
      int interval = 30 >> amplifier;
      return interval <= 0 || duration % interval == 0;
   }

   private boolean isDullTagged(LivingEntity entity) {
      return entity.getType().is(DULL_TAG);
   }

   private int safeDoubleDuration(int duration) {
      long doubled = (long)duration * 2L;
      return (int)Math.min(2147483647L, doubled);
   }

   private void spawnSpreadParticles(ServerLevel level, LivingEntity host, LivingEntity target) {
      double x = (host.getX() + target.getX()) * 0.5;
      double y = (host.getY(0.5) + target.getY(0.5)) * 0.5;
      double z = (host.getZ() + target.getZ()) * 0.5;
      level.sendParticles((SimpleParticleType)ThedullingModParticleTypes.PLAGUE_SPORE.get(), x, y, z, 8, 0.18, 0.18, 0.18, 0.01);
      level.sendParticles(ParticleTypes.MYCELIUM, x, y, z, 8, 0.18, 0.18, 0.18, 0.01);
   }
}

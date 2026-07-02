package net.mcreator.thedulling.init;

import net.mcreator.thedulling.client.particle.BloodParticle;
import net.mcreator.thedulling.client.particle.BoneParticleParticle;
import net.mcreator.thedulling.client.particle.ClockParticleParticle;
import net.mcreator.thedulling.client.particle.CondemnParticle;
import net.mcreator.thedulling.client.particle.DrifterwarpParticle;
import net.mcreator.thedulling.client.particle.EffectParticle;
import net.mcreator.thedulling.client.particle.EnragementParticle;
import net.mcreator.thedulling.client.particle.EyeParticle;
import net.mcreator.thedulling.client.particle.FrostWaveParticle;
import net.mcreator.thedulling.client.particle.PlagueSporeParticle;
import net.mcreator.thedulling.client.particle.RippleParticle;
import net.mcreator.thedulling.client.particle.RubbleParticle;
import net.mcreator.thedulling.client.particle.WyrdParticleParticle;
import net.mcreator.thedulling.client.particle.YVXZPARTICLEParticle;
import net.minecraft.core.particles.ParticleType;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterParticleProvidersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   bus = Bus.MOD,
   value = {Dist.CLIENT}
)
public class ThedullingModParticles {
   @SubscribeEvent
   public static void registerParticles(RegisterParticleProvidersEvent event) {
      event.registerSpriteSet((ParticleType)ThedullingModParticleTypes.YVXZPARTICLE.get(), YVXZPARTICLEParticle::provider);
      event.registerSpriteSet((ParticleType)ThedullingModParticleTypes.WYRD_PARTICLE.get(), WyrdParticleParticle::provider);
      event.registerSpriteSet((ParticleType)ThedullingModParticleTypes.EYE.get(), EyeParticle::provider);
      event.registerSpriteSet((ParticleType)ThedullingModParticleTypes.CONDEMN.get(), CondemnParticle::provider);
      event.registerSpriteSet((ParticleType)ThedullingModParticleTypes.BLOOD.get(), BloodParticle::provider);
      event.registerSpriteSet((ParticleType)ThedullingModParticleTypes.PLAGUE_SPORE.get(), PlagueSporeParticle::provider);
      event.registerSpriteSet((ParticleType)ThedullingModParticleTypes.FROST_WAVE.get(), FrostWaveParticle::provider);
      event.registerSpriteSet((ParticleType)ThedullingModParticleTypes.EFFECT.get(), EffectParticle::provider);
      event.registerSpriteSet((ParticleType)ThedullingModParticleTypes.BONE_PARTICLE.get(), BoneParticleParticle::provider);
      event.registerSpriteSet((ParticleType)ThedullingModParticleTypes.RIPPLE.get(), RippleParticle::provider);
      event.registerSpriteSet((ParticleType)ThedullingModParticleTypes.RUBBLE.get(), RubbleParticle::provider);
      event.registerSpriteSet((ParticleType)ThedullingModParticleTypes.CLOCK_PARTICLE.get(), ClockParticleParticle::provider);
      event.registerSpriteSet((ParticleType)ThedullingModParticleTypes.ENRAGEMENT.get(), EnragementParticle::provider);
      event.registerSpriteSet((ParticleType)ThedullingModParticleTypes.DRIFTERWARP.get(), DrifterwarpParticle::provider);
   }
}

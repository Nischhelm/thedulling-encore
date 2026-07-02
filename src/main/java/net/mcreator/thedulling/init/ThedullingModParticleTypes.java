package net.mcreator.thedulling.init;

import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ThedullingModParticleTypes {
   public static final DeferredRegister<ParticleType<?>> REGISTRY = DeferredRegister.create(ForgeRegistries.PARTICLE_TYPES, "thedulling");
   public static final RegistryObject<SimpleParticleType> YVXZPARTICLE = REGISTRY.register("yvxzparticle", () -> new SimpleParticleType(true));
   public static final RegistryObject<SimpleParticleType> WYRD_PARTICLE = REGISTRY.register("wyrd_particle", () -> new SimpleParticleType(true));
   public static final RegistryObject<SimpleParticleType> EYE = REGISTRY.register("eye", () -> new SimpleParticleType(true));
   public static final RegistryObject<SimpleParticleType> CONDEMN = REGISTRY.register("condemn", () -> new SimpleParticleType(true));
   public static final RegistryObject<SimpleParticleType> BLOOD = REGISTRY.register("blood", () -> new SimpleParticleType(false));
   public static final RegistryObject<SimpleParticleType> PLAGUE_SPORE = REGISTRY.register("plague_spore", () -> new SimpleParticleType(false));
   public static final RegistryObject<SimpleParticleType> FROST_WAVE = REGISTRY.register("frost_wave", () -> new SimpleParticleType(true));
   public static final RegistryObject<SimpleParticleType> EFFECT = REGISTRY.register("effect", () -> new SimpleParticleType(true));
   public static final RegistryObject<SimpleParticleType> BONE_PARTICLE = REGISTRY.register("bone_particle", () -> new SimpleParticleType(false));
   public static final RegistryObject<SimpleParticleType> RIPPLE = REGISTRY.register("ripple", () -> new SimpleParticleType(true));
   public static final RegistryObject<SimpleParticleType> RUBBLE = REGISTRY.register("rubble", () -> new SimpleParticleType(true));
   public static final RegistryObject<SimpleParticleType> CLOCK_PARTICLE = REGISTRY.register("clock_particle", () -> new SimpleParticleType(true));
   public static final RegistryObject<SimpleParticleType> ENRAGEMENT = REGISTRY.register("enragement", () -> new SimpleParticleType(true));
   public static final RegistryObject<SimpleParticleType> DRIFTERWARP = REGISTRY.register("drifterwarp", () -> new SimpleParticleType(true));
}

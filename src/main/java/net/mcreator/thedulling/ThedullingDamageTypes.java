package net.mcreator.thedulling;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.level.Level;

public final class ThedullingDamageTypes {
   public static final ResourceKey<DamageType> RADIATION = ResourceKey.create(Registries.DAMAGE_TYPE, ResourceLocation.fromNamespaceAndPath("thedulling", "radiation"));
   public static final ResourceKey<DamageType> SWEEPING_STORM_RADIAL = ResourceKey.create(
      Registries.DAMAGE_TYPE, ResourceLocation.fromNamespaceAndPath("thedulling", "sweeping_storm_radial")
   );
   public static final ResourceKey<DamageType> CONDEMNING = ResourceKey.create(Registries.DAMAGE_TYPE, ResourceLocation.fromNamespaceAndPath("thedulling", "condemning"));

   private ThedullingDamageTypes() {
   }

   public static DamageSource source(Level level, ResourceKey<DamageType> key) {
      return new DamageSource(level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(key));
   }

   public static DamageSource condemning(Level level) {
      return source(level, CONDEMNING);
   }

   public static DamageSource radiation(Level level) {
      return source(level, RADIATION);
   }

   public static DamageSource sweepingStormRadial(Level level) {
      return source(level, SWEEPING_STORM_RADIAL);
   }
}

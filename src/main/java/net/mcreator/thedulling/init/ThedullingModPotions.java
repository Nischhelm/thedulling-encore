package net.mcreator.thedulling.init;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ThedullingModPotions {
   public static final DeferredRegister<Potion> REGISTRY = DeferredRegister.create(ForgeRegistries.POTIONS, "thedulling");
   public static final RegistryObject<Potion> REACTIVITY = REGISTRY.register(
      "reactivity", () -> new Potion(new MobEffectInstance[]{new MobEffectInstance((MobEffect)ThedullingModMobEffects.REACTIVE.get(), 1800, 0, false, true)})
   );
   public static final RegistryObject<Potion> ANVIL = REGISTRY.register(
      "anvil", () -> new Potion(new MobEffectInstance[]{new MobEffectInstance((MobEffect)ThedullingModMobEffects.ANVIL_CURSE.get(), 1800, 0, false, true)})
   );
   public static final RegistryObject<Potion> INSULATION_POTION = REGISTRY.register(
      "insulation_potion",
      () -> new Potion(new MobEffectInstance[]{new MobEffectInstance((MobEffect)ThedullingModMobEffects.INSULATION.get(), 3600, 0, false, true)})
   );
   public static final RegistryObject<Potion> NYCTOPHOBIA_POTION = REGISTRY.register(
      "nyctophobia_potion",
      () -> new Potion(
            new MobEffectInstance[]{
               new MobEffectInstance((MobEffect)ThedullingModMobEffects.NYCTOPHOBIA.get(), 3600, 0, false, true),
               new MobEffectInstance((MobEffect)ThedullingModMobEffects.SHADOWCREEP.get(), 3600, 0, false, true)
            }
         )
   );
   public static final RegistryObject<Potion> SHADOW_SHELL_POTION = REGISTRY.register(
      "shadow_shell_potion",
      () -> new Potion(new MobEffectInstance[]{new MobEffectInstance((MobEffect)ThedullingModMobEffects.SHADOW_SHELL.get(), 3600, 0, false, true)})
   );
   public static final RegistryObject<Potion> FABLED_CONCOCTION = REGISTRY.register(
      "fabled_concoction",
      () -> new Potion(
            new MobEffectInstance[]{
               new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 7200, 1, false, true),
               new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 7200, 1, false, true),
               new MobEffectInstance(MobEffects.ABSORPTION, 7200, 1, false, true),
               new MobEffectInstance(MobEffects.LUCK, 7200, 1, false, true)
            }
         )
   );
   public static final RegistryObject<Potion> FORBIDDEN_CONCOCTION = REGISTRY.register(
      "forbidden_concoction",
      () -> new Potion(
            new MobEffectInstance[]{
               new MobEffectInstance(MobEffects.WEAKNESS, 7200, 1, false, true),
               new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 7200, 1, false, true),
               new MobEffectInstance((MobEffect)ThedullingModMobEffects.ARMOR_CRUSH.get(), 7200, 0, false, true),
               new MobEffectInstance(MobEffects.UNLUCK, 7200, 1, false, true)
            }
         )
   );
   public static final RegistryObject<Potion> CONDEMNATION_POTION = REGISTRY.register(
      "condemnation_potion",
      () -> new Potion(
            new MobEffectInstance[]{
               new MobEffectInstance((MobEffect)ThedullingModMobEffects.CONDEMNATION.get(), 3600, 0, false, false),
               new MobEffectInstance((MobEffect)ThedullingModMobEffects.PERSECUTED.get(), 3600, 0, false, false)
            }
         )
   );
   public static final RegistryObject<Potion> PLAGUE = REGISTRY.register(
      "plague", () -> new Potion(new MobEffectInstance[]{new MobEffectInstance((MobEffect)ThedullingModMobEffects.VIRAL_PLAGUE.get(), 7200, 0, false, true)})
   );
   public static final RegistryObject<Potion> MANA_REGENERATION_POTION = REGISTRY.register(
      "mana_regeneration_potion",
      () -> new Potion(new MobEffectInstance[]{new MobEffectInstance((MobEffect)ThedullingModMobEffects.MANA_REGENERATION.get(), 3600, 0, false, true)})
   );
   public static final RegistryObject<Potion> INSTANT_MANA_POTION = REGISTRY.register(
      "instant_mana_potion",
      () -> new Potion(new MobEffectInstance[]{new MobEffectInstance((MobEffect)ThedullingModMobEffects.INSTANT_MANA.get(), 3600, 0, false, true)})
   );
}

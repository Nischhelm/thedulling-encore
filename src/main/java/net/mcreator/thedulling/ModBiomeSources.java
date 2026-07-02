package net.mcreator.thedulling;

import com.mojang.serialization.Codec;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

public class ModBiomeSources {
   public static final String MODID = "thedulling";
   public static final DeferredRegister<Codec<? extends BiomeSource>> BIOME_SOURCES = DeferredRegister.create(Registries.BIOME_SOURCE, "thedulling");
   public static final RegistryObject<Codec<VerticalSplitBiomeSource>> VERTICAL_SPLIT = BIOME_SOURCES.register(
      "vertical_split", () -> VerticalSplitBiomeSource.CODEC
   );

   public static void init(IEventBus modEventBus) {
      BIOME_SOURCES.register(modEventBus);
   }
}

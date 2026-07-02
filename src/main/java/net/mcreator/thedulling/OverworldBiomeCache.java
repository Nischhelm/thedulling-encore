package net.mcreator.thedulling;

import java.util.Collections;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "thedulling",
   bus = Bus.FORGE
)
public final class OverworldBiomeCache {
   private static volatile Set<ResourceLocation> OVERWORLD_BIOMES = Collections.emptySet();
   private static volatile Registry<Biome> BIOME_REGISTRY = null;
   private static volatile boolean CLIENT_IN_OVERWORLD = false;

   private OverworldBiomeCache() {
   }

   public static void setClientInOverworld(boolean value) {
      CLIENT_IN_OVERWORLD = value;
   }

   @SubscribeEvent
   public static void onServerStarted(ServerStartedEvent event) {
      refresh(event.getServer());
   }

   public static void refresh(MinecraftServer server) {
      if (server != null) {
         ServerLevel overworld = server.getLevel(Level.OVERWORLD);
         if (overworld != null) {
            BIOME_REGISTRY = overworld.registryAccess().registryOrThrow(Registries.BIOME);
            Set<ResourceLocation> set = new HashSet<>();

            for (Holder<Biome> holder : overworld.getChunkSource().getGenerator().getBiomeSource().possibleBiomes()) {
               holder.unwrapKey().ifPresent(key -> set.add(key.location()));
            }

            OVERWORLD_BIOMES = Collections.unmodifiableSet(set);
         }
      }
   }

   public static boolean isOverworldBiome(Biome biome) {
      if (biome == null) {
         return false;
      } else {
         Registry<Biome> reg = BIOME_REGISTRY;
         if (reg == null) {
            return CLIENT_IN_OVERWORLD;
         } else {
            ResourceLocation id = reg.getKey(biome);
            return id == null ? false : OVERWORLD_BIOMES.contains(id);
         }
      }
   }
}

package net.mcreator.thedulling.client;

import java.util.Optional;
import net.mcreator.thedulling.client.sounds.DullingChunkAmbientSoundInstance;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.biome.Biome;

public class DullingClientData {
   private static boolean inDullingChunk = false;
   private static DullingChunkAmbientSoundInstance ambientInstance = null;
   private static final ResourceLocation BIOME_BLOOMING_DULLING = ResourceLocation.fromNamespaceAndPath("thedulling", "blooming_dulling");
   private static final ResourceLocation BIOME_GORESCAPE = ResourceLocation.fromNamespaceAndPath("thedulling", "gorescape");
   private static final ResourceLocation BIOME_LOST_EXPANSE = ResourceLocation.fromNamespaceAndPath("thedulling", "lost_expanse");
   private static final ResourceLocation BIOME_FORLORN_GROWTH = ResourceLocation.fromNamespaceAndPath("thedulling", "forlorn_growth");
   private static final ResourceLocation BIOME_SHATTERED_CRAGS = ResourceLocation.fromNamespaceAndPath("thedulling", "shattered_crags");
   private static final ResourceLocation BIOME_ARCANE_ABYSS = ResourceLocation.fromNamespaceAndPath("thedulling", "arcane_abyss");
   private static final ResourceLocation BIOME_SANDS_OF_DESOLATION = ResourceLocation.fromNamespaceAndPath("thedulling", "sands_of_desolation");

   public static boolean shouldPlayChunkAmbience() {
      Minecraft mc = Minecraft.getInstance();
      return mc != null && mc.player != null && mc.level != null ? inDullingChunk && !isExcludedAmbientBiome(mc) : false;
   }

   private static boolean isExcludedAmbientBiome(Minecraft mc) {
      BlockPos pos = mc.player.blockPosition();
      Holder<Biome> holder = mc.level.getBiome(pos);
      Optional<ResourceKey<Biome>> keyOpt = holder.unwrapKey();
      if (keyOpt.isEmpty()) {
         return false;
      } else {
         ResourceLocation id = keyOpt.get().location();
         return id.equals(BIOME_BLOOMING_DULLING)
            || id.equals(BIOME_GORESCAPE)
            || id.equals(BIOME_LOST_EXPANSE)
            || id.equals(BIOME_FORLORN_GROWTH)
            || id.equals(BIOME_SHATTERED_CRAGS)
            || id.equals(BIOME_ARCANE_ABYSS)
            || id.equals(BIOME_SANDS_OF_DESOLATION);
      }
   }

   public static void setInDullingChunk(boolean value) {
      Minecraft mc = Minecraft.getInstance();
      if (mc != null) {
         mc.execute(() -> {
            if (inDullingChunk == value) {
               if (shouldPlayChunkAmbience()) {
                  startAmbient(mc);
               } else {
                  stopAmbient(mc);
               }
            } else {
               inDullingChunk = value;
               if (shouldPlayChunkAmbience()) {
                  startAmbient(mc);
               } else {
                  stopAmbient(mc);
               }
            }
         });
      }
   }

   public static void clientTickFailsafe() {
      Minecraft mc = Minecraft.getInstance();
      if (mc != null) {
         if (mc.player != null && mc.level != null) {
            boolean shouldPlay = shouldPlayChunkAmbience();
            if (!shouldPlay && ambientInstance != null) {
               stopAmbient(mc);
            }

            if (shouldPlay && ambientInstance == null) {
               startAmbient(mc);
            }
         } else {
            stopAmbient(mc);
            inDullingChunk = false;
         }
      }
   }

   private static void startAmbient(Minecraft mc) {
      if (ambientInstance == null) {
         ambientInstance = new DullingChunkAmbientSoundInstance();
         mc.getSoundManager().play(ambientInstance);
      }
   }

   private static void stopAmbient(Minecraft mc) {
      if (ambientInstance != null) {
         mc.getSoundManager().stop(ambientInstance);
         ambientInstance = null;
      }
   }

   public static boolean isInDullingChunk() {
      return inDullingChunk;
   }
}

package net.mcreator.thedulling;

import net.mcreator.thedulling.init.ThedullingModMobEffects;
import net.mcreator.thedulling.world.DullingWorldData;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.PlayerTickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   bus = Bus.FORGE
)
public class DullingChunkPlayerEffectHandler {
   private static final String TAG_WAS_IN_DULLING = "thedulling_was_in_dulling_chunk";

   @SubscribeEvent(
      priority = EventPriority.NORMAL
   )
   public static void onPlayerTick(PlayerTickEvent event) {
      if (event.phase == Phase.END) {
         if (event.player instanceof ServerPlayer player) {
            if (player.level() instanceof ServerLevel level) {
               if (!level.dimension().equals(Level.OVERWORLD)) {
                  setWasInDulling(player, false);
               } else {
                  DullingWorldData data;
                  try {
                     data = DullingWorldData.get(level);
                  } catch (IllegalStateException var6) {
                     return;
                  }

                  ChunkPos chunkPos = new ChunkPos(player.blockPosition());
                  boolean inDulling = data.isChunkDulling(chunkPos);
                  setWasInDulling(player, inDulling);
               }
            }
         }
      }
   }

   private static boolean getWasInDulling(ServerPlayer player) {
      CompoundTag tag = player.getPersistentData();
      return tag.getBoolean("thedulling_was_in_dulling_chunk");
   }

   private static void setWasInDulling(ServerPlayer player, boolean value) {
      CompoundTag tag = player.getPersistentData();
      tag.putBoolean("thedulling_was_in_dulling_chunk", value);
   }

   private static void applyShadowcreep(ServerPlayer player) {
      player.addEffect(new MobEffectInstance((MobEffect)ThedullingModMobEffects.SHADOWCREEP.get(), Integer.MAX_VALUE, 0, false, false, false));
   }

   private static void clearShadowcreep(ServerPlayer player) {
      player.removeEffect((MobEffect)ThedullingModMobEffects.SHADOWCREEP.get());
   }
}

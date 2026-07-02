package net.mcreator.thedulling;

import net.mcreator.thedulling.network.SpireBeaconS2CPacket;
import net.mcreator.thedulling.world.DullingWorldData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerChangedDimensionEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerRespawnEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "thedulling",
   bus = Bus.FORGE
)
public final class SpireBeaconSyncEvents {
   private SpireBeaconSyncEvents() {
   }

   @SubscribeEvent
   public static void onLogin(PlayerLoggedInEvent event) {
      if (event.getEntity() instanceof ServerPlayer player) {
         sync(player);
      }
   }

   @SubscribeEvent
   public static void onChangedDimension(PlayerChangedDimensionEvent event) {
      if (event.getEntity() instanceof ServerPlayer player) {
         sync(player);
      }
   }

   @SubscribeEvent
   public static void onRespawn(PlayerRespawnEvent event) {
      if (event.getEntity() instanceof ServerPlayer player) {
         sync(player);
      }
   }

   private static void sync(ServerPlayer player) {
      if (player.server != null) {
         ServerLevel overworld = player.server.getLevel(Level.OVERWORLD);
         if (overworld != null) {
            DullingWorldData data = DullingWorldData.get(overworld);
            SpireBeaconS2CPacket.syncTo(player, data);
         }
      }
   }
}

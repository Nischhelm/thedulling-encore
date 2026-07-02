package net.mcreator.thedulling;

import net.mcreator.thedulling.init.ThedullingModGameRules;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.server.ServerLifecycleHooks;

@EventBusSubscriber(
   modid = "thedulling"
)
public final class TransparentPortalsRuleSyncEvents {
   private static int tickCounter = 0;
   private static Boolean lastSyncedValue = null;

   private TransparentPortalsRuleSyncEvents() {
   }

   @SubscribeEvent
   public static void onPlayerLoggedIn(PlayerLoggedInEvent event) {
      if (event.getEntity() instanceof ServerPlayer player) {
         syncToPlayer(player);
      }
   }

   @SubscribeEvent
   public static void onServerTick(ServerTickEvent event) {
      if (event.phase == Phase.END) {
         tickCounter++;
         if (tickCounter >= 20) {
            tickCounter = 0;
            MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
            if (server != null && server.overworld() != null) {
               boolean enabled = server.overworld().getGameRules().getBoolean(ThedullingModGameRules.TRANSPARENTPORTALS);
               if (lastSyncedValue == null || lastSyncedValue != enabled) {
                  lastSyncedValue = enabled;
                  DullingNetwork.CHANNEL.send(PacketDistributor.ALL.noArg(), new TransparentPortalsRuleSyncS2CPacket(enabled));
               }
            }
         }
      }
   }

   private static void syncToPlayer(ServerPlayer player) {
      if (player != null && player.server != null && player.server.overworld() != null) {
         boolean enabled = player.server.overworld().getGameRules().getBoolean(ThedullingModGameRules.TRANSPARENTPORTALS);
         DullingNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new TransparentPortalsRuleSyncS2CPacket(enabled));
      }
   }
}

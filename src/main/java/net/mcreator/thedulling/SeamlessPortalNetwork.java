package net.mcreator.thedulling;

import java.util.ArrayList;
import java.util.List;
import java.util.Map.Entry;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

public final class SeamlessPortalNetwork {
   private static final String PROTOCOL_VERSION = "1";
   public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
      ResourceLocation.fromNamespaceAndPath("thedulling", "seamless_portals"), () -> "1", "1"::equals, "1"::equals
   );
   private static int packetId = 0;
   private static boolean registered = false;

   private SeamlessPortalNetwork() {
   }

   public static void register() {
      if (!registered) {
         CHANNEL.registerMessage(
            packetId++,
            SeamlessPortalSyncS2CPacket.class,
            SeamlessPortalSyncS2CPacket::encode,
            SeamlessPortalSyncS2CPacket::decode,
            SeamlessPortalSyncS2CPacket::handle
         );
         registered = true;
      }
   }

   public static void syncToPlayer(ServerPlayer player) {
      if (player != null && player.server != null) {
         SeamlessPortalData data = SeamlessPortalData.get(player.server);
         ResourceLocation dimension = player.serverLevel().dimension().location();
         List<SeamlessPortalClientCache.ClientLink> links = new ArrayList<>();

         for (Entry<SeamlessPortalData.PortalRef, SeamlessPortalData.PortalRef> entry : data.linksInDimension(dimension)) {
            links.add(new SeamlessPortalClientCache.ClientLink(entry.getKey().pos(), entry.getValue().pos()));
         }

         CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new SeamlessPortalSyncS2CPacket(dimension, links));
      }
   }

   public static void syncToAllInLevel(ServerLevel level) {
      if (level != null) {
         for (ServerPlayer player : level.players()) {
            syncToPlayer(player);
         }
      }
   }
}

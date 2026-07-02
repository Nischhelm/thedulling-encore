package net.mcreator.thedulling;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.function.Supplier;
import net.mcreator.thedulling.client.ClientChargeLightningState;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.network.NetworkEvent.Context;

public class ChargeLightningStateS2CPacket {
   public final List<Integer> chargedEntityIds;
   public final List<ChargeLightningStateS2CPacket.LinkData> links;

   public ChargeLightningStateS2CPacket(Collection<Integer> chargedEntityIds, Collection<ChargeLightningStateS2CPacket.LinkData> links) {
      this.chargedEntityIds = new ArrayList<>(chargedEntityIds);
      this.links = new ArrayList<>(links);
   }

   public static void encode(ChargeLightningStateS2CPacket message, FriendlyByteBuf buffer) {
      buffer.writeVarInt(message.chargedEntityIds.size());

      for (int id : message.chargedEntityIds) {
         buffer.writeVarInt(id);
      }

      buffer.writeVarInt(message.links.size());

      for (ChargeLightningStateS2CPacket.LinkData link : message.links) {
         buffer.writeVarInt(link.aId);
         buffer.writeVarInt(link.bId);
      }
   }

   public static ChargeLightningStateS2CPacket decode(FriendlyByteBuf buffer) {
      int chargedCount = buffer.readVarInt();
      List<Integer> chargedIds = new ArrayList<>();

      for (int i = 0; i < chargedCount; i++) {
         chargedIds.add(buffer.readVarInt());
      }

      int linkCount = buffer.readVarInt();
      List<ChargeLightningStateS2CPacket.LinkData> links = new ArrayList<>();

      for (int i = 0; i < linkCount; i++) {
         links.add(new ChargeLightningStateS2CPacket.LinkData(buffer.readVarInt(), buffer.readVarInt()));
      }

      return new ChargeLightningStateS2CPacket(chargedIds, links);
   }

   public static void handle(ChargeLightningStateS2CPacket message, Supplier<Context> contextSupplier) {
      Context context = contextSupplier.get();
      context.enqueueWork(() -> {
         if (FMLEnvironment.dist == Dist.CLIENT) {
            ClientChargeLightningState.handle(message);
         }
      });
      context.setPacketHandled(true);
   }

   public static class LinkData {
      public final int aId;
      public final int bId;

      public LinkData(int aId, int bId) {
         this.aId = aId;
         this.bId = bId;
      }
   }
}

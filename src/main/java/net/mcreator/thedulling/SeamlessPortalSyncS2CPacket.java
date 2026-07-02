package net.mcreator.thedulling;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.network.NetworkEvent.Context;

public class SeamlessPortalSyncS2CPacket {
   private final ResourceLocation dimension;
   private final List<SeamlessPortalClientCache.ClientLink> links;

   public SeamlessPortalSyncS2CPacket(ResourceLocation dimension, List<SeamlessPortalClientCache.ClientLink> links) {
      this.dimension = dimension;
      this.links = links;
   }

   public static void encode(SeamlessPortalSyncS2CPacket message, FriendlyByteBuf buffer) {
      buffer.writeResourceLocation(message.dimension);
      buffer.writeVarInt(message.links.size());

      for (SeamlessPortalClientCache.ClientLink link : message.links) {
         buffer.writeBlockPos(link.from());
         buffer.writeBlockPos(link.to());
      }
   }

   public static SeamlessPortalSyncS2CPacket decode(FriendlyByteBuf buffer) {
      ResourceLocation dimension = buffer.readResourceLocation();
      int count = buffer.readVarInt();
      List<SeamlessPortalClientCache.ClientLink> links = new ArrayList<>();

      for (int i = 0; i < count; i++) {
         BlockPos from = buffer.readBlockPos();
         BlockPos to = buffer.readBlockPos();
         links.add(new SeamlessPortalClientCache.ClientLink(from, to));
      }

      return new SeamlessPortalSyncS2CPacket(dimension, links);
   }

   public static void handle(SeamlessPortalSyncS2CPacket message, Supplier<Context> contextSupplier) {
      Context context = contextSupplier.get();
      context.enqueueWork(() -> SeamlessPortalClientCache.accept(message.dimension, message.links));
      context.setPacketHandled(true);
   }
}

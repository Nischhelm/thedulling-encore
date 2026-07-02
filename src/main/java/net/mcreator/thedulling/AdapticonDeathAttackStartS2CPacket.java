package net.mcreator.thedulling;

import java.util.UUID;
import java.util.function.Supplier;
import net.mcreator.thedulling.client.AdapticonDeathAttackClient;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent.Context;

public class AdapticonDeathAttackStartS2CPacket {
   private final UUID id;
   private final ResourceLocation dimensionId;
   private final double x;
   private final double y;
   private final double z;

   public AdapticonDeathAttackStartS2CPacket(UUID id, ResourceLocation dimensionId, double x, double y, double z) {
      this.id = id;
      this.dimensionId = dimensionId;
      this.x = x;
      this.y = y;
      this.z = z;
   }

   public static void encode(AdapticonDeathAttackStartS2CPacket msg, FriendlyByteBuf buf) {
      buf.writeUUID(msg.id);
      buf.writeResourceLocation(msg.dimensionId);
      buf.writeDouble(msg.x);
      buf.writeDouble(msg.y);
      buf.writeDouble(msg.z);
   }

   public static AdapticonDeathAttackStartS2CPacket decode(FriendlyByteBuf buf) {
      return new AdapticonDeathAttackStartS2CPacket(buf.readUUID(), buf.readResourceLocation(), buf.readDouble(), buf.readDouble(), buf.readDouble());
   }

   public static void handle(AdapticonDeathAttackStartS2CPacket msg, Supplier<Context> contextSupplier) {
      Context context = contextSupplier.get();
      context.enqueueWork(
         () -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> AdapticonDeathAttackClient.start(msg.id, msg.dimensionId, msg.x, msg.y, msg.z))
      );
      context.setPacketHandled(true);
   }
}

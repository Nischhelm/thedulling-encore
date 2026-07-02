package net.mcreator.thedulling.network;

import java.util.function.Supplier;
import net.mcreator.thedulling.client.AdapticonBeaconClient;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent.Context;

public class AdapticonBeaconS2CPacket {
   public final boolean active;
   public final int centerX;
   public final int centerY;
   public final int centerZ;

   public AdapticonBeaconS2CPacket(boolean active, int centerX, int centerY, int centerZ) {
      this.active = active;
      this.centerX = centerX;
      this.centerY = centerY;
      this.centerZ = centerZ;
   }

   public static void encode(AdapticonBeaconS2CPacket msg, FriendlyByteBuf buf) {
      buf.writeBoolean(msg.active);
      buf.writeInt(msg.centerX);
      buf.writeInt(msg.centerY);
      buf.writeInt(msg.centerZ);
   }

   public static AdapticonBeaconS2CPacket decode(FriendlyByteBuf buf) {
      return new AdapticonBeaconS2CPacket(buf.readBoolean(), buf.readInt(), buf.readInt(), buf.readInt());
   }

   public static void handle(AdapticonBeaconS2CPacket msg, Supplier<Context> ctx) {
      Context context = ctx.get();
      context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> AdapticonBeaconClient.handlePacket(msg)));
      context.setPacketHandled(true);
   }
}

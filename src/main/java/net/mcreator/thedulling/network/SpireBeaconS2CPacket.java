package net.mcreator.thedulling.network;

import java.util.function.Supplier;
import net.mcreator.thedulling.DullingNetwork;
import net.mcreator.thedulling.client.SpireBeaconClient;
import net.mcreator.thedulling.world.DullingWorldData;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.NetworkEvent.Context;

public class SpireBeaconS2CPacket {
   public final boolean active;
   public final int centerX;
   public final int centerZ;
   public final int originY;

   public SpireBeaconS2CPacket(boolean active, int centerX, int centerZ, int originY) {
      this.active = active;
      this.centerX = centerX;
      this.centerZ = centerZ;
      this.originY = originY;
   }

   public static void encode(SpireBeaconS2CPacket msg, FriendlyByteBuf buf) {
      buf.writeBoolean(msg.active);
      buf.writeInt(msg.centerX);
      buf.writeInt(msg.centerZ);
      buf.writeInt(msg.originY);
   }

   public static SpireBeaconS2CPacket decode(FriendlyByteBuf buf) {
      return new SpireBeaconS2CPacket(buf.readBoolean(), buf.readInt(), buf.readInt(), buf.readInt());
   }

   public static void handle(SpireBeaconS2CPacket msg, Supplier<Context> ctx) {
      Context context = ctx.get();
      context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> SpireBeaconClient.handlePacket(msg)));
      context.setPacketHandled(true);
   }

   public static void sendStartToAll(ServerLevel level, DullingWorldData data) {
      DullingNetwork.CHANNEL.send(PacketDistributor.ALL.noArg(), new SpireBeaconS2CPacket(true, data.getSpireCenterX(), data.getSpireCenterZ(), 60));
   }

   public static void sendStopToAll(ServerLevel level) {
      DullingNetwork.CHANNEL.send(PacketDistributor.ALL.noArg(), new SpireBeaconS2CPacket(false, 0, 0, 60));
   }

   public static void syncTo(ServerPlayer player, DullingWorldData data) {
      SpireBeaconS2CPacket packet = data.isSpireBeaconActive()
         ? new SpireBeaconS2CPacket(true, data.getSpireCenterX(), data.getSpireCenterZ(), 60)
         : new SpireBeaconS2CPacket(false, 0, 0, 60);
      DullingNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), packet);
   }
}

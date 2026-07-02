package net.mcreator.thedulling.network;

import java.util.function.Supplier;
import net.mcreator.thedulling.DullingNetwork;
import net.mcreator.thedulling.client.renderer.KeresLeaderSpawnVfxRenderer;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.NetworkEvent.Context;

public class KeresLeaderSpawnVfxS2CPacket {
   public final double x;
   public final double y;
   public final double z;
   public final int duration;
   public final float scale;
   public final long seed;

   public KeresLeaderSpawnVfxS2CPacket(double x, double y, double z, int duration, float scale, long seed) {
      this.x = x;
      this.y = y;
      this.z = z;
      this.duration = duration;
      this.scale = scale;
      this.seed = seed;
   }

   public static void encode(KeresLeaderSpawnVfxS2CPacket msg, FriendlyByteBuf buf) {
      buf.writeDouble(msg.x);
      buf.writeDouble(msg.y);
      buf.writeDouble(msg.z);
      buf.writeInt(msg.duration);
      buf.writeFloat(msg.scale);
      buf.writeLong(msg.seed);
   }

   public static KeresLeaderSpawnVfxS2CPacket decode(FriendlyByteBuf buf) {
      return new KeresLeaderSpawnVfxS2CPacket(buf.readDouble(), buf.readDouble(), buf.readDouble(), buf.readInt(), buf.readFloat(), buf.readLong());
   }

   public static void handle(KeresLeaderSpawnVfxS2CPacket msg, Supplier<Context> ctx) {
      Context context = ctx.get();
      context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> KeresLeaderSpawnVfxRenderer.addEffect(msg)));
      context.setPacketHandled(true);
   }

   public static void sendToNearby(ServerLevel level, Vec3 pos, int duration, float scale, long seed, double range) {
      double rangeSqr = range * range;
      KeresLeaderSpawnVfxS2CPacket packet = new KeresLeaderSpawnVfxS2CPacket(pos.x, pos.y, pos.z, duration, scale, seed);

      for (ServerPlayer player : level.players()) {
         if (player.distanceToSqr(pos.x, pos.y, pos.z) <= rangeSqr) {
            DullingNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), packet);
         }
      }
   }
}

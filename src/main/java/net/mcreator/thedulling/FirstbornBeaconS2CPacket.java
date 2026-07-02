package net.mcreator.thedulling;

import java.util.function.Supplier;
import net.mcreator.thedulling.client.FirstbornBeaconClient;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent.Context;

public class FirstbornBeaconS2CPacket {
   public final boolean active;
   public final int centerX;
   public final int centerZ;
   public final int originY;
   public final int fadeOutTicks;

   public FirstbornBeaconS2CPacket(boolean active, int centerX, int centerZ, int originY) {
      this(active, centerX, centerZ, originY, 0);
   }

   public FirstbornBeaconS2CPacket(boolean active, int centerX, int centerZ, int originY, int fadeOutTicks) {
      this.active = active;
      this.centerX = centerX;
      this.centerZ = centerZ;
      this.originY = originY;
      this.fadeOutTicks = Math.max(0, fadeOutTicks);
   }

   public static void encode(FirstbornBeaconS2CPacket msg, FriendlyByteBuf buf) {
      buf.writeBoolean(msg.active);
      buf.writeInt(msg.centerX);
      buf.writeInt(msg.centerZ);
      buf.writeInt(msg.originY);
      buf.writeInt(msg.fadeOutTicks);
   }

   public static FirstbornBeaconS2CPacket decode(FriendlyByteBuf buf) {
      return new FirstbornBeaconS2CPacket(buf.readBoolean(), buf.readInt(), buf.readInt(), buf.readInt(), buf.readInt());
   }

   public static void handle(FirstbornBeaconS2CPacket msg, Supplier<Context> ctx) {
      Context context = ctx.get();
      context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> FirstbornBeaconClient.handlePacket(msg)));
      context.setPacketHandled(true);
   }
}

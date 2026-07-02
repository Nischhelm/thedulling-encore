package net.mcreator.thedulling;

import java.util.function.Supplier;
import net.mcreator.thedulling.client.FirstbornSpawnWindClient;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent.Context;

public class FirstbornSpawnWindS2CPacket {
   public final boolean active;
   public final int targetEntityId;
   public final int durationTicks;
   public final int elapsedTicks;

   public FirstbornSpawnWindS2CPacket(boolean active, int targetEntityId, int durationTicks, int elapsedTicks) {
      this.active = active;
      this.targetEntityId = targetEntityId;
      this.durationTicks = Math.max(0, durationTicks);
      this.elapsedTicks = Math.max(0, elapsedTicks);
   }

   public static void encode(FirstbornSpawnWindS2CPacket msg, FriendlyByteBuf buf) {
      buf.writeBoolean(msg.active);
      buf.writeInt(msg.targetEntityId);
      buf.writeInt(msg.durationTicks);
      buf.writeInt(msg.elapsedTicks);
   }

   public static FirstbornSpawnWindS2CPacket decode(FriendlyByteBuf buf) {
      return new FirstbornSpawnWindS2CPacket(buf.readBoolean(), buf.readInt(), buf.readInt(), buf.readInt());
   }

   public static void handle(FirstbornSpawnWindS2CPacket msg, Supplier<Context> ctx) {
      Context context = ctx.get();
      context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> FirstbornSpawnWindClient.handlePacket(msg)));
      context.setPacketHandled(true);
   }
}

package net.mcreator.thedulling.network;

import java.util.function.Supplier;
import net.mcreator.thedulling.client.DeathstormClientRenderer;
import net.minecraft.client.Minecraft;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent.Context;

public class SpawnDeathstormS2CPacket {
   private final int ownerId;
   private final double radius;
   private final int explodeDelayTicks;
   private final int outroTicks;

   public SpawnDeathstormS2CPacket(int ownerId, double radius, int explodeDelayTicks, int outroTicks) {
      this.ownerId = ownerId;
      this.radius = radius;
      this.explodeDelayTicks = explodeDelayTicks;
      this.outroTicks = outroTicks;
   }

   public SpawnDeathstormS2CPacket(FriendlyByteBuf buf) {
      this.ownerId = buf.readInt();
      this.radius = buf.readDouble();
      this.explodeDelayTicks = buf.readInt();
      this.outroTicks = buf.readInt();
   }

   public static void buffer(SpawnDeathstormS2CPacket msg, FriendlyByteBuf buf) {
      buf.writeInt(msg.ownerId);
      buf.writeDouble(msg.radius);
      buf.writeInt(msg.explodeDelayTicks);
      buf.writeInt(msg.outroTicks);
   }

   public static void handler(SpawnDeathstormS2CPacket msg, Supplier<Context> ctx) {
      Context context = ctx.get();
      context.enqueueWork(() -> {
         if (Minecraft.getInstance().level != null) {
            DeathstormClientRenderer.addInstance(msg.ownerId, msg.radius, msg.explodeDelayTicks, msg.outroTicks);
         }
      });
      context.setPacketHandled(true);
   }
}

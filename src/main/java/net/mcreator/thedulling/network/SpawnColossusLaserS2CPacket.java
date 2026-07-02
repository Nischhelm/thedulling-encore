package net.mcreator.thedulling.network;

import java.util.function.Supplier;
import net.mcreator.thedulling.client.DullingVfxRenderer;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent.Context;

public class SpawnColossusLaserS2CPacket {
   private final int ownerId;
   private final double offsetX;
   private final double offsetY;
   private final double offsetZ;
   private final double targetX;
   private final double targetY;
   private final double targetZ;
   private final int durationTicks;
   private final float maxRange;

   public SpawnColossusLaserS2CPacket(
      int ownerId, double offsetX, double offsetY, double offsetZ, double targetX, double targetY, double targetZ, int durationTicks, float maxRange
   ) {
      this.ownerId = ownerId;
      this.offsetX = offsetX;
      this.offsetY = offsetY;
      this.offsetZ = offsetZ;
      this.targetX = targetX;
      this.targetY = targetY;
      this.targetZ = targetZ;
      this.durationTicks = durationTicks;
      this.maxRange = maxRange;
   }

   public SpawnColossusLaserS2CPacket(FriendlyByteBuf buf) {
      this.ownerId = buf.readInt();
      this.offsetX = buf.readDouble();
      this.offsetY = buf.readDouble();
      this.offsetZ = buf.readDouble();
      this.targetX = buf.readDouble();
      this.targetY = buf.readDouble();
      this.targetZ = buf.readDouble();
      this.durationTicks = buf.readInt();
      this.maxRange = buf.readFloat();
   }

   public static void encode(SpawnColossusLaserS2CPacket msg, FriendlyByteBuf buf) {
      buf.writeInt(msg.ownerId);
      buf.writeDouble(msg.offsetX);
      buf.writeDouble(msg.offsetY);
      buf.writeDouble(msg.offsetZ);
      buf.writeDouble(msg.targetX);
      buf.writeDouble(msg.targetY);
      buf.writeDouble(msg.targetZ);
      buf.writeInt(msg.durationTicks);
      buf.writeFloat(msg.maxRange);
   }

   public static SpawnColossusLaserS2CPacket decode(FriendlyByteBuf buf) {
      return new SpawnColossusLaserS2CPacket(buf);
   }

   public static void handle(SpawnColossusLaserS2CPacket msg, Supplier<Context> ctx) {
      Context context = ctx.get();
      context.enqueueWork(
         () -> DullingVfxRenderer.spawnClientColossusLaser(
               msg.ownerId, msg.offsetX, msg.offsetY, msg.offsetZ, msg.targetX, msg.targetY, msg.targetZ, msg.durationTicks, msg.maxRange
            )
      );
      context.setPacketHandled(true);
   }
}

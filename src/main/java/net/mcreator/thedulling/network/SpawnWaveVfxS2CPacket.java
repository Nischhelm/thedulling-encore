package net.mcreator.thedulling.network;

import java.util.function.Supplier;
import net.mcreator.thedulling.client.DullingVfxRenderer;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent.Context;

public class SpawnWaveVfxS2CPacket {
   private final int kind;
   private final double x;
   private final double y;
   private final double z;
   private final float maxRadius;
   private final int durationTicks;

   public SpawnWaveVfxS2CPacket(int kind, double x, double y, double z, float maxRadius, int durationTicks) {
      this.kind = kind;
      this.x = x;
      this.y = y;
      this.z = z;
      this.maxRadius = maxRadius;
      this.durationTicks = durationTicks;
   }

   public SpawnWaveVfxS2CPacket(FriendlyByteBuf buf) {
      this.kind = buf.readInt();
      this.x = buf.readDouble();
      this.y = buf.readDouble();
      this.z = buf.readDouble();
      this.maxRadius = buf.readFloat();
      this.durationTicks = buf.readInt();
   }

   public static void encode(SpawnWaveVfxS2CPacket msg, FriendlyByteBuf buf) {
      buf.writeInt(msg.kind);
      buf.writeDouble(msg.x);
      buf.writeDouble(msg.y);
      buf.writeDouble(msg.z);
      buf.writeFloat(msg.maxRadius);
      buf.writeInt(msg.durationTicks);
   }

   public static SpawnWaveVfxS2CPacket decode(FriendlyByteBuf buf) {
      return new SpawnWaveVfxS2CPacket(buf);
   }

   public static void handle(SpawnWaveVfxS2CPacket msg, Supplier<Context> contextSupplier) {
      Context context = contextSupplier.get();
      context.enqueueWork(
         () -> DistExecutor.unsafeRunWhenOn(
               Dist.CLIENT, () -> () -> DullingVfxRenderer.spawnClientWave(msg.kind, msg.x, msg.y, msg.z, msg.maxRadius, msg.durationTicks)
            )
      );
      context.setPacketHandled(true);
   }
}

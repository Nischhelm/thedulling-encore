package net.mcreator.thedulling.network;

import java.util.UUID;
import java.util.function.Supplier;
import net.mcreator.thedulling.client.ApocalypseBeamClient;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent.Context;

public class ApocalypseBeamPackets {
   public static class StartMessage {
      public final UUID id;
      public final ResourceLocation dimensionId;
      public final double originX;
      public final double originY;
      public final double originZ;
      public final int introMs;
      public final int beamMs;
      public final double riseHeight;
      public final float maxSphereRadius;
      public final int beamHeight;
      public final float beamBaseRadius;
      public final float beamTopRadius;

      public StartMessage(
         UUID id,
         ResourceLocation dimensionId,
         double originX,
         double originY,
         double originZ,
         int introMs,
         int beamMs,
         double riseHeight,
         float maxSphereRadius,
         int beamHeight,
         float beamBaseRadius,
         float beamTopRadius
      ) {
         this.id = id;
         this.dimensionId = dimensionId;
         this.originX = originX;
         this.originY = originY;
         this.originZ = originZ;
         this.introMs = introMs;
         this.beamMs = beamMs;
         this.riseHeight = riseHeight;
         this.maxSphereRadius = maxSphereRadius;
         this.beamHeight = beamHeight;
         this.beamBaseRadius = beamBaseRadius;
         this.beamTopRadius = beamTopRadius;
      }

      public static void encode(ApocalypseBeamPackets.StartMessage msg, FriendlyByteBuf buf) {
         buf.writeUUID(msg.id);
         buf.writeResourceLocation(msg.dimensionId);
         buf.writeDouble(msg.originX);
         buf.writeDouble(msg.originY);
         buf.writeDouble(msg.originZ);
         buf.writeInt(msg.introMs);
         buf.writeInt(msg.beamMs);
         buf.writeDouble(msg.riseHeight);
         buf.writeFloat(msg.maxSphereRadius);
         buf.writeInt(msg.beamHeight);
         buf.writeFloat(msg.beamBaseRadius);
         buf.writeFloat(msg.beamTopRadius);
      }

      public static ApocalypseBeamPackets.StartMessage decode(FriendlyByteBuf buf) {
         return new ApocalypseBeamPackets.StartMessage(
            buf.readUUID(),
            buf.readResourceLocation(),
            buf.readDouble(),
            buf.readDouble(),
            buf.readDouble(),
            buf.readInt(),
            buf.readInt(),
            buf.readDouble(),
            buf.readFloat(),
            buf.readInt(),
            buf.readFloat(),
            buf.readFloat()
         );
      }

      public static void handle(ApocalypseBeamPackets.StartMessage msg, Supplier<Context> ctxSupplier) {
         Context ctx = ctxSupplier.get();
         ctx.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ApocalypseBeamClient.start(msg)));
         ctx.setPacketHandled(true);
      }
   }
}

package net.mcreator.thedulling.network;

import java.util.function.Supplier;
import net.mcreator.thedulling.client.CrossBeamClientRenderer;
import net.minecraft.client.Minecraft;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent.Context;

public class SpawnCrossBeamS2CPacket {
   private final int ownerId;
   private final double targetX;
   private final double targetY;
   private final double targetZ;
   private final double sphereYOffset;
   private final double sphereRadius;
   private final double beamRange;
   private final double beamRadius;
   private final int fadeInTicks;
   private final int beamIntroTicks;
   private final int sweepTicks;
   private final int fadeOutTicks;

   public SpawnCrossBeamS2CPacket(
      int ownerId,
      double targetX,
      double targetY,
      double targetZ,
      double sphereYOffset,
      double sphereRadius,
      double beamRange,
      double beamRadius,
      int fadeInTicks,
      int beamIntroTicks,
      int sweepTicks,
      int fadeOutTicks
   ) {
      this.ownerId = ownerId;
      this.targetX = targetX;
      this.targetY = targetY;
      this.targetZ = targetZ;
      this.sphereYOffset = sphereYOffset;
      this.sphereRadius = sphereRadius;
      this.beamRange = beamRange;
      this.beamRadius = beamRadius;
      this.fadeInTicks = fadeInTicks;
      this.beamIntroTicks = beamIntroTicks;
      this.sweepTicks = sweepTicks;
      this.fadeOutTicks = fadeOutTicks;
   }

   public SpawnCrossBeamS2CPacket(FriendlyByteBuf buf) {
      this.ownerId = buf.readInt();
      this.targetX = buf.readDouble();
      this.targetY = buf.readDouble();
      this.targetZ = buf.readDouble();
      this.sphereYOffset = buf.readDouble();
      this.sphereRadius = buf.readDouble();
      this.beamRange = buf.readDouble();
      this.beamRadius = buf.readDouble();
      this.fadeInTicks = buf.readInt();
      this.beamIntroTicks = buf.readInt();
      this.sweepTicks = buf.readInt();
      this.fadeOutTicks = buf.readInt();
   }

   public static void buffer(SpawnCrossBeamS2CPacket msg, FriendlyByteBuf buf) {
      buf.writeInt(msg.ownerId);
      buf.writeDouble(msg.targetX);
      buf.writeDouble(msg.targetY);
      buf.writeDouble(msg.targetZ);
      buf.writeDouble(msg.sphereYOffset);
      buf.writeDouble(msg.sphereRadius);
      buf.writeDouble(msg.beamRange);
      buf.writeDouble(msg.beamRadius);
      buf.writeInt(msg.fadeInTicks);
      buf.writeInt(msg.beamIntroTicks);
      buf.writeInt(msg.sweepTicks);
      buf.writeInt(msg.fadeOutTicks);
   }

   public static void handler(SpawnCrossBeamS2CPacket msg, Supplier<Context> ctx) {
      Context context = ctx.get();
      context.enqueueWork(
         () -> {
            if (Minecraft.getInstance().level != null) {
               CrossBeamClientRenderer.addInstance(
                  msg.ownerId,
                  msg.targetX,
                  msg.targetY,
                  msg.targetZ,
                  msg.sphereYOffset,
                  msg.sphereRadius,
                  msg.beamRange,
                  msg.beamRadius,
                  msg.fadeInTicks,
                  msg.beamIntroTicks,
                  msg.sweepTicks,
                  msg.fadeOutTicks
               );
            }
         }
      );
      context.setPacketHandled(true);
   }
}

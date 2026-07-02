package net.mcreator.thedulling.network;

import java.util.function.Supplier;
import net.mcreator.thedulling.client.LaserWallClientRenderer;
import net.minecraft.client.Minecraft;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent.Context;

public class SpawnLaserWallS2CPacket {
   private final double x;
   private final double y;
   private final double z;
   private final double forwardX;
   private final double forwardZ;
   private final int count;
   private final double spacing;
   private final double speedPerTick;
   private final int lifetimeTicks;
   private final int fadeInTicks;
   private final int riseTicks;
   private final int beamExtendTicks;
   private final int fadeOutTicks;
   private final double riseHeight;
   private final double beamLength;
   private final double sphereRadius;
   private final double beamRadius;

   public SpawnLaserWallS2CPacket(
      double x,
      double y,
      double z,
      double forwardX,
      double forwardZ,
      int count,
      double spacing,
      double speedPerTick,
      int lifetimeTicks,
      int fadeInTicks,
      int riseTicks,
      int beamExtendTicks,
      int fadeOutTicks,
      double riseHeight,
      double beamLength,
      double sphereRadius,
      double beamRadius
   ) {
      this.x = x;
      this.y = y;
      this.z = z;
      this.forwardX = forwardX;
      this.forwardZ = forwardZ;
      this.count = count;
      this.spacing = spacing;
      this.speedPerTick = speedPerTick;
      this.lifetimeTicks = lifetimeTicks;
      this.fadeInTicks = fadeInTicks;
      this.riseTicks = riseTicks;
      this.beamExtendTicks = beamExtendTicks;
      this.fadeOutTicks = fadeOutTicks;
      this.riseHeight = riseHeight;
      this.beamLength = beamLength;
      this.sphereRadius = sphereRadius;
      this.beamRadius = beamRadius;
   }

   public SpawnLaserWallS2CPacket(FriendlyByteBuf buf) {
      this.x = buf.readDouble();
      this.y = buf.readDouble();
      this.z = buf.readDouble();
      this.forwardX = buf.readDouble();
      this.forwardZ = buf.readDouble();
      this.count = buf.readInt();
      this.spacing = buf.readDouble();
      this.speedPerTick = buf.readDouble();
      this.lifetimeTicks = buf.readInt();
      this.fadeInTicks = buf.readInt();
      this.riseTicks = buf.readInt();
      this.beamExtendTicks = buf.readInt();
      this.fadeOutTicks = buf.readInt();
      this.riseHeight = buf.readDouble();
      this.beamLength = buf.readDouble();
      this.sphereRadius = buf.readDouble();
      this.beamRadius = buf.readDouble();
   }

   public static void buffer(SpawnLaserWallS2CPacket msg, FriendlyByteBuf buf) {
      buf.writeDouble(msg.x);
      buf.writeDouble(msg.y);
      buf.writeDouble(msg.z);
      buf.writeDouble(msg.forwardX);
      buf.writeDouble(msg.forwardZ);
      buf.writeInt(msg.count);
      buf.writeDouble(msg.spacing);
      buf.writeDouble(msg.speedPerTick);
      buf.writeInt(msg.lifetimeTicks);
      buf.writeInt(msg.fadeInTicks);
      buf.writeInt(msg.riseTicks);
      buf.writeInt(msg.beamExtendTicks);
      buf.writeInt(msg.fadeOutTicks);
      buf.writeDouble(msg.riseHeight);
      buf.writeDouble(msg.beamLength);
      buf.writeDouble(msg.sphereRadius);
      buf.writeDouble(msg.beamRadius);
   }

   public static void handler(SpawnLaserWallS2CPacket msg, Supplier<Context> ctx) {
      Context context = ctx.get();
      context.enqueueWork(
         () -> {
            if (Minecraft.getInstance().level != null) {
               LaserWallClientRenderer.addInstance(
                  msg.x,
                  msg.y,
                  msg.z,
                  msg.forwardX,
                  msg.forwardZ,
                  msg.count,
                  msg.spacing,
                  msg.speedPerTick,
                  msg.lifetimeTicks,
                  msg.fadeInTicks,
                  msg.riseTicks,
                  msg.beamExtendTicks,
                  msg.fadeOutTicks,
                  msg.riseHeight,
                  msg.beamLength,
                  msg.sphereRadius,
                  msg.beamRadius
               );
            }
         }
      );
      context.setPacketHandled(true);
   }
}

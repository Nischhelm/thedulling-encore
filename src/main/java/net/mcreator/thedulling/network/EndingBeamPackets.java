package net.mcreator.thedulling.network;

import java.util.function.Supplier;
import net.mcreator.thedulling.DullingNetwork;
import net.mcreator.thedulling.client.EndingBeamClient;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.NetworkEvent.Context;
import net.minecraftforge.network.PacketDistributor.TargetPoint;

public class EndingBeamPackets {
   public static void send(ServerLevel level, Vec3 origin, Vec3 direction, double length, int durationTicks, int introTicks, int fadeTicks, float thickness) {
      DullingNetwork.CHANNEL
         .send(
            PacketDistributor.NEAR.with(() -> new TargetPoint(origin.x, origin.y, origin.z, 96.0, level.dimension())),
            new EndingBeamPackets.SyncMessage(origin, direction, length, durationTicks, introTicks, fadeTicks, thickness)
         );
   }

   public static class SyncMessage {
      public final double originX;
      public final double originY;
      public final double originZ;
      public final double dirX;
      public final double dirY;
      public final double dirZ;
      public final double length;
      public final int durationTicks;
      public final int introTicks;
      public final int fadeTicks;
      public final float thickness;

      public SyncMessage(Vec3 origin, Vec3 direction, double length, int durationTicks, int introTicks, int fadeTicks, float thickness) {
         this.originX = origin.x;
         this.originY = origin.y;
         this.originZ = origin.z;
         this.dirX = direction.x;
         this.dirY = direction.y;
         this.dirZ = direction.z;
         this.length = length;
         this.durationTicks = durationTicks;
         this.introTicks = introTicks;
         this.fadeTicks = fadeTicks;
         this.thickness = thickness;
      }

      public SyncMessage(FriendlyByteBuf buf) {
         this.originX = buf.readDouble();
         this.originY = buf.readDouble();
         this.originZ = buf.readDouble();
         this.dirX = buf.readDouble();
         this.dirY = buf.readDouble();
         this.dirZ = buf.readDouble();
         this.length = buf.readDouble();
         this.durationTicks = buf.readInt();
         this.introTicks = buf.readInt();
         this.fadeTicks = buf.readInt();
         this.thickness = buf.readFloat();
      }

      public static void buffer(EndingBeamPackets.SyncMessage msg, FriendlyByteBuf buf) {
         buf.writeDouble(msg.originX);
         buf.writeDouble(msg.originY);
         buf.writeDouble(msg.originZ);
         buf.writeDouble(msg.dirX);
         buf.writeDouble(msg.dirY);
         buf.writeDouble(msg.dirZ);
         buf.writeDouble(msg.length);
         buf.writeInt(msg.durationTicks);
         buf.writeInt(msg.introTicks);
         buf.writeInt(msg.fadeTicks);
         buf.writeFloat(msg.thickness);
      }

      public static void handler(EndingBeamPackets.SyncMessage msg, Supplier<Context> contextSupplier) {
         Context context = contextSupplier.get();
         context.enqueueWork(
            () -> DistExecutor.unsafeRunWhenOn(
                  Dist.CLIENT,
                  () -> () -> EndingBeamClient.addBeam(
                           new Vec3(msg.originX, msg.originY, msg.originZ),
                           new Vec3(msg.dirX, msg.dirY, msg.dirZ),
                           msg.length,
                           msg.durationTicks,
                           msg.introTicks,
                           msg.fadeTicks,
                           msg.thickness
                        )
               )
         );
         context.setPacketHandled(true);
      }
   }
}

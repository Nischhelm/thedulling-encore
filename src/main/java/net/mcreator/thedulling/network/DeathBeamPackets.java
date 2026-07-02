package net.mcreator.thedulling.network;

import java.util.UUID;
import java.util.function.Supplier;
import net.mcreator.thedulling.client.DeathBeamClient;
import net.mcreator.thedulling.world.DeathBeamManager;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent.Context;

public class DeathBeamPackets {
   public static class RemoveMessage {
      public final UUID id;

      public RemoveMessage(UUID id) {
         this.id = id;
      }

      public static void encode(DeathBeamPackets.RemoveMessage msg, FriendlyByteBuf buf) {
         buf.writeUUID(msg.id);
      }

      public static DeathBeamPackets.RemoveMessage decode(FriendlyByteBuf buf) {
         return new DeathBeamPackets.RemoveMessage(buf.readUUID());
      }

      public static void handle(DeathBeamPackets.RemoveMessage msg, Supplier<Context> contextSupplier) {
         Context context = contextSupplier.get();
         context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> DeathBeamClient.handleRemove(msg)));
         context.setPacketHandled(true);
      }
   }

   public static class SyncMessage {
      public final UUID id;
      public final ResourceLocation dimensionId;
      public final double originX;
      public final double originY;
      public final double originZ;
      public final double dirX;
      public final double dirY;
      public final double dirZ;
      public final double axisX;
      public final double axisY;
      public final double axisZ;
      public final int durationTicks;
      public final int introTicks;
      public final int fadeTicks;
      public final int ageTicks;
      public final double beamThickness;
      public final double maxRange;
      public final int branches;
      public final boolean impactActive;
      public final double impactX;
      public final double impactY;
      public final double impactZ;

      public SyncMessage(
         UUID id,
         ResourceLocation dimensionId,
         double originX,
         double originY,
         double originZ,
         double dirX,
         double dirY,
         double dirZ,
         double axisX,
         double axisY,
         double axisZ,
         int durationTicks,
         int introTicks,
         int fadeTicks,
         int ageTicks,
         double beamThickness,
         double maxRange,
         int branches,
         boolean impactActive,
         double impactX,
         double impactY,
         double impactZ
      ) {
         this.id = id;
         this.dimensionId = dimensionId;
         this.originX = originX;
         this.originY = originY;
         this.originZ = originZ;
         this.dirX = dirX;
         this.dirY = dirY;
         this.dirZ = dirZ;
         this.axisX = axisX;
         this.axisY = axisY;
         this.axisZ = axisZ;
         this.durationTicks = durationTicks;
         this.introTicks = introTicks;
         this.fadeTicks = fadeTicks;
         this.ageTicks = ageTicks;
         this.beamThickness = beamThickness;
         this.maxRange = maxRange;
         this.branches = branches;
         this.impactActive = impactActive;
         this.impactX = impactX;
         this.impactY = impactY;
         this.impactZ = impactZ;
      }

      public static DeathBeamPackets.SyncMessage from(ServerLevel level, DeathBeamManager.BeamInstance beam) {
         return new DeathBeamPackets.SyncMessage(
            beam.id,
            level.dimension().location(),
            beam.lastOrigin.x,
            beam.lastOrigin.y,
            beam.lastOrigin.z,
            beam.currentMainDirection.x,
            beam.currentMainDirection.y,
            beam.currentMainDirection.z,
            beam.branchAxis.x,
            beam.branchAxis.y,
            beam.branchAxis.z,
            beam.durationTicks,
            beam.introTicks,
            beam.fadeTicks,
            beam.ticksLived,
            beam.beamThickness,
            beam.maxRange,
            beam.branches,
            beam.impactActive,
            beam.impactPos.x,
            beam.impactPos.y,
            beam.impactPos.z
         );
      }

      public static void encode(DeathBeamPackets.SyncMessage msg, FriendlyByteBuf buf) {
         buf.writeUUID(msg.id);
         buf.writeResourceLocation(msg.dimensionId);
         buf.writeDouble(msg.originX);
         buf.writeDouble(msg.originY);
         buf.writeDouble(msg.originZ);
         buf.writeDouble(msg.dirX);
         buf.writeDouble(msg.dirY);
         buf.writeDouble(msg.dirZ);
         buf.writeDouble(msg.axisX);
         buf.writeDouble(msg.axisY);
         buf.writeDouble(msg.axisZ);
         buf.writeInt(msg.durationTicks);
         buf.writeInt(msg.introTicks);
         buf.writeInt(msg.fadeTicks);
         buf.writeInt(msg.ageTicks);
         buf.writeDouble(msg.beamThickness);
         buf.writeDouble(msg.maxRange);
         buf.writeInt(msg.branches);
         buf.writeBoolean(msg.impactActive);
         buf.writeDouble(msg.impactX);
         buf.writeDouble(msg.impactY);
         buf.writeDouble(msg.impactZ);
      }

      public static DeathBeamPackets.SyncMessage decode(FriendlyByteBuf buf) {
         UUID id = buf.readUUID();
         ResourceLocation dimensionId = buf.readResourceLocation();
         double originX = buf.readDouble();
         double originY = buf.readDouble();
         double originZ = buf.readDouble();
         double dirX = buf.readDouble();
         double dirY = buf.readDouble();
         double dirZ = buf.readDouble();
         double axisX = buf.readDouble();
         double axisY = buf.readDouble();
         double axisZ = buf.readDouble();
         int durationTicks = buf.readInt();
         int introTicks = buf.readInt();
         int fadeTicks = buf.readInt();
         int ageTicks = buf.readInt();
         double beamThickness = buf.readDouble();
         double maxRange = buf.readDouble();
         int branches = buf.readInt();
         boolean impactActive = buf.readBoolean();
         double impactX = buf.readDouble();
         double impactY = buf.readDouble();
         double impactZ = buf.readDouble();
         return new DeathBeamPackets.SyncMessage(
            id,
            dimensionId,
            originX,
            originY,
            originZ,
            dirX,
            dirY,
            dirZ,
            axisX,
            axisY,
            axisZ,
            durationTicks,
            introTicks,
            fadeTicks,
            ageTicks,
            beamThickness,
            maxRange,
            branches,
            impactActive,
            impactX,
            impactY,
            impactZ
         );
      }

      public static void handle(DeathBeamPackets.SyncMessage msg, Supplier<Context> contextSupplier) {
         Context context = contextSupplier.get();
         context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> DeathBeamClient.handleSync(msg)));
         context.setPacketHandled(true);
      }
   }
}

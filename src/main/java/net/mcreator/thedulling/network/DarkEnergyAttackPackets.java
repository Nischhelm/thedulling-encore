package net.mcreator.thedulling.network;

import java.util.UUID;
import java.util.function.Supplier;
import net.mcreator.thedulling.client.DarkEnergyAttackClient;
import net.mcreator.thedulling.world.DarkEnergyAttackManager;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent.Context;

public class DarkEnergyAttackPackets {
   public static class RemoveMessage {
      public final UUID id;

      public RemoveMessage(UUID id) {
         this.id = id;
      }

      public static void encode(DarkEnergyAttackPackets.RemoveMessage msg, FriendlyByteBuf buf) {
         buf.writeUUID(msg.id);
      }

      public static DarkEnergyAttackPackets.RemoveMessage decode(FriendlyByteBuf buf) {
         return new DarkEnergyAttackPackets.RemoveMessage(buf.readUUID());
      }

      public static void handle(DarkEnergyAttackPackets.RemoveMessage msg, Supplier<Context> contextSupplier) {
         Context context = contextSupplier.get();
         context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> DarkEnergyAttackClient.handleRemove(msg)));
         context.setPacketHandled(true);
      }
   }

   public static class SyncMessage {
      public final UUID id;
      public final ResourceLocation dimensionId;
      public final double originX;
      public final double originY;
      public final double originZ;
      public final int ageTicks;
      public final int introTicks;
      public final int firingTicks;
      public final int outroTicks;
      public final double sphereRadius;

      public SyncMessage(
         UUID id,
         ResourceLocation dimensionId,
         double originX,
         double originY,
         double originZ,
         int ageTicks,
         int introTicks,
         int firingTicks,
         int outroTicks,
         double sphereRadius
      ) {
         this.id = id;
         this.dimensionId = dimensionId;
         this.originX = originX;
         this.originY = originY;
         this.originZ = originZ;
         this.ageTicks = ageTicks;
         this.introTicks = introTicks;
         this.firingTicks = firingTicks;
         this.outroTicks = outroTicks;
         this.sphereRadius = sphereRadius;
      }

      public static DarkEnergyAttackPackets.SyncMessage from(ServerLevel level, DarkEnergyAttackManager.OrbInstance orb) {
         return new DarkEnergyAttackPackets.SyncMessage(
            orb.id,
            level.dimension().location(),
            orb.lastOrigin.x,
            orb.lastOrigin.y,
            orb.lastOrigin.z,
            orb.ticksLived,
            orb.introTicks,
            orb.firingTicks,
            orb.outroTicks,
            orb.sphereRadius
         );
      }

      public static void encode(DarkEnergyAttackPackets.SyncMessage msg, FriendlyByteBuf buf) {
         buf.writeUUID(msg.id);
         buf.writeResourceLocation(msg.dimensionId);
         buf.writeDouble(msg.originX);
         buf.writeDouble(msg.originY);
         buf.writeDouble(msg.originZ);
         buf.writeInt(msg.ageTicks);
         buf.writeInt(msg.introTicks);
         buf.writeInt(msg.firingTicks);
         buf.writeInt(msg.outroTicks);
         buf.writeDouble(msg.sphereRadius);
      }

      public static DarkEnergyAttackPackets.SyncMessage decode(FriendlyByteBuf buf) {
         return new DarkEnergyAttackPackets.SyncMessage(
            buf.readUUID(),
            buf.readResourceLocation(),
            buf.readDouble(),
            buf.readDouble(),
            buf.readDouble(),
            buf.readInt(),
            buf.readInt(),
            buf.readInt(),
            buf.readInt(),
            buf.readDouble()
         );
      }

      public static void handle(DarkEnergyAttackPackets.SyncMessage msg, Supplier<Context> contextSupplier) {
         Context context = contextSupplier.get();
         context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> DarkEnergyAttackClient.handleSync(msg)));
         context.setPacketHandled(true);
      }
   }
}

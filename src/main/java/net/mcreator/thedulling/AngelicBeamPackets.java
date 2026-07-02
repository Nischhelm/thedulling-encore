package net.mcreator.thedulling;

import java.util.UUID;
import java.util.function.Supplier;
import net.mcreator.thedulling.client.AngelicBeamClient;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.NetworkEvent.Context;

@EventBusSubscriber(
   modid = "thedulling",
   bus = Bus.MOD
)
public class AngelicBeamPackets {
   @SubscribeEvent
   public static void register(FMLCommonSetupEvent event) {
      event.enqueueWork(
         () -> {
            ThedullingMod.addNetworkMessage(
               AngelicBeamPackets.SpawnMessage.class,
               AngelicBeamPackets.SpawnMessage::buffer,
               AngelicBeamPackets.SpawnMessage::new,
               AngelicBeamPackets.SpawnMessage::handler
            );
            ThedullingMod.addNetworkMessage(
               AngelicBeamPackets.RemoveMessage.class,
               AngelicBeamPackets.RemoveMessage::buffer,
               AngelicBeamPackets.RemoveMessage::new,
               AngelicBeamPackets.RemoveMessage::handler
            );
         }
      );
   }

   public static void sendSpawn(ServerLevel level, AngelicBeamManager.ActiveBeam beam) {
      AngelicBeamPackets.SpawnMessage msg = new AngelicBeamPackets.SpawnMessage(beam);

      for (ServerPlayer player : level.players()) {
         ThedullingMod.PACKET_HANDLER.send(PacketDistributor.PLAYER.with(() -> player), msg);
      }
   }

   public static void sendSpawn(ServerPlayer player, AngelicBeamManager.ActiveBeam beam) {
      ThedullingMod.PACKET_HANDLER.send(PacketDistributor.PLAYER.with(() -> player), new AngelicBeamPackets.SpawnMessage(beam));
   }

   public static void sendRemove(ServerLevel level, UUID beamId) {
      AngelicBeamPackets.RemoveMessage msg = new AngelicBeamPackets.RemoveMessage(beamId);

      for (ServerPlayer player : level.players()) {
         ThedullingMod.PACKET_HANDLER.send(PacketDistributor.PLAYER.with(() -> player), msg);
      }
   }

   public static class RemoveMessage {
      public final UUID id;

      public RemoveMessage(UUID id) {
         this.id = id;
      }

      public RemoveMessage(FriendlyByteBuf buf) {
         this.id = buf.readUUID();
      }

      public static void buffer(AngelicBeamPackets.RemoveMessage msg, FriendlyByteBuf buf) {
         buf.writeUUID(msg.id);
      }

      public static void handler(AngelicBeamPackets.RemoveMessage msg, Supplier<Context> contextSupplier) {
         Context context = contextSupplier.get();
         context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> AngelicBeamClient.handleRemove(msg)));
         context.setPacketHandled(true);
      }
   }

   public static class SpawnMessage {
      public final UUID id;
      public final ResourceLocation dimensionId;
      public final double x;
      public final double y;
      public final double z;
      public final float radius;
      public final int holdTicks;
      public final int ageTicks;

      public SpawnMessage(AngelicBeamManager.ActiveBeam beam) {
         this(beam.id, beam.dimension.location(), beam.x, beam.y, beam.z, beam.radius, beam.holdTicks, beam.ageTicks);
      }

      public SpawnMessage(UUID id, ResourceLocation dimensionId, double x, double y, double z, float radius, int holdTicks, int ageTicks) {
         this.id = id;
         this.dimensionId = dimensionId;
         this.x = x;
         this.y = y;
         this.z = z;
         this.radius = radius;
         this.holdTicks = holdTicks;
         this.ageTicks = ageTicks;
      }

      public SpawnMessage(FriendlyByteBuf buf) {
         this.id = buf.readUUID();
         this.dimensionId = buf.readResourceLocation();
         this.x = buf.readDouble();
         this.y = buf.readDouble();
         this.z = buf.readDouble();
         this.radius = buf.readFloat();
         this.holdTicks = buf.readVarInt();
         this.ageTicks = buf.readVarInt();
      }

      public static void buffer(AngelicBeamPackets.SpawnMessage msg, FriendlyByteBuf buf) {
         buf.writeUUID(msg.id);
         buf.writeResourceLocation(msg.dimensionId);
         buf.writeDouble(msg.x);
         buf.writeDouble(msg.y);
         buf.writeDouble(msg.z);
         buf.writeFloat(msg.radius);
         buf.writeVarInt(msg.holdTicks);
         buf.writeVarInt(msg.ageTicks);
      }

      public static void handler(AngelicBeamPackets.SpawnMessage msg, Supplier<Context> contextSupplier) {
         Context context = contextSupplier.get();
         context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> AngelicBeamClient.handleSpawn(msg)));
         context.setPacketHandled(true);
      }
   }
}

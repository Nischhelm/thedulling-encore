package net.mcreator.thedulling;

import java.util.UUID;
import java.util.function.Supplier;
import net.mcreator.thedulling.client.ShockwaveClient;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.NetworkEvent.Context;

public class ShockwavePackets {
   public static void register(int id) {
      DullingNetwork.CHANNEL
         .registerMessage(
            id,
            ShockwavePackets.SpawnMessage.class,
            ShockwavePackets.SpawnMessage::encode,
            ShockwavePackets.SpawnMessage::decode,
            ShockwavePackets.SpawnMessage::handle
         );
   }

   public static void sendSpawn(ServerLevel level, ShockwaveManager.ActiveShockwave wave) {
      ShockwavePackets.SpawnMessage msg = new ShockwavePackets.SpawnMessage(wave);

      for (ServerPlayer player : level.players()) {
         DullingNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), msg);
      }
   }

   public static class SpawnMessage {
      public final UUID id;
      public final ResourceLocation dimensionId;
      public final double x;
      public final double y;
      public final double z;
      public final ShockwaveManager.Settings settings;
      public final int ageTicks;

      public SpawnMessage(ShockwaveManager.ActiveShockwave wave) {
         this(wave.id, wave.dimensionId, wave.origin.x, wave.origin.y, wave.origin.z, wave.settings.copy(), wave.ageTicks);
      }

      public SpawnMessage(UUID id, ResourceLocation dimensionId, double x, double y, double z, ShockwaveManager.Settings settings, int ageTicks) {
         this.id = id;
         this.dimensionId = dimensionId;
         this.x = x;
         this.y = y;
         this.z = z;
         this.settings = settings.sanitizedCopy();
         this.ageTicks = ageTicks;
      }

      public static void encode(ShockwavePackets.SpawnMessage msg, FriendlyByteBuf buf) {
         buf.writeUUID(msg.id);
         buf.writeResourceLocation(msg.dimensionId);
         buf.writeDouble(msg.x);
         buf.writeDouble(msg.y);
         buf.writeDouble(msg.z);
         buf.writeFloat(msg.settings.sphereMaxRadius);
         buf.writeInt(msg.settings.sphereExpandTicks);
         buf.writeInt(msg.settings.sphereImplodeTicks);
         buf.writeFloat(msg.settings.torusMaxRadius);
         buf.writeFloat(msg.settings.ringThickness);
         buf.writeInt(msg.settings.torusExpandTicks);
         buf.writeInt(msg.settings.torusFadeTicks);
         buf.writeFloat(msg.settings.damage);
         buf.writeFloat(msg.settings.horizontalKnockback);
         buf.writeFloat(msg.settings.verticalKnockback);
         buf.writeFloat(msg.settings.angleDeg);
         buf.writeFloat(msg.settings.rotationDeg);
         buf.writeInt(msg.settings.outerColor);
         buf.writeInt(msg.ageTicks);
      }

      public static ShockwavePackets.SpawnMessage decode(FriendlyByteBuf buf) {
         ShockwaveManager.Settings settings = new ShockwaveManager.Settings();
         UUID id = buf.readUUID();
         ResourceLocation dimensionId = buf.readResourceLocation();
         double x = buf.readDouble();
         double y = buf.readDouble();
         double z = buf.readDouble();
         settings.sphereMaxRadius = buf.readFloat();
         settings.sphereExpandTicks = buf.readInt();
         settings.sphereImplodeTicks = buf.readInt();
         settings.torusMaxRadius = buf.readFloat();
         settings.ringThickness = buf.readFloat();
         settings.torusExpandTicks = buf.readInt();
         settings.torusFadeTicks = buf.readInt();
         settings.damage = buf.readFloat();
         settings.horizontalKnockback = buf.readFloat();
         settings.verticalKnockback = buf.readFloat();
         settings.angleDeg = buf.readFloat();
         settings.rotationDeg = buf.readFloat();
         settings.outerColor = buf.readInt();
         int ageTicks = buf.readInt();
         return new ShockwavePackets.SpawnMessage(id, dimensionId, x, y, z, settings, ageTicks);
      }

      public static void handle(ShockwavePackets.SpawnMessage msg, Supplier<Context> ctxSupplier) {
         Context ctx = ctxSupplier.get();
         ctx.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ShockwaveClient.handleSpawn(msg)));
         ctx.setPacketHandled(true);
      }
   }
}

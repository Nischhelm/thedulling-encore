package net.mcreator.thedulling;

import java.util.function.Supplier;
import net.mcreator.thedulling.client.ClientLightningVfxManager;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.network.NetworkEvent.Context;

public class SpawnLightningVfxS2CPacket {
   public final Vec3 start;
   public final Vec3 end;
   public final int durationTicks;
   public final int segments;
   public final double jaggedness;
   public final double thickness;
   public final int layers;
   public final int flickerEveryTicks;
   public final long seed;
   public final int r;
   public final int g;
   public final int b;
   public final int alpha;
   public final boolean fadeOut;

   public SpawnLightningVfxS2CPacket(
      Vec3 start,
      Vec3 end,
      int durationTicks,
      int segments,
      double jaggedness,
      double thickness,
      int layers,
      int flickerEveryTicks,
      long seed,
      int r,
      int g,
      int b,
      int alpha,
      boolean fadeOut
   ) {
      this.start = start;
      this.end = end;
      this.durationTicks = durationTicks;
      this.segments = segments;
      this.jaggedness = jaggedness;
      this.thickness = thickness;
      this.layers = layers;
      this.flickerEveryTicks = flickerEveryTicks;
      this.seed = seed;
      this.r = r;
      this.g = g;
      this.b = b;
      this.alpha = alpha;
      this.fadeOut = fadeOut;
   }

   public static void encode(SpawnLightningVfxS2CPacket message, FriendlyByteBuf buffer) {
      buffer.writeDouble(message.start.x);
      buffer.writeDouble(message.start.y);
      buffer.writeDouble(message.start.z);
      buffer.writeDouble(message.end.x);
      buffer.writeDouble(message.end.y);
      buffer.writeDouble(message.end.z);
      buffer.writeVarInt(message.durationTicks);
      buffer.writeVarInt(message.segments);
      buffer.writeDouble(message.jaggedness);
      buffer.writeDouble(message.thickness);
      buffer.writeVarInt(message.layers);
      buffer.writeVarInt(message.flickerEveryTicks);
      buffer.writeLong(message.seed);
      buffer.writeVarInt(message.r);
      buffer.writeVarInt(message.g);
      buffer.writeVarInt(message.b);
      buffer.writeVarInt(message.alpha);
      buffer.writeBoolean(message.fadeOut);
   }

   public static SpawnLightningVfxS2CPacket decode(FriendlyByteBuf buffer) {
      Vec3 start = new Vec3(buffer.readDouble(), buffer.readDouble(), buffer.readDouble());
      Vec3 end = new Vec3(buffer.readDouble(), buffer.readDouble(), buffer.readDouble());
      int durationTicks = buffer.readVarInt();
      int segments = buffer.readVarInt();
      double jaggedness = buffer.readDouble();
      double thickness = buffer.readDouble();
      int layers = buffer.readVarInt();
      int flickerEveryTicks = buffer.readVarInt();
      long seed = buffer.readLong();
      int r = buffer.readVarInt();
      int g = buffer.readVarInt();
      int b = buffer.readVarInt();
      int alpha = buffer.readVarInt();
      boolean fadeOut = buffer.readBoolean();
      return new SpawnLightningVfxS2CPacket(
         start, end, durationTicks, segments, jaggedness, thickness, layers, flickerEveryTicks, seed, r, g, b, alpha, fadeOut
      );
   }

   public static void handle(SpawnLightningVfxS2CPacket message, Supplier<Context> contextSupplier) {
      Context context = contextSupplier.get();
      context.enqueueWork(() -> {
         if (FMLEnvironment.dist == Dist.CLIENT) {
            ClientLightningVfxManager.spawn(message);
         }
      });
      context.setPacketHandled(true);
   }
}

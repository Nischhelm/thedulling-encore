package net.mcreator.thedulling.network;

import java.util.function.Supplier;
import net.mcreator.thedulling.client.renderer.ChronomancerVfxRenderer;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent.Context;

public class ChronomancerVfxS2CPacket {
   public static final int TYPE_BEAM = 1;
   public final int type;
   public final int duration;
   public final Vec3 a;
   public final Vec3 b;
   public final float radius;
   public final long seed;

   public ChronomancerVfxS2CPacket(int type, int duration, Vec3 a, Vec3 b, float radius, long seed) {
      this.type = type;
      this.duration = duration;
      this.a = a;
      this.b = b;
      this.radius = radius;
      this.seed = seed;
   }

   public static ChronomancerVfxS2CPacket beam(Vec3 start, Vec3 end, int duration, float radius, long seed) {
      return new ChronomancerVfxS2CPacket(1, duration, start, end, radius, seed);
   }

   public static void encode(ChronomancerVfxS2CPacket message, FriendlyByteBuf buffer) {
      buffer.writeVarInt(message.type);
      buffer.writeVarInt(message.duration);
      buffer.writeDouble(message.a.x);
      buffer.writeDouble(message.a.y);
      buffer.writeDouble(message.a.z);
      buffer.writeDouble(message.b.x);
      buffer.writeDouble(message.b.y);
      buffer.writeDouble(message.b.z);
      buffer.writeFloat(message.radius);
      buffer.writeLong(message.seed);
   }

   public static ChronomancerVfxS2CPacket decode(FriendlyByteBuf buffer) {
      int type = buffer.readVarInt();
      int duration = buffer.readVarInt();
      Vec3 a = new Vec3(buffer.readDouble(), buffer.readDouble(), buffer.readDouble());
      Vec3 b = new Vec3(buffer.readDouble(), buffer.readDouble(), buffer.readDouble());
      float radius = buffer.readFloat();
      long seed = buffer.readLong();
      return new ChronomancerVfxS2CPacket(type, duration, a, b, radius, seed);
   }

   public static void handle(ChronomancerVfxS2CPacket message, Supplier<Context> contextSupplier) {
      Context context = contextSupplier.get();
      context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ChronomancerVfxRenderer.addEffect(message)));
      context.setPacketHandled(true);
   }
}

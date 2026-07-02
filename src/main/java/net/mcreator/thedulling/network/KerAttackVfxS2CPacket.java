package net.mcreator.thedulling.network;

import java.util.function.Supplier;
import net.mcreator.thedulling.client.renderer.KerAttackVfxRenderer;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent.Context;

public class KerAttackVfxS2CPacket {
   public static final int TYPE_LANCE = 1;
   public static final int TYPE_ORB = 2;
   public static final int TYPE_BEAM = 3;
   public static final int TYPE_TORUS = 4;
   public static final int TYPE_SWEEP = 5;
   public static final int TYPE_ATTACHED_ORB = 6;
   public final int type;
   public final int duration;
   public final double ax;
   public final double ay;
   public final double az;
   public final double bx;
   public final double by;
   public final double bz;
   public final double cx;
   public final double cy;
   public final double cz;
   public final float scale;
   public final float extra;
   public final long seed;

   public KerAttackVfxS2CPacket(int type, int duration, Vec3 a, Vec3 b, Vec3 c, float scale, float extra, long seed) {
      this.type = type;
      this.duration = duration;
      this.ax = a.x;
      this.ay = a.y;
      this.az = a.z;
      this.bx = b.x;
      this.by = b.y;
      this.bz = b.z;
      this.cx = c.x;
      this.cy = c.y;
      this.cz = c.z;
      this.scale = scale;
      this.extra = extra;
      this.seed = seed;
   }

   public static KerAttackVfxS2CPacket lance(Vec3 start, Vec3 end, int duration, float scale, long seed) {
      return new KerAttackVfxS2CPacket(1, duration, start, end, Vec3.ZERO, scale, 0.0F, seed);
   }

   public static KerAttackVfxS2CPacket orb(Vec3 center, int duration, float scale, float mode, long seed) {
      return new KerAttackVfxS2CPacket(2, duration, center, Vec3.ZERO, Vec3.ZERO, scale, mode, seed);
   }

   public static KerAttackVfxS2CPacket beam(Vec3 start, Vec3 end, int duration, float radius, long seed) {
      return new KerAttackVfxS2CPacket(3, duration, start, end, Vec3.ZERO, radius, 0.0F, seed);
   }

   public static KerAttackVfxS2CPacket torus(Vec3 center, Vec3 axisEnd, int duration, float scale, long seed) {
      return new KerAttackVfxS2CPacket(4, duration, center, axisEnd, Vec3.ZERO, scale, 0.0F, seed);
   }

   public static KerAttackVfxS2CPacket sweep(Vec3 center, Vec3 target, int duration, float scale, long seed) {
      return new KerAttackVfxS2CPacket(5, duration, center, target, Vec3.ZERO, scale, 0.0F, seed);
   }

   public static void encode(KerAttackVfxS2CPacket msg, FriendlyByteBuf buf) {
      buf.writeInt(msg.type);
      buf.writeInt(msg.duration);
      buf.writeDouble(msg.ax);
      buf.writeDouble(msg.ay);
      buf.writeDouble(msg.az);
      buf.writeDouble(msg.bx);
      buf.writeDouble(msg.by);
      buf.writeDouble(msg.bz);
      buf.writeDouble(msg.cx);
      buf.writeDouble(msg.cy);
      buf.writeDouble(msg.cz);
      buf.writeFloat(msg.scale);
      buf.writeFloat(msg.extra);
      buf.writeLong(msg.seed);
   }

   public static KerAttackVfxS2CPacket attachedOrb(int entityId, Vec3 offset, int duration, float scale, float mode, long seed) {
      return new KerAttackVfxS2CPacket(6, duration, offset, new Vec3((double)entityId, 0.0, 0.0), Vec3.ZERO, scale, mode, seed);
   }

   public static KerAttackVfxS2CPacket decode(FriendlyByteBuf buf) {
      int type = buf.readInt();
      int duration = buf.readInt();
      Vec3 a = new Vec3(buf.readDouble(), buf.readDouble(), buf.readDouble());
      Vec3 b = new Vec3(buf.readDouble(), buf.readDouble(), buf.readDouble());
      Vec3 c = new Vec3(buf.readDouble(), buf.readDouble(), buf.readDouble());
      float scale = buf.readFloat();
      float extra = buf.readFloat();
      long seed = buf.readLong();
      return new KerAttackVfxS2CPacket(type, duration, a, b, c, scale, extra, seed);
   }

   public static void handle(KerAttackVfxS2CPacket msg, Supplier<Context> ctx) {
      Context context = ctx.get();
      context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> KerAttackVfxRenderer.addEffect(msg)));
      context.setPacketHandled(true);
   }

   public Vec3 a() {
      return new Vec3(this.ax, this.ay, this.az);
   }

   public Vec3 b() {
      return new Vec3(this.bx, this.by, this.bz);
   }

   public Vec3 c() {
      return new Vec3(this.cx, this.cy, this.cz);
   }
}

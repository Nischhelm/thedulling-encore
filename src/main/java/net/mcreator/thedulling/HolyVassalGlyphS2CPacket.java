package net.mcreator.thedulling;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent.Context;

public class HolyVassalGlyphS2CPacket {
   public final int entityId;
   public final double x;
   public final double y;
   public final double z;
   public final int age;
   public final int duration;
   public final boolean remove;

   public HolyVassalGlyphS2CPacket(int entityId, double x, double y, double z, int age, int duration, boolean remove) {
      this.entityId = entityId;
      this.x = x;
      this.y = y;
      this.z = z;
      this.age = age;
      this.duration = duration;
      this.remove = remove;
   }

   public static HolyVassalGlyphS2CPacket update(int entityId, double x, double y, double z, int age, int duration) {
      return new HolyVassalGlyphS2CPacket(entityId, x, y, z, age, duration, false);
   }

   public static HolyVassalGlyphS2CPacket remove(int entityId) {
      return new HolyVassalGlyphS2CPacket(entityId, 0.0, 0.0, 0.0, 0, 0, true);
   }

   public static void encode(HolyVassalGlyphS2CPacket msg, FriendlyByteBuf buf) {
      buf.writeInt(msg.entityId);
      buf.writeDouble(msg.x);
      buf.writeDouble(msg.y);
      buf.writeDouble(msg.z);
      buf.writeInt(msg.age);
      buf.writeInt(msg.duration);
      buf.writeBoolean(msg.remove);
   }

   public static HolyVassalGlyphS2CPacket decode(FriendlyByteBuf buf) {
      return new HolyVassalGlyphS2CPacket(buf.readInt(), buf.readDouble(), buf.readDouble(), buf.readDouble(), buf.readInt(), buf.readInt(), buf.readBoolean());
   }

   public static void handle(HolyVassalGlyphS2CPacket msg, Supplier<Context> ctx) {
      ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> HolyVassalGlyphRenderer.handlePacket(msg)));
      ctx.get().setPacketHandled(true);
   }
}

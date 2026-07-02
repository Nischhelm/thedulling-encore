package net.mcreator.thedulling.network;

import java.util.function.Supplier;
import net.mcreator.thedulling.client.CursebringerBeamVfxRenderer;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent.Context;

public class CurseBeamVfxS2CPacket {
   private final Vec3 from;
   private final Vec3 to;
   private final int durationTicks;

   public CurseBeamVfxS2CPacket(Vec3 from, Vec3 to, int durationTicks) {
      this.from = from;
      this.to = to;
      this.durationTicks = durationTicks;
   }

   public static void encode(CurseBeamVfxS2CPacket msg, FriendlyByteBuf buf) {
      buf.writeDouble(msg.from.x);
      buf.writeDouble(msg.from.y);
      buf.writeDouble(msg.from.z);
      buf.writeDouble(msg.to.x);
      buf.writeDouble(msg.to.y);
      buf.writeDouble(msg.to.z);
      buf.writeVarInt(msg.durationTicks);
   }

   public static CurseBeamVfxS2CPacket decode(FriendlyByteBuf buf) {
      Vec3 from = new Vec3(buf.readDouble(), buf.readDouble(), buf.readDouble());
      Vec3 to = new Vec3(buf.readDouble(), buf.readDouble(), buf.readDouble());
      int duration = buf.readVarInt();
      return new CurseBeamVfxS2CPacket(from, to, duration);
   }

   public static void handle(CurseBeamVfxS2CPacket msg, Supplier<Context> ctx) {
      ctx.get()
         .enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> CursebringerBeamVfxRenderer.addBeam(msg.from, msg.to, msg.durationTicks)));
      ctx.get().setPacketHandled(true);
   }
}

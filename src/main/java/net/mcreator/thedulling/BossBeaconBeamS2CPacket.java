package net.mcreator.thedulling;

import java.util.function.Supplier;
import net.mcreator.thedulling.client.BossBeaconClientData;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent.Context;

public class BossBeaconBeamS2CPacket {
   public final BlockPos pos;
   public final float r;
   public final float g;
   public final float b;
   public final int durationTicks;

   public BossBeaconBeamS2CPacket(BlockPos pos, float r, float g, float b, int durationTicks) {
      this.pos = pos;
      this.r = r;
      this.g = g;
      this.b = b;
      this.durationTicks = durationTicks;
   }

   public static void encode(BossBeaconBeamS2CPacket msg, FriendlyByteBuf buf) {
      buf.writeBlockPos(msg.pos);
      buf.writeFloat(msg.r);
      buf.writeFloat(msg.g);
      buf.writeFloat(msg.b);
      buf.writeInt(msg.durationTicks);
   }

   public static BossBeaconBeamS2CPacket decode(FriendlyByteBuf buf) {
      BlockPos pos = buf.readBlockPos();
      float r = buf.readFloat();
      float g = buf.readFloat();
      float b = buf.readFloat();
      int dur = buf.readInt();
      return new BossBeaconBeamS2CPacket(pos, r, g, b, dur);
   }

   public static void handle(BossBeaconBeamS2CPacket msg, Supplier<Context> ctxSupplier) {
      Context ctx = ctxSupplier.get();
      ctx.enqueueWork(
         () -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> BossBeaconClientData.addBeam(msg.pos, msg.r, msg.g, msg.b, msg.durationTicks))
      );
      ctx.setPacketHandled(true);
   }
}

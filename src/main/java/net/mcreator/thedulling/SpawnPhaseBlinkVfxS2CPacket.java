package net.mcreator.thedulling;

import java.util.function.Supplier;
import net.mcreator.thedulling.client.PhaseBlinkVfxRenderer;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent.Context;

public class SpawnPhaseBlinkVfxS2CPacket {
   private final double x;
   private final double y;
   private final double z;
   private final float maxRadius;
   private final int durationTicks;

   public SpawnPhaseBlinkVfxS2CPacket(double x, double y, double z, float maxRadius, int durationTicks) {
      this.x = x;
      this.y = y;
      this.z = z;
      this.maxRadius = maxRadius;
      this.durationTicks = durationTicks;
   }

   public static void encode(SpawnPhaseBlinkVfxS2CPacket msg, FriendlyByteBuf buf) {
      buf.writeDouble(msg.x);
      buf.writeDouble(msg.y);
      buf.writeDouble(msg.z);
      buf.writeFloat(msg.maxRadius);
      buf.writeVarInt(msg.durationTicks);
   }

   public static SpawnPhaseBlinkVfxS2CPacket decode(FriendlyByteBuf buf) {
      return new SpawnPhaseBlinkVfxS2CPacket(buf.readDouble(), buf.readDouble(), buf.readDouble(), buf.readFloat(), buf.readVarInt());
   }

   public static void handle(SpawnPhaseBlinkVfxS2CPacket msg, Supplier<Context> ctx) {
      Context context = ctx.get();
      context.enqueueWork(
         () -> DistExecutor.unsafeRunWhenOn(
               Dist.CLIENT, () -> () -> PhaseBlinkVfxRenderer.spawn(new Vec3(msg.x, msg.y, msg.z), msg.maxRadius, msg.durationTicks)
            )
      );
      context.setPacketHandled(true);
   }
}

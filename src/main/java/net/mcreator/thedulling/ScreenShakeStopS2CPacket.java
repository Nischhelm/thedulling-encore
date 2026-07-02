package net.mcreator.thedulling;

import java.util.function.Supplier;
import net.mcreator.thedulling.client.ScreenShakeManager;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent.Context;

public class ScreenShakeStopS2CPacket {
   public static void encode(ScreenShakeStopS2CPacket msg, FriendlyByteBuf buf) {
   }

   public static ScreenShakeStopS2CPacket decode(FriendlyByteBuf buf) {
      return new ScreenShakeStopS2CPacket();
   }

   public static void handle(ScreenShakeStopS2CPacket msg, Supplier<Context> ctx) {
      ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ScreenShakeManager.stopShake()));
      ctx.get().setPacketHandled(true);
   }
}

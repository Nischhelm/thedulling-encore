package net.mcreator.thedulling;

import java.util.function.Supplier;
import net.mcreator.thedulling.client.ScreenShakeManager;
import net.minecraft.client.Minecraft;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent.Context;

public class ScreenShakeS2CPacket {
   private final int ticks;
   private final float intensity;

   public ScreenShakeS2CPacket(int ticks, float intensity) {
      this.ticks = ticks;
      this.intensity = intensity;
   }

   public static void encode(ScreenShakeS2CPacket msg, FriendlyByteBuf buf) {
      buf.writeVarInt(msg.ticks);
      buf.writeFloat(msg.intensity);
   }

   public static ScreenShakeS2CPacket decode(FriendlyByteBuf buf) {
      int t = buf.readVarInt();
      float i = buf.readFloat();
      return new ScreenShakeS2CPacket(t, i);
   }

   public static void handle(ScreenShakeS2CPacket msg, Supplier<Context> ctx) {
      ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> {
               if (Minecraft.getInstance().level != null) {
                  ScreenShakeManager.startShake(msg.ticks, msg.intensity);
               }
            }));
      ctx.get().setPacketHandled(true);
   }
}

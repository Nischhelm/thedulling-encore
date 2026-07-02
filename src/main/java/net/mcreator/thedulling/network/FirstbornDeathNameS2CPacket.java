package net.mcreator.thedulling.network;

import java.util.function.Supplier;
import net.mcreator.thedulling.client.FirstbornDeathNameClientHandler;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent.Context;

public class FirstbornDeathNameS2CPacket {
   private final boolean streamerMode;
   private final String fallbackMinecraftName;

   public FirstbornDeathNameS2CPacket(boolean streamerMode, String fallbackMinecraftName) {
      this.streamerMode = streamerMode;
      this.fallbackMinecraftName = fallbackMinecraftName == null ? "player" : fallbackMinecraftName;
   }

   public static void encode(FirstbornDeathNameS2CPacket message, FriendlyByteBuf buffer) {
      buffer.writeBoolean(message.streamerMode);
      buffer.writeUtf(message.fallbackMinecraftName);
   }

   public static FirstbornDeathNameS2CPacket decode(FriendlyByteBuf buffer) {
      return new FirstbornDeathNameS2CPacket(buffer.readBoolean(), buffer.readUtf(32767));
   }

   public static void handle(FirstbornDeathNameS2CPacket message, Supplier<Context> contextSupplier) {
      Context context = contextSupplier.get();
      context.enqueueWork(
         () -> DistExecutor.unsafeRunWhenOn(
               Dist.CLIENT, () -> () -> FirstbornDeathNameClientHandler.handle(message.streamerMode, message.fallbackMinecraftName)
            )
      );
      context.setPacketHandled(true);
   }
}

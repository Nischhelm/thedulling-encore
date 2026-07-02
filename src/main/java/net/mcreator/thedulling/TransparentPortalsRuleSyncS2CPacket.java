package net.mcreator.thedulling;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent.Context;

public class TransparentPortalsRuleSyncS2CPacket {
   private final boolean enabled;

   public TransparentPortalsRuleSyncS2CPacket(boolean enabled) {
      this.enabled = enabled;
   }

   public static void encode(TransparentPortalsRuleSyncS2CPacket message, FriendlyByteBuf buffer) {
      buffer.writeBoolean(message.enabled);
   }

   public static TransparentPortalsRuleSyncS2CPacket decode(FriendlyByteBuf buffer) {
      return new TransparentPortalsRuleSyncS2CPacket(buffer.readBoolean());
   }

   public static void handle(TransparentPortalsRuleSyncS2CPacket message, Supplier<Context> contextSupplier) {
      Context context = contextSupplier.get();
      context.enqueueWork(() -> {
         if (context.getDirection().getReceptionSide().isClient()) {
            TransparentPortalsClientState.setEnabled(message.enabled);
         }
      });
      context.setPacketHandled(true);
   }
}

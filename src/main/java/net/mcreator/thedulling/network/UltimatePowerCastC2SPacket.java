package net.mcreator.thedulling.network;

import java.util.function.Supplier;
import net.mcreator.thedulling.item.RodOfUltimatePowerItem;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent.Context;

public class UltimatePowerCastC2SPacket {
   private final boolean pressed;

   public UltimatePowerCastC2SPacket(boolean pressed) {
      this.pressed = pressed;
   }

   public UltimatePowerCastC2SPacket(FriendlyByteBuf buffer) {
      this.pressed = buffer.readBoolean();
   }

   public static void encode(UltimatePowerCastC2SPacket msg, FriendlyByteBuf buffer) {
      buffer.writeBoolean(msg.pressed);
   }

   public static UltimatePowerCastC2SPacket decode(FriendlyByteBuf buffer) {
      return new UltimatePowerCastC2SPacket(buffer);
   }

   public static void handle(UltimatePowerCastC2SPacket msg, Supplier<Context> contextSupplier) {
      Context ctx = contextSupplier.get();
      ctx.enqueueWork(() -> {
         ServerPlayer player = ctx.getSender();
         if (player != null) {
            if (msg.pressed) {
               RodOfUltimatePowerItem.handlePrimaryStart(player);
            } else {
               RodOfUltimatePowerItem.handlePrimaryStop(player);
            }
         }
      });
      ctx.setPacketHandled(true);
   }
}

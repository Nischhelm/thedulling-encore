package net.mcreator.thedulling;

import java.util.function.Supplier;
import net.mcreator.thedulling.client.ManaClientData;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent.Context;

public class ManaSyncS2CPacket {
   private final int currentMana;
   private final int maxMana;

   public ManaSyncS2CPacket(int currentMana, int maxMana) {
      this.currentMana = currentMana;
      this.maxMana = maxMana;
   }

   public ManaSyncS2CPacket(FriendlyByteBuf buffer) {
      this.currentMana = buffer.readVarInt();
      this.maxMana = buffer.readVarInt();
   }

   public void toBytes(FriendlyByteBuf buffer) {
      buffer.writeVarInt(this.currentMana);
      buffer.writeVarInt(this.maxMana);
   }

   public static void handle(ManaSyncS2CPacket message, Supplier<Context> contextSupplier) {
      Context context = contextSupplier.get();
      context.enqueueWork(() -> ManaClientData.receive(message.currentMana, message.maxMana));
      context.setPacketHandled(true);
   }
}

package net.mcreator.thedulling.network;

import java.util.function.Supplier;
import net.mcreator.thedulling.client.AdapticonBossTimerHud;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent.Context;

public class AdapticonBossHudS2CPacket {
   private final boolean visible;
   private final int countdownTicks;

   public AdapticonBossHudS2CPacket(boolean visible, int countdownTicks) {
      this.visible = visible;
      this.countdownTicks = countdownTicks;
   }

   public AdapticonBossHudS2CPacket(FriendlyByteBuf buf) {
      this.visible = buf.readBoolean();
      this.countdownTicks = buf.readVarInt();
   }

   public void toBytes(FriendlyByteBuf buf) {
      buf.writeBoolean(this.visible);
      buf.writeVarInt(this.countdownTicks);
   }

   public boolean handle(Supplier<Context> supplier) {
      Context context = supplier.get();
      context.enqueueWork(() -> AdapticonBossTimerHud.handlePacket(this.visible, this.countdownTicks));
      context.setPacketHandled(true);
      return true;
   }
}

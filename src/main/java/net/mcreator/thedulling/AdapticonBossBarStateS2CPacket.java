package net.mcreator.thedulling;

import java.util.UUID;
import java.util.function.Supplier;
import net.mcreator.thedulling.client.AdapticonBossBarClientData;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent.Context;

public class AdapticonBossBarStateS2CPacket {
   private final UUID bossBarId;
   private final int phase;
   private final int mode;
   private final boolean remove;

   public AdapticonBossBarStateS2CPacket(UUID bossBarId, int phase, int mode, boolean remove) {
      this.bossBarId = bossBarId;
      this.phase = phase;
      this.mode = mode;
      this.remove = remove;
   }

   public AdapticonBossBarStateS2CPacket(FriendlyByteBuf buf) {
      this.bossBarId = buf.readUUID();
      this.phase = buf.readVarInt();
      this.mode = buf.readVarInt();
      this.remove = buf.readBoolean();
   }

   public void toBytes(FriendlyByteBuf buf) {
      buf.writeUUID(this.bossBarId);
      buf.writeVarInt(this.phase);
      buf.writeVarInt(this.mode);
      buf.writeBoolean(this.remove);
   }

   public boolean handle(Supplier<Context> supplier) {
      Context context = supplier.get();
      context.enqueueWork(() -> {
         if (this.remove) {
            AdapticonBossBarClientData.remove(this.bossBarId);
         } else {
            AdapticonBossBarClientData.put(this.bossBarId, this.phase, this.mode);
         }
      });
      context.setPacketHandled(true);
      return true;
   }
}

package net.mcreator.thedulling.network;

import java.util.function.Supplier;
import net.mcreator.thedulling.client.CursebringerBeamVfxRenderer;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent.Context;

public class CurseChargeVfxS2CPacket {
   private final int entityId;
   private final int durationTicks;

   public CurseChargeVfxS2CPacket(int entityId, int durationTicks) {
      this.entityId = entityId;
      this.durationTicks = durationTicks;
   }

   public static void encode(CurseChargeVfxS2CPacket msg, FriendlyByteBuf buf) {
      buf.writeInt(msg.entityId);
      buf.writeVarInt(msg.durationTicks);
   }

   public static CurseChargeVfxS2CPacket decode(FriendlyByteBuf buf) {
      return new CurseChargeVfxS2CPacket(buf.readInt(), buf.readVarInt());
   }

   public static void handle(CurseChargeVfxS2CPacket msg, Supplier<Context> ctx) {
      ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> {
               if (msg.durationTicks > 0) {
                  CursebringerBeamVfxRenderer.addOrRestartCharge(msg.entityId, msg.durationTicks);
               } else {
                  CursebringerBeamVfxRenderer.removeCharge(msg.entityId);
               }
            }));
      ctx.get().setPacketHandled(true);
   }
}

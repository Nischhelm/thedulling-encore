package net.mcreator.thedulling.network;

import java.util.function.Supplier;
import net.mcreator.thedulling.client.EnchantedClientState;
import net.minecraft.client.Minecraft;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent.Context;

public class EnchantedSyncS2CPacket {
   public final int entityId;
   public final boolean enchanted;

   public EnchantedSyncS2CPacket(int entityId, boolean enchanted) {
      this.entityId = entityId;
      this.enchanted = enchanted;
   }

   public static void encode(EnchantedSyncS2CPacket msg, FriendlyByteBuf buf) {
      buf.writeInt(msg.entityId);
      buf.writeBoolean(msg.enchanted);
   }

   public static EnchantedSyncS2CPacket decode(FriendlyByteBuf buf) {
      return new EnchantedSyncS2CPacket(buf.readInt(), buf.readBoolean());
   }

   public static void handle(EnchantedSyncS2CPacket msg, Supplier<Context> ctxSup) {
      Context ctx = ctxSup.get();
      ctx.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> {
               EnchantedClientState.setEnchanted(msg.entityId, msg.enchanted);
               Minecraft mc = Minecraft.getInstance();
               if (mc.level != null && mc.level.getEntity(msg.entityId) instanceof LivingEntity le) {
                  le.refreshDimensions();
               }
            }));
      ctx.setPacketHandled(true);
   }
}

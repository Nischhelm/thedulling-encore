package net.mcreator.thedulling.network;

import java.util.function.Supplier;
import net.mcreator.thedulling.client.StatueAnimFreezeCache;
import net.mcreator.thedulling.client.StatueClientState;
import net.minecraft.client.Minecraft;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent.Context;

public class StatueSyncS2CPacket {
   public final int entityId;
   public final boolean statue;
   public final float yaw;
   public final float pitch;
   public final float headYaw;
   public final float bodyYaw;

   public StatueSyncS2CPacket(int entityId, boolean statue, float yaw, float pitch, float headYaw, float bodyYaw) {
      this.entityId = entityId;
      this.statue = statue;
      this.yaw = yaw;
      this.pitch = pitch;
      this.headYaw = headYaw;
      this.bodyYaw = bodyYaw;
   }

   public static void encode(StatueSyncS2CPacket msg, FriendlyByteBuf buf) {
      buf.writeInt(msg.entityId);
      buf.writeBoolean(msg.statue);
      buf.writeFloat(msg.yaw);
      buf.writeFloat(msg.pitch);
      buf.writeFloat(msg.headYaw);
      buf.writeFloat(msg.bodyYaw);
   }

   public static StatueSyncS2CPacket decode(FriendlyByteBuf buf) {
      return new StatueSyncS2CPacket(buf.readInt(), buf.readBoolean(), buf.readFloat(), buf.readFloat(), buf.readFloat(), buf.readFloat());
   }

   public static void handle(StatueSyncS2CPacket msg, Supplier<Context> ctxSup) {
      Context ctx = ctxSup.get();
      ctx.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> {
               StatueClientState.set(msg.entityId, msg.statue, msg.yaw, msg.pitch, msg.headYaw, msg.bodyYaw);
               Minecraft mc = Minecraft.getInstance();
               if (mc.level != null && mc.level.getEntity(msg.entityId) instanceof LivingEntity le && !msg.statue) {
                  StatueAnimFreezeCache.remove(msg.entityId);
                  le.setNoGravity(false);
               }
            }));
      ctx.setPacketHandled(true);
   }
}

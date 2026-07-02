package net.mcreator.thedulling.network;

import java.util.function.Supplier;
import net.mcreator.thedulling.GrievingHookEntity;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent.Context;

public class GrievingHookSwingPacket {
   private final int hookId;
   private final boolean swinging;

   public GrievingHookSwingPacket(int hookId, boolean swinging) {
      this.hookId = hookId;
      this.swinging = swinging;
   }

   public static void encode(GrievingHookSwingPacket msg, FriendlyByteBuf buf) {
      buf.writeInt(msg.hookId);
      buf.writeBoolean(msg.swinging);
   }

   public static GrievingHookSwingPacket decode(FriendlyByteBuf buf) {
      return new GrievingHookSwingPacket(buf.readInt(), buf.readBoolean());
   }

   public static void handle(GrievingHookSwingPacket msg, Supplier<Context> ctxSupplier) {
      Context ctx = ctxSupplier.get();
      ctx.enqueueWork(() -> {
         ServerPlayer sender = ctx.getSender();
         if (sender != null) {
            if (sender.level().getEntity(msg.hookId) instanceof GrievingHookEntity hook && hook.isOwnedBy(sender)) {
               hook.setSwingMode(msg.swinging);
            }
         }
      });
      ctx.setPacketHandled(true);
   }
}

package net.mcreator.thedulling;

import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction.Axis;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.InteractionHand;
import net.minecraftforge.network.NetworkEvent.Context;

public class WandOfBuildingConfirmMessage {
   private final InteractionHand hand;
   private final Axis axis;
   private final BlockPos corner;

   public WandOfBuildingConfirmMessage(InteractionHand hand, Axis axis, BlockPos corner) {
      this.hand = hand;
      this.axis = axis;
      this.corner = corner;
   }

   public WandOfBuildingConfirmMessage(FriendlyByteBuf buf) {
      this.hand = (InteractionHand)buf.readEnum(InteractionHand.class);
      this.axis = (Axis)buf.readEnum(Axis.class);
      this.corner = buf.readBlockPos();
   }

   public static void buffer(WandOfBuildingConfirmMessage msg, FriendlyByteBuf buf) {
      buf.writeEnum(msg.hand);
      buf.writeEnum(msg.axis);
      buf.writeBlockPos(msg.corner);
   }

   public static void handler(WandOfBuildingConfirmMessage msg, Supplier<Context> contextSupplier) {
      Context context = contextSupplier.get();
      context.enqueueWork(() -> {
         if (context.getSender() != null) {
            WandOfBuildingServer.confirm(context.getSender(), msg.hand, msg.axis, msg.corner);
         }
      });
      context.setPacketHandled(true);
   }
}

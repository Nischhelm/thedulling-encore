package net.mcreator.thedulling;

import java.util.function.Supplier;
import net.mcreator.thedulling.client.FirstbornVortexTendrilRenderer;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent.Context;

public class FirstbornVortexTendrilS2CPacket {
   public static final int ACTION_ADD = 0;
   public static final int ACTION_REMOVE = 1;
   public static final int ACTION_CLEAR_OWNER = 2;
   public final int action;
   public final int tendrilId;
   public final int ownerEntityId;
   public final int targetEntityId;
   public final double targetX;
   public final double targetY;
   public final double targetZ;
   public final double rootNormalX;
   public final double rootNormalY;
   public final double rootNormalZ;
   public final int extendTicks;
   public final int holdTicks;
   public final int retractTicks;
   public final long seed;

   public FirstbornVortexTendrilS2CPacket(
      int action,
      int tendrilId,
      int ownerEntityId,
      int targetEntityId,
      double targetX,
      double targetY,
      double targetZ,
      double rootNormalX,
      double rootNormalY,
      double rootNormalZ,
      int extendTicks,
      int holdTicks,
      int retractTicks,
      long seed
   ) {
      this.action = action;
      this.tendrilId = tendrilId;
      this.ownerEntityId = ownerEntityId;
      this.targetEntityId = targetEntityId;
      this.targetX = targetX;
      this.targetY = targetY;
      this.targetZ = targetZ;
      this.rootNormalX = rootNormalX;
      this.rootNormalY = rootNormalY;
      this.rootNormalZ = rootNormalZ;
      this.extendTicks = Math.max(1, extendTicks);
      this.holdTicks = Math.max(0, holdTicks);
      this.retractTicks = Math.max(1, retractTicks);
      this.seed = seed;
   }

   public static FirstbornVortexTendrilS2CPacket add(
      int tendrilId,
      int ownerEntityId,
      int targetEntityId,
      double targetX,
      double targetY,
      double targetZ,
      double rootNormalX,
      double rootNormalY,
      double rootNormalZ,
      int extendTicks,
      int holdTicks,
      int retractTicks,
      long seed
   ) {
      return new FirstbornVortexTendrilS2CPacket(
         0,
         tendrilId,
         ownerEntityId,
         targetEntityId,
         targetX,
         targetY,
         targetZ,
         rootNormalX,
         rootNormalY,
         rootNormalZ,
         extendTicks,
         holdTicks,
         retractTicks,
         seed
      );
   }

   public static FirstbornVortexTendrilS2CPacket remove(int tendrilId) {
      return new FirstbornVortexTendrilS2CPacket(1, tendrilId, -1, -1, 0.0, 0.0, 0.0, 0.0, 1.0, 0.0, 1, 0, 1, 0L);
   }

   public static FirstbornVortexTendrilS2CPacket clearOwner(int ownerEntityId) {
      return new FirstbornVortexTendrilS2CPacket(2, -1, ownerEntityId, -1, 0.0, 0.0, 0.0, 0.0, 1.0, 0.0, 1, 0, 1, 0L);
   }

   public static void encode(FirstbornVortexTendrilS2CPacket msg, FriendlyByteBuf buf) {
      buf.writeInt(msg.action);
      buf.writeInt(msg.tendrilId);
      buf.writeInt(msg.ownerEntityId);
      buf.writeInt(msg.targetEntityId);
      buf.writeDouble(msg.targetX);
      buf.writeDouble(msg.targetY);
      buf.writeDouble(msg.targetZ);
      buf.writeDouble(msg.rootNormalX);
      buf.writeDouble(msg.rootNormalY);
      buf.writeDouble(msg.rootNormalZ);
      buf.writeInt(msg.extendTicks);
      buf.writeInt(msg.holdTicks);
      buf.writeInt(msg.retractTicks);
      buf.writeLong(msg.seed);
   }

   public static FirstbornVortexTendrilS2CPacket decode(FriendlyByteBuf buf) {
      return new FirstbornVortexTendrilS2CPacket(
         buf.readInt(),
         buf.readInt(),
         buf.readInt(),
         buf.readInt(),
         buf.readDouble(),
         buf.readDouble(),
         buf.readDouble(),
         buf.readDouble(),
         buf.readDouble(),
         buf.readDouble(),
         buf.readInt(),
         buf.readInt(),
         buf.readInt(),
         buf.readLong()
      );
   }

   public static void handle(FirstbornVortexTendrilS2CPacket msg, Supplier<Context> ctx) {
      Context context = ctx.get();
      context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> FirstbornVortexTendrilRenderer.handlePacket(msg)));
      context.setPacketHandled(true);
   }
}

package net.mcreator.thedulling;

import java.util.UUID;
import java.util.function.Supplier;
import net.mcreator.thedulling.client.UniverseBeamClientRenderer;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent.Context;

public class UniverseBeamS2CPacket {
   public final UUID attackId;
   public final Vec3 origin;
   public final int targetEntityId;
   public final Vec3 initialTargetPoint;
   public final long seed;
   public final int side;

   public UniverseBeamS2CPacket(UUID attackId, Vec3 origin, int targetEntityId, Vec3 initialTargetPoint, long seed, int side) {
      this.attackId = attackId;
      this.origin = origin;
      this.targetEntityId = targetEntityId;
      this.initialTargetPoint = initialTargetPoint;
      this.seed = seed;
      this.side = side;
   }

   public static void encode(UniverseBeamS2CPacket msg, FriendlyByteBuf buf) {
      buf.writeUUID(msg.attackId);
      buf.writeDouble(msg.origin.x);
      buf.writeDouble(msg.origin.y);
      buf.writeDouble(msg.origin.z);
      buf.writeInt(msg.targetEntityId);
      buf.writeDouble(msg.initialTargetPoint.x);
      buf.writeDouble(msg.initialTargetPoint.y);
      buf.writeDouble(msg.initialTargetPoint.z);
      buf.writeLong(msg.seed);
      buf.writeInt(msg.side);
   }

   public static UniverseBeamS2CPacket decode(FriendlyByteBuf buf) {
      UUID attackId = buf.readUUID();
      Vec3 origin = new Vec3(buf.readDouble(), buf.readDouble(), buf.readDouble());
      int targetEntityId = buf.readInt();
      Vec3 initialTargetPoint = new Vec3(buf.readDouble(), buf.readDouble(), buf.readDouble());
      long seed = buf.readLong();
      int side = buf.readInt();
      return new UniverseBeamS2CPacket(attackId, origin, targetEntityId, initialTargetPoint, seed, side);
   }

   public static void handle(UniverseBeamS2CPacket msg, Supplier<Context> ctx) {
      ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> UniverseBeamClientRenderer.handlePacket(msg)));
      ctx.get().setPacketHandled(true);
   }
}

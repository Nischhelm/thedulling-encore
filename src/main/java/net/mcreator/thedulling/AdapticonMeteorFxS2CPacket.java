package net.mcreator.thedulling;

import java.util.UUID;
import java.util.function.Supplier;
import net.mcreator.thedulling.client.AdapticonMeteorClientFx;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkEvent.Context;

public class AdapticonMeteorFxS2CPacket {
   private final UUID id;
   private final Vec3 startPos;
   private final Vec3 impactPos;
   private final long startTick;
   private final int fallTicks;
   private final float verticalYawDeg;

   public AdapticonMeteorFxS2CPacket(UUID id, Vec3 startPos, Vec3 impactPos, long startTick, int fallTicks, float verticalYawDeg) {
      this.id = id;
      this.startPos = startPos;
      this.impactPos = impactPos;
      this.startTick = startTick;
      this.fallTicks = fallTicks;
      this.verticalYawDeg = verticalYawDeg;
   }

   public AdapticonMeteorFxS2CPacket(FriendlyByteBuf buf) {
      this.id = buf.readUUID();
      this.startPos = new Vec3(buf.readDouble(), buf.readDouble(), buf.readDouble());
      this.impactPos = new Vec3(buf.readDouble(), buf.readDouble(), buf.readDouble());
      this.startTick = buf.readLong();
      this.fallTicks = buf.readVarInt();
      this.verticalYawDeg = buf.readFloat();
   }

   public void toBytes(FriendlyByteBuf buf) {
      buf.writeUUID(this.id);
      buf.writeDouble(this.startPos.x);
      buf.writeDouble(this.startPos.y);
      buf.writeDouble(this.startPos.z);
      buf.writeDouble(this.impactPos.x);
      buf.writeDouble(this.impactPos.y);
      buf.writeDouble(this.impactPos.z);
      buf.writeLong(this.startTick);
      buf.writeVarInt(this.fallTicks);
      buf.writeFloat(this.verticalYawDeg);
   }

   public boolean handle(Supplier<Context> supplier) {
      Context context = supplier.get();
      context.enqueueWork(() -> AdapticonMeteorClientFx.start(this.id, this.startPos, this.impactPos, this.startTick, this.fallTicks, this.verticalYawDeg));
      context.setPacketHandled(true);
      return true;
   }
}

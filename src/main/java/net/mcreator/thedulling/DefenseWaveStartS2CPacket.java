package net.mcreator.thedulling;

import java.util.UUID;
import java.util.function.Supplier;
import net.mcreator.thedulling.client.DefenseWaveClient;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkEvent.Context;

public class DefenseWaveStartS2CPacket {
   private final UUID id;
   private final ResourceLocation dimensionId;
   private final double x;
   private final double y;
   private final double z;
   private final long startGameTime;

   public DefenseWaveStartS2CPacket(UUID id, ResourceLocation dimensionId, double x, double y, double z, long startGameTime) {
      this.id = id;
      this.dimensionId = dimensionId;
      this.x = x;
      this.y = y;
      this.z = z;
      this.startGameTime = startGameTime;
   }

   public DefenseWaveStartS2CPacket(FriendlyByteBuf buf) {
      this.id = buf.readUUID();
      this.dimensionId = buf.readResourceLocation();
      this.x = buf.readDouble();
      this.y = buf.readDouble();
      this.z = buf.readDouble();
      this.startGameTime = buf.readLong();
   }

   public void toBytes(FriendlyByteBuf buf) {
      buf.writeUUID(this.id);
      buf.writeResourceLocation(this.dimensionId);
      buf.writeDouble(this.x);
      buf.writeDouble(this.y);
      buf.writeDouble(this.z);
      buf.writeLong(this.startGameTime);
   }

   public boolean handle(Supplier<Context> supplier) {
      Context context = supplier.get();
      context.enqueueWork(() -> DefenseWaveClient.handleStart(this.id, this.dimensionId, new Vec3(this.x, this.y, this.z), this.startGameTime));
      context.setPacketHandled(true);
      return true;
   }
}

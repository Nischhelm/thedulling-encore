package net.mcreator.thedulling.network;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.mcreator.thedulling.client.renderer.ConvictionChainRenderer;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkEvent.Context;

public class ConvictionChainsStartS2CPacket {
   private final int targetEntityId;
   private final String dimensionId;
   private final int durationTicks;
   private final boolean wasAirborne;
   private final List<Vec3> anchors;

   public ConvictionChainsStartS2CPacket(int targetEntityId, String dimensionId, int durationTicks, boolean wasAirborne, List<Vec3> anchors) {
      this.targetEntityId = targetEntityId;
      this.dimensionId = dimensionId;
      this.durationTicks = durationTicks;
      this.wasAirborne = wasAirborne;
      this.anchors = anchors;
   }

   public ConvictionChainsStartS2CPacket(FriendlyByteBuf buffer) {
      this.targetEntityId = buffer.readInt();
      this.dimensionId = buffer.readUtf();
      this.durationTicks = buffer.readVarInt();
      this.wasAirborne = buffer.readBoolean();
      int size = buffer.readVarInt();
      this.anchors = new ArrayList<>(size);

      for (int i = 0; i < size; i++) {
         this.anchors.add(new Vec3(buffer.readDouble(), buffer.readDouble(), buffer.readDouble()));
      }
   }

   public static void encode(ConvictionChainsStartS2CPacket msg, FriendlyByteBuf buffer) {
      buffer.writeInt(msg.targetEntityId);
      buffer.writeUtf(msg.dimensionId);
      buffer.writeVarInt(msg.durationTicks);
      buffer.writeBoolean(msg.wasAirborne);
      buffer.writeVarInt(msg.anchors.size());

      for (Vec3 v : msg.anchors) {
         buffer.writeDouble(v.x);
         buffer.writeDouble(v.y);
         buffer.writeDouble(v.z);
      }
   }

   public static ConvictionChainsStartS2CPacket decode(FriendlyByteBuf buffer) {
      return new ConvictionChainsStartS2CPacket(buffer);
   }

   public static void handle(ConvictionChainsStartS2CPacket msg, Supplier<Context> contextSupplier) {
      Context ctx = contextSupplier.get();
      ctx.enqueueWork(() -> ConvictionChainRenderer.startBind(msg.targetEntityId, msg.dimensionId, msg.durationTicks, msg.wasAirborne, msg.anchors));
      ctx.setPacketHandled(true);
   }
}

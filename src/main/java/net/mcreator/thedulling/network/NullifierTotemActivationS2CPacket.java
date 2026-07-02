package net.mcreator.thedulling.network;

import java.util.function.Supplier;
import net.mcreator.thedulling.init.ThedullingModItems;
import net.minecraft.client.Minecraft;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent.Context;

public class NullifierTotemActivationS2CPacket {
   public static void encode(NullifierTotemActivationS2CPacket message, FriendlyByteBuf buffer) {
   }

   public static NullifierTotemActivationS2CPacket decode(FriendlyByteBuf buffer) {
      return new NullifierTotemActivationS2CPacket();
   }

   public static void handle(NullifierTotemActivationS2CPacket message, Supplier<Context> contextSupplier) {
      Context context = contextSupplier.get();
      context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> NullifierTotemActivationS2CPacket.ClientHandler::handle));
      context.setPacketHandled(true);
   }

   private static class ClientHandler {
      private static void handle() {
         Minecraft minecraft = Minecraft.getInstance();
         if (minecraft.player != null && minecraft.level != null) {
            minecraft.gameRenderer.displayItemActivation(new ItemStack((ItemLike)ThedullingModItems.NULLIFIER_TOTEM.get()));
            minecraft.particleEngine.createTrackingEmitter(minecraft.player, ParticleTypes.TOTEM_OF_UNDYING, 30);
         }
      }
   }
}

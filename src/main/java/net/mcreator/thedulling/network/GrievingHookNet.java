package net.mcreator.thedulling.network;

import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry.ChannelBuilder;
import net.minecraftforge.network.simple.SimpleChannel;

public class GrievingHookNet {
   private static final String PROTOCOL = "1";
   private static int id = 0;
   public static final SimpleChannel CHANNEL = ChannelBuilder.named(ResourceLocation.fromNamespaceAndPath("thedulling", "grieving_hook_net"))
      .networkProtocolVersion(() -> "1")
      .clientAcceptedVersions("1"::equals)
      .serverAcceptedVersions("1"::equals)
      .simpleChannel();

   public static void init() {
      CHANNEL.messageBuilder(GrievingHookSwingPacket.class, id++, NetworkDirection.PLAY_TO_SERVER)
         .encoder(GrievingHookSwingPacket::encode)
         .decoder(GrievingHookSwingPacket::decode)
         .consumerMainThread(GrievingHookSwingPacket::handle)
         .add();
   }
}

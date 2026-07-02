package net.mcreator.thedulling.client;

import net.mcreator.thedulling.BloodRainSyncS2CPacket;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

@OnlyIn(Dist.CLIENT)
public class BloodRainClientPacketHandler {
   public static void handle(BloodRainSyncS2CPacket message) {
      BloodRainClientState.setActive(message.active);
   }
}

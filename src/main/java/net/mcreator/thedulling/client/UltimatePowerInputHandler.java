package net.mcreator.thedulling.client;

import net.mcreator.thedulling.DullingNetwork;
import net.mcreator.thedulling.init.ThedullingModItems;
import net.mcreator.thedulling.network.UltimatePowerCastC2SPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.item.Item;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "thedulling",
   value = {Dist.CLIENT},
   bus = Bus.FORGE
)
public final class UltimatePowerInputHandler {
   private static boolean wasAttackDown = false;

   private UltimatePowerInputHandler() {
   }

   @SubscribeEvent
   public static void onClientTick(ClientTickEvent event) {
      if (event.phase == Phase.END) {
         Minecraft mc = Minecraft.getInstance();
         LocalPlayer player = mc.player;
         if (player == null) {
            wasAttackDown = false;
         } else {
            boolean holdingUltimate = player.getMainHandItem().is((Item)ThedullingModItems.ROD_OF_ULTIMATE_POWER.get());
            boolean attackDown = holdingUltimate && mc.screen == null && mc.options.keyAttack.isDown();
            if (attackDown && !wasAttackDown) {
               DullingNetwork.CHANNEL.sendToServer(new UltimatePowerCastC2SPacket(true));
            } else if (!attackDown && wasAttackDown) {
               DullingNetwork.CHANNEL.sendToServer(new UltimatePowerCastC2SPacket(false));
            }

            wasAttackDown = attackDown;
         }
      }
   }
}

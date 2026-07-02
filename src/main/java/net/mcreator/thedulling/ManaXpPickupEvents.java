package net.mcreator.thedulling;

import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.entity.player.PlayerXpEvent.PickupXp;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "thedulling",
   bus = Bus.FORGE
)
public class ManaXpPickupEvents {
   @SubscribeEvent
   public static void onPickupXp(PickupXp event) {
      if (event.getEntity() instanceof ServerPlayer serverPlayer) {
         int xpAmount = event.getOrb().value;
         if (xpAmount > 0) {
            ManaPlayerData.addXpTowardMana(serverPlayer, xpAmount);
         }
      }
   }
}

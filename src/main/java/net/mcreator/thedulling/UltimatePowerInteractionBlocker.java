package net.mcreator.thedulling;

import net.mcreator.thedulling.init.ThedullingModItems;
import net.minecraft.world.item.Item;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent.LeftClickBlock;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "thedulling",
   bus = Bus.FORGE
)
public final class UltimatePowerInteractionBlocker {
   private UltimatePowerInteractionBlocker() {
   }

   @SubscribeEvent
   public static void onAttackEntity(AttackEntityEvent event) {
      if (event.getEntity().getMainHandItem().is((Item)ThedullingModItems.ROD_OF_ULTIMATE_POWER.get())) {
         event.setCanceled(true);
      }
   }

   @SubscribeEvent
   public static void onLeftClickBlock(LeftClickBlock event) {
      if (event.getEntity().getMainHandItem().is((Item)ThedullingModItems.ROD_OF_ULTIMATE_POWER.get())) {
         event.setCanceled(true);
      }
   }
}

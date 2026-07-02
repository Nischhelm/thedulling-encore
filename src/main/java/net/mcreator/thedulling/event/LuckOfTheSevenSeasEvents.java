package net.mcreator.thedulling.event;

import net.mcreator.thedulling.enchantment.FishingAncientHooks;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.player.ItemFishedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "thedulling",
   bus = Bus.FORGE
)
public class LuckOfTheSevenSeasEvents {
   @SubscribeEvent
   public static void onItemFished(ItemFishedEvent event) {
      Player player = event.getEntity();
      if (player != null) {
         if (!player.level().isClientSide()) {
            ItemStack rod = FishingAncientHooks.getHeldLuckOfTheSevenSeasRod(player);
            if (!rod.isEmpty()) {
               if (!event.getDrops().isEmpty()) {
                  if (!(player.getRandom().nextFloat() >= 0.1F)) {
                     for (ItemStack drop : event.getDrops()) {
                        if (drop != null && !drop.isEmpty()) {
                           ItemStack extra = drop.copy();
                           boolean inserted = player.getInventory().add(extra);
                           player.containerMenu.broadcastChanges();
                           if (!inserted || !extra.isEmpty()) {
                              ItemEntity itemEntity = new ItemEntity(player.level(), player.getX(), player.getY() + 0.5, player.getZ(), extra);
                              itemEntity.setDefaultPickUpDelay();
                              player.level().addFreshEntity(itemEntity);
                           }
                        }
                     }
                  }
               }
            }
         }
      }
   }
}

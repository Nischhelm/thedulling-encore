package net.mcreator.thedulling.event;

import net.mcreator.thedulling.util.ElderwoodToolEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.level.BlockEvent.BreakEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "thedulling",
   bus = Bus.FORGE
)
public class ElderwoodToolEvents {
   @SubscribeEvent
   public static void onBlockBreak(BreakEvent event) {
      Player player = event.getPlayer();
      if (player != null) {
         int xp = event.getExpToDrop();
         if (xp > 0) {
            ItemStack held = player.getMainHandItem();
            if (ElderwoodToolEffects.isElderwoodXpTool(held)) {
               event.setExpToDrop(xp * 2);
            }
         }
      }
   }
}

package net.mcreator.thedulling.event;

import net.mcreator.thedulling.init.ThedullingModEnchantments;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraftforge.event.level.BlockEvent.BreakEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "thedulling",
   bus = Bus.FORGE
)
public class GloriousFortuneEvents {
   @SubscribeEvent
   public static void onBlockBreak(BreakEvent event) {
      if (event.getPlayer() != null) {
         if (!event.getPlayer().level().isClientSide()) {
            ItemStack tool = event.getPlayer().getMainHandItem();
            if (!tool.isEmpty()) {
               int lvl = EnchantmentHelper.getItemEnchantmentLevel((Enchantment)ThedullingModEnchantments.GLORIOUS_FORTUNE.get(), tool);
               if (lvl > 0) {
                  if (event.getPlayer().getRandom().nextFloat() < 0.5F) {
                     int bonus = 1 + event.getPlayer().getRandom().nextInt(2);
                     event.setExpToDrop(event.getExpToDrop() + bonus);
                  }
               }
            }
         }
      }
   }
}

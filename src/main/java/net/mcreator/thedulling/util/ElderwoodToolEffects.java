package net.mcreator.thedulling.util;

import net.mcreator.thedulling.init.ThedullingModItems;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public class ElderwoodToolEffects {
   public static boolean isElderwoodXpTool(ItemStack stack) {
      return stack.is((Item)ThedullingModItems.ELDERWOOD_HOE.get())
         || stack.is((Item)ThedullingModItems.ELDERWOOD_SHOVEL.get())
         || stack.is((Item)ThedullingModItems.ELDERWOOD_PICKAXE.get());
   }
}

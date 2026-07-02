package net.mcreator.thedulling.item;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.Item.Properties;

public class GazeRodItem extends Item {
   public GazeRodItem() {
      super(new Properties().stacksTo(64).rarity(Rarity.COMMON));
   }
}

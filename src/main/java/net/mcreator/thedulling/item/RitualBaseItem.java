package net.mcreator.thedulling.item;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.Item.Properties;

public class RitualBaseItem extends Item {
   public RitualBaseItem() {
      super(new Properties().stacksTo(2).rarity(Rarity.COMMON));
   }
}

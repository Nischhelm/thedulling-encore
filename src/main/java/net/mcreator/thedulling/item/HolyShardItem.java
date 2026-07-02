package net.mcreator.thedulling.item;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.Item.Properties;

public class HolyShardItem extends Item {
   public HolyShardItem() {
      super(new Properties().stacksTo(64).rarity(Rarity.RARE));
   }
}

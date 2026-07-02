package net.mcreator.thedulling.item;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.Item.Properties;

public class RawOlivineItem extends Item {
   public RawOlivineItem() {
      super(new Properties().stacksTo(64).rarity(Rarity.UNCOMMON));
   }
}

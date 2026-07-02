package net.mcreator.thedulling.item;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.Item.Properties;

public class KerMetalNuggetItem extends Item {
   public KerMetalNuggetItem() {
      super(new Properties().stacksTo(64).rarity(Rarity.UNCOMMON));
   }
}

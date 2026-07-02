package net.mcreator.thedulling.item;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.Item.Properties;

public class SavageBoneItem extends Item {
   public SavageBoneItem() {
      super(new Properties().stacksTo(64).rarity(Rarity.UNCOMMON));
   }
}

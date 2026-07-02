package net.mcreator.thedulling.item;

import net.mcreator.thedulling.init.ThedullingModEntities;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.Item.Properties;
import net.minecraftforge.common.ForgeSpawnEggItem;

public class AncientSquidSpawnEggItem extends ForgeSpawnEggItem {
   public AncientSquidSpawnEggItem() {
      super(() -> (EntityType)ThedullingModEntities.ANCIENT_SQUID.get(), 7238767, 13223090, new Properties().stacksTo(64).rarity(Rarity.COMMON));
   }
}

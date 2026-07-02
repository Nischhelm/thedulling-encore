package net.mcreator.thedulling.item;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ShearsItem;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.level.block.state.BlockState;

public class ElderwoodShearsItem extends ShearsItem {
   public ElderwoodShearsItem() {
      super(new Properties().durability(476));
   }

   public int getEnchantmentValue() {
      return 20;
   }

   public float getDestroySpeed(ItemStack stack, BlockState blockstate) {
      return 20.0F;
   }
}

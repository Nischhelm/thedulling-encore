package net.mcreator.thedulling.item;

import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.world.food.FoodProperties.Builder;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.level.Level;

public class DarkAmbrosiaItem extends Item {
   public DarkAmbrosiaItem() {
      super(new Properties().stacksTo(64).rarity(Rarity.UNCOMMON).food(new Builder().nutrition(20).saturationMod(0.3F).meat().build()));
   }

   public int getUseDuration(ItemStack itemstack) {
      return 64;
   }

   public void appendHoverText(ItemStack itemstack, Level level, List<Component> list, TooltipFlag flag) {
      super.appendHoverText(itemstack, level, list, flag);
      list.add(Component.translatable("item.thedulling.dark_ambrosia.description_0"));
   }
}

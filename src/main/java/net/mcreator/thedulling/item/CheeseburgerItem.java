package net.mcreator.thedulling.item;

import java.util.List;
import net.mcreator.thedulling.procedures.CheeseburgerPlayerFinishesUsingItemProcedure;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.food.FoodProperties.Builder;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.level.Level;

public class CheeseburgerItem extends Item {
   public CheeseburgerItem() {
      super(new Properties().stacksTo(64).rarity(Rarity.EPIC).food(new Builder().nutrition(20).saturationMod(40.0F).meat().build()));
   }

   public void appendHoverText(ItemStack itemstack, Level level, List<Component> list, TooltipFlag flag) {
      super.appendHoverText(itemstack, level, list, flag);
      list.add(Component.translatable("item.thedulling.cheeseburger.description_0"));
   }

   public ItemStack finishUsingItem(ItemStack itemstack, Level world, LivingEntity entity) {
      ItemStack retval = super.finishUsingItem(itemstack, world, entity);
      double x = entity.getX();
      double y = entity.getY();
      double z = entity.getZ();
      CheeseburgerPlayerFinishesUsingItemProcedure.execute(world, x, y, z);
      return retval;
   }
}

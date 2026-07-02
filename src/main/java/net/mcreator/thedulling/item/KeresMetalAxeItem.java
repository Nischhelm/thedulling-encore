package net.mcreator.thedulling.item;

import java.util.List;
import net.mcreator.thedulling.init.ThedullingModItems;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;

public class KeresMetalAxeItem extends AxeItem {
   public KeresMetalAxeItem() {
      super(new Tier() {
         public int getUses() {
            return 250;
         }

         public float getSpeed() {
            return 11.0F;
         }

         public float getAttackDamageBonus() {
            return 11.0F;
         }

         public int getLevel() {
            return 4;
         }

         public int getEnchantmentValue() {
            return 20;
         }

         public Ingredient getRepairIngredient() {
            return Ingredient.of(new ItemStack[]{new ItemStack((ItemLike)ThedullingModItems.KER_METAL.get())});
         }
      }, 1.0F, -2.6F, new Properties());
   }

   public void appendHoverText(ItemStack itemstack, Level level, List<Component> list, TooltipFlag flag) {
      super.appendHoverText(itemstack, level, list, flag);
      list.add(Component.translatable("item.thedulling.keres_metal_axe.description_0"));
      list.add(Component.translatable("item.thedulling.keres_metal_axe.description_1"));
      list.add(Component.translatable("item.thedulling.keres_metal_axe.description_2"));
   }
}

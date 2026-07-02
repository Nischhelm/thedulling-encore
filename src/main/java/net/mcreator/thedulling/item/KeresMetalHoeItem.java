package net.mcreator.thedulling.item;

import java.util.List;
import net.mcreator.thedulling.init.ThedullingModItems;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.HoeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;

public class KeresMetalHoeItem extends HoeItem {
   public KeresMetalHoeItem() {
      super(new Tier() {
         public int getUses() {
            return 3182;
         }

         public float getSpeed() {
            return 6.0F;
         }

         public float getAttackDamageBonus() {
            return 0.0F;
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
      }, 0, -1.0F, new Properties());
   }

   public void appendHoverText(ItemStack itemstack, Level level, List<Component> list, TooltipFlag flag) {
      super.appendHoverText(itemstack, level, list, flag);
      list.add(Component.translatable("item.thedulling.keres_metal_hoe.description_0"));
      list.add(Component.translatable("item.thedulling.keres_metal_hoe.description_1"));
   }
}

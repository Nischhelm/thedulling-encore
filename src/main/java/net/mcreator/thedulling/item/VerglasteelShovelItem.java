package net.mcreator.thedulling.item;

import net.mcreator.thedulling.init.ThedullingModItems;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ShovelItem;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.ItemLike;

public class VerglasteelShovelItem extends ShovelItem {
   public VerglasteelShovelItem() {
      super(new Tier() {
         public int getUses() {
            return 2441;
         }

         public float getSpeed() {
            return 10.0F;
         }

         public float getAttackDamageBonus() {
            return 5.0F;
         }

         public int getLevel() {
            return 4;
         }

         public int getEnchantmentValue() {
            return 16;
         }

         public Ingredient getRepairIngredient() {
            return Ingredient.of(new ItemStack[]{new ItemStack((ItemLike)ThedullingModItems.VERGLASTEEL_INGOT.get())});
         }
      }, 1.0F, -3.0F, new Properties().fireResistant());
   }
}

package net.mcreator.thedulling.item;

import java.util.List;
import net.mcreator.thedulling.init.ThedullingModItems;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;

public class EssenceBladeItem extends SwordItem {
   public EssenceBladeItem() {
      super(new Tier() {
         public int getUses() {
            return 3126;
         }

         public float getSpeed() {
            return 4.0F;
         }

         public float getAttackDamageBonus() {
            return 4.5F;
         }

         public int getLevel() {
            return 0;
         }

         public int getEnchantmentValue() {
            return 20;
         }

         public Ingredient getRepairIngredient() {
            return Ingredient.of(new ItemStack[]{new ItemStack((ItemLike)ThedullingModItems.CHARGED_OLIVINE.get())});
         }
      }, 3, -2.5F, new Properties().fireResistant());
   }

   public void appendHoverText(ItemStack itemstack, Level level, List<Component> list, TooltipFlag flag) {
      super.appendHoverText(itemstack, level, list, flag);
      list.add(Component.translatable("item.thedulling.essence_blade.description_0"));
   }
}

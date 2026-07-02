package net.mcreator.thedulling.item;

import java.util.List;
import net.mcreator.thedulling.init.ThedullingModItems;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.PickaxeItem;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;

public class ShadowPickaxeItem extends PickaxeItem {
   public ShadowPickaxeItem() {
      super(new Tier() {
         public int getUses() {
            return 2731;
         }

         public float getSpeed() {
            return 11.0F;
         }

         public float getAttackDamageBonus() {
            return 4.5F;
         }

         public int getLevel() {
            return 4;
         }

         public int getEnchantmentValue() {
            return 32;
         }

         public Ingredient getRepairIngredient() {
            return Ingredient.of(new ItemStack[]{new ItemStack((ItemLike)ThedullingModItems.SHADOW_STEEL.get())});
         }
      }, 1, -2.8F, new Properties());
   }

   public void appendHoverText(ItemStack itemstack, Level level, List<Component> list, TooltipFlag flag) {
      super.appendHoverText(itemstack, level, list, flag);
      list.add(Component.translatable("item.thedulling.shadow_pickaxe.description_0"));
   }
}

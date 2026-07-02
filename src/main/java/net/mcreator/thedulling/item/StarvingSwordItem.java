package net.mcreator.thedulling.item;

import java.util.List;
import net.mcreator.thedulling.init.ThedullingModItems;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;

public class StarvingSwordItem extends SwordItem {
   public StarvingSwordItem() {
      super(new Tier() {
         public int getUses() {
            return 4224;
         }

         public float getSpeed() {
            return 4.0F;
         }

         public float getAttackDamageBonus() {
            return 11.0F;
         }

         public int getLevel() {
            return 0;
         }

         public int getEnchantmentValue() {
            return 2;
         }

         public Ingredient getRepairIngredient() {
            return Ingredient.of(new ItemStack[]{new ItemStack((ItemLike)ThedullingModItems.SACRED_BRONZE_INGOT.get())});
         }
      }, 3, -2.4F, new Properties().fireResistant());
   }

   public void appendHoverText(ItemStack itemstack, Level level, List<Component> list, TooltipFlag flag) {
      super.appendHoverText(itemstack, level, list, flag);
      list.add(Component.translatable("item.thedulling.starving_sword.description_0"));
   }

   public boolean onEntitySwing(ItemStack stack, LivingEntity entity) {
      if (!entity.level().isClientSide && entity instanceof Player player && !player.getAbilities().instabuild) {
         FoodData foodData = player.getFoodData();
         int current = foodData.getFoodLevel();
         int newLevel = Math.max(0, current - 2);
         foodData.setFoodLevel(newLevel);
      }

      return super.onEntitySwing(stack, entity);
   }
}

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
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

public class PlangentPickaxeItem extends PickaxeItem {
   private static final int BUILT_IN_EFFICIENCY = 2;
   private static final int BUILT_IN_FORTUNE = 2;

   public PlangentPickaxeItem() {
      super(new Tier() {
         public int getUses() {
            return 3900;
         }

         public float getSpeed() {
            return 13.0F;
         }

         public float getAttackDamageBonus() {
            return 3.0F;
         }

         public int getLevel() {
            return 4;
         }

         public int getEnchantmentValue() {
            return 24;
         }

         public Ingredient getRepairIngredient() {
            return Ingredient.of(new ItemStack[]{new ItemStack((ItemLike)ThedullingModItems.PLANGENT_SHARD.get())});
         }
      }, 1, -2.8F, new Properties());
   }

   public float getDestroySpeed(ItemStack stack, BlockState state) {
      float speed = super.getDestroySpeed(stack, state);
      if (speed > 1.0F) {
         int actualEff = EnchantmentHelper.getItemEnchantmentLevel(Enchantments.BLOCK_EFFICIENCY, stack);
         int boostedEff = actualEff + 2;
         float actualBonus = actualEff > 0 ? (float)(actualEff * actualEff + 1) : 0.0F;
         float boostedBonus = boostedEff > 0 ? (float)(boostedEff * boostedEff + 1) : 0.0F;
         speed += boostedBonus - actualBonus;
      }

      return speed;
   }

   public void appendHoverText(ItemStack itemstack, Level level, List<Component> list, TooltipFlag flag) {
      super.appendHoverText(itemstack, level, list, flag);
      list.add(Component.literal("+II Fortune, can stack above max."));
   }
}

package net.mcreator.thedulling.item;

import java.util.List;
import net.mcreator.thedulling.init.ThedullingModItems;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.PickaxeItem;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;

public class MorphingPickaxeItem extends PickaxeItem {
   public MorphingPickaxeItem() {
      super(new Tier() {
         public int getUses() {
            return 3000;
         }

         public float getSpeed() {
            return 10.0F;
         }

         public float getAttackDamageBonus() {
            return 4.0F;
         }

         public int getLevel() {
            return 4;
         }

         public int getEnchantmentValue() {
            return 20;
         }

         public Ingredient getRepairIngredient() {
            return Ingredient.of(new ItemStack[]{new ItemStack((ItemLike)ThedullingModItems.RAW_ENTROPITE.get())});
         }
      }, 1, -2.8F, new Properties().fireResistant());
   }

   public void appendHoverText(ItemStack itemstack, Level level, List<Component> list, TooltipFlag flag) {
      super.appendHoverText(itemstack, level, list, flag);
      list.add(Component.translatable("item.thedulling.morphing_pickaxe.description_0"));
   }

   public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
      if (hand != InteractionHand.MAIN_HAND) {
         return super.use(level, player, hand);
      } else {
         ItemStack currentStack = player.getItemInHand(hand);
         if (!level.isClientSide) {
            ItemStack newStack = new ItemStack((ItemLike)ThedullingModItems.MORPHING_SHOVEL.get());
            if (currentStack.hasTag()) {
               newStack.setTag(currentStack.getTag().copy());
            }

            newStack.setDamageValue(currentStack.getDamageValue());
            player.setItemInHand(hand, newStack);
         }

         return InteractionResultHolder.sidedSuccess(player.getItemInHand(hand), level.isClientSide());
      }
   }
}

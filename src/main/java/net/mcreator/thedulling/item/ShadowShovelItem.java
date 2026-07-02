package net.mcreator.thedulling.item;

import java.util.List;
import net.mcreator.thedulling.init.ThedullingModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ShovelItem;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

public class ShadowShovelItem extends ShovelItem {
   public ShadowShovelItem() {
      super(new Tier() {
         public int getUses() {
            return 2731;
         }

         public float getSpeed() {
            return 11.0F;
         }

         public float getAttackDamageBonus() {
            return 3.0F;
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
      }, 1.0F, -2.8F, new Properties());
   }

   public boolean onBlockStartBreak(ItemStack stack, BlockPos pos, Player player) {
      Level level = player.level();
      if (level.isClientSide) {
         return false;
      } else {
         BlockState state = level.getBlockState(pos);
         if (!state.is(Blocks.POWDER_SNOW)) {
            return false;
         } else {
            int y = pos.getY();

            for (int dx = -1; dx <= 1; dx++) {
               for (int dz = -1; dz <= 1; dz++) {
                  if (dx != 0 || dz != 0) {
                     BlockPos p = new BlockPos(pos.getX() + dx, y, pos.getZ() + dz);
                     BlockState s = level.getBlockState(p);
                     if (s.is(Blocks.POWDER_SNOW)) {
                        level.destroyBlock(p, true, player);
                     }
                  }
               }
            }

            return false;
         }
      }
   }

   public void appendHoverText(ItemStack itemstack, Level level, List<Component> list, TooltipFlag flag) {
      super.appendHoverText(itemstack, level, list, flag);
      list.add(Component.translatable("item.thedulling.shadow_shovel.description_0"));
   }
}

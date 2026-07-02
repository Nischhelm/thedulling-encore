package net.mcreator.thedulling.item;

import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public class RodOfWoodeningItem extends Item {
   public RodOfWoodeningItem() {
      super(new Properties().stacksTo(64).rarity(Rarity.COMMON));
   }

   public void appendHoverText(ItemStack itemstack, Level level, List<Component> list, TooltipFlag flag) {
      super.appendHoverText(itemstack, level, list, flag);
      list.add(Component.literal("Occasionally generates birch logs while in your inventory. Stacks with multiples."));
   }

   public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
      super.inventoryTick(stack, level, entity, slot, selected);
      if (!level.isClientSide) {
         if (entity instanceof Player player) {
            int count = stack.getCount();
            if (count > 0) {
               float BASE_TICKS = 3600.0F;
               float chance = (float)count / 3600.0F;
               RandomSource rng = player.getRandom();
               if (rng.nextFloat() < chance) {
                  ItemStack log = new ItemStack(Items.BIRCH_LOG, 1);
                  boolean added = player.getInventory().add(log);
                  if (!added) {
                     Vec3 pos = player.position().add(0.0, 0.5, 0.0);
                     level.addFreshEntity(new ItemEntity(level, pos.x, pos.y, pos.z, log));
                  }
               }
            }
         }
      }
   }
}

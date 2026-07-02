package net.mcreator.thedulling.item;

import java.util.List;
import net.mcreator.thedulling.block.HeartOfTheDullingPortalBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

public class HeartOfTheDullingItem extends Item {
   public HeartOfTheDullingItem() {
      super(new Properties().rarity(Rarity.UNCOMMON).durability(64));
   }

   public void appendHoverText(ItemStack itemstack, Level level, List<Component> list, TooltipFlag flag) {
      super.appendHoverText(itemstack, level, list, flag);
      list.add(Component.translatable("item.thedulling.heart_of_the_dulling.description_0"));
   }

   public InteractionResult useOn(UseOnContext context) {
      Player entity = context.getPlayer();
      BlockPos pos = context.getClickedPos().relative(context.getClickedFace());
      ItemStack itemstack = context.getItemInHand();
      Level world = context.getLevel();
      if (!entity.mayUseItemAt(pos, context.getClickedFace(), itemstack)) {
         return InteractionResult.FAIL;
      } else {
         int x = pos.getX();
         int y = pos.getY();
         int z = pos.getZ();
         boolean success = false;
         if (world.isEmptyBlock(pos)) {
            HeartOfTheDullingPortalBlock.portalSpawn(world, pos);
            itemstack.hurtAndBreak(1, entity, c -> c.broadcastBreakEvent(context.getHand()));
            success = true;
         }

         return success ? InteractionResult.SUCCESS : InteractionResult.FAIL;
      }
   }
}

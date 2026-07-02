package net.mcreator.thedulling.item;

import java.util.ArrayDeque;
import java.util.List;
import net.mcreator.thedulling.init.ThedullingModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

public class DimensionalRectifierItem extends Item {
   public DimensionalRectifierItem() {
      super(new Properties().stacksTo(1).rarity(Rarity.UNCOMMON));
   }

   public void appendHoverText(ItemStack itemstack, Level level, List<Component> list, TooltipFlag flag) {
      super.appendHoverText(itemstack, level, list, flag);
      list.add(Component.translatable("item.thedulling.dimensional_rectifier.description_0"));
   }

   public InteractionResult useOn(UseOnContext ctx) {
      Level level = ctx.getLevel();
      BlockPos clickedPos = ctx.getClickedPos();
      Player player = ctx.getPlayer();
      InteractionHand hand = ctx.getHand();
      if (level instanceof ServerLevel serverLevel) {
         if (serverLevel.getBlockState(clickedPos).getBlock() != ThedullingModBlocks.HEART_OF_THE_DULLING_PORTAL.get()) {
            return InteractionResult.PASS;
         } else {
            int removed = breakConnectedDullingPortal(serverLevel, clickedPos, 65536);
            if (player != null) {
               player.getCooldowns().addCooldown(this, 10);
            }

            return InteractionResult.CONSUME;
         }
      } else {
         return InteractionResult.SUCCESS;
      }
   }

   private static int breakConnectedDullingPortal(ServerLevel level, BlockPos start, int limit) {
      ArrayDeque<BlockPos> q = new ArrayDeque<>();
      q.add(start);
      int removed = 0;
      int seen = 0;

      while (!q.isEmpty()) {
         BlockPos p = q.poll();
         if (seen++ > limit) {
            break;
         }

         if (level.getBlockState(p).getBlock() == ThedullingModBlocks.HEART_OF_THE_DULLING_PORTAL.get()) {
            level.removeBlock(p, false);
            removed++;
            q.add(p.north());
            q.add(p.south());
            q.add(p.east());
            q.add(p.west());
            q.add(p.above());
            q.add(p.below());
         }
      }

      return removed;
   }
}

package net.mcreator.thedulling.item;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.mcreator.thedulling.init.ThedullingModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public class PlangentAxeItem extends AxeItem {
   private static final int MAX_BREAK = 64;
   private static final int NATURAL_LEAF_SCAN = 6;

   public PlangentAxeItem() {
      super(new Tier() {
         public int getUses() {
            return 3900;
         }

         public float getSpeed() {
            return 12.0F;
         }

         public float getAttackDamageBonus() {
            return 10.0F;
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
      }, 1.0F, -2.7F, new Properties());
   }

   public boolean onBlockStartBreak(ItemStack stack, BlockPos pos, Player player) {
      Level level = player.level();
      if (level.isClientSide) {
         return false;
      } else {
         ServerLevel sl = (ServerLevel)level;
         BlockState startState = sl.getBlockState(pos);
         if (!isLogOrWood(startState) && !isLeaf(startState)) {
            return false;
         } else {
            boolean naturalStart;
            if (isLeaf(startState)) {
               naturalStart = isNaturalLeaf(startState);
            } else {
               naturalStart = hasNaturalLeafNearby(sl, pos, 6);
            }

            if (!naturalStart) {
               return false;
            } else {
               Set<BlockPos> visited = new HashSet<>();
               ArrayDeque<BlockPos> queue = new ArrayDeque<>();
               queue.add(pos);
               visited.add(pos);
               int broken = 0;

               while (!queue.isEmpty() && broken < 64) {
                  BlockPos cur = queue.pollFirst();
                  BlockState state = sl.getBlockState(cur);
                  if (isBreakableTreeBlock(sl, cur, state)) {
                     if (sl.destroyBlock(cur, true, player)) {
                        broken++;
                        if (cur != pos) {
                           stack.hurtAndBreak(1, player, p -> p.broadcastBreakEvent(InteractionHand.MAIN_HAND));
                        }
                     }

                     for (Direction dir : Direction.values()) {
                        BlockPos np = cur.relative(dir);
                        if (!visited.contains(np)) {
                           BlockState ns = sl.getBlockState(np);
                           if (isLogOrWood(ns) || isNaturalLeaf(ns)) {
                              visited.add(np);
                              queue.add(np);
                           }
                        }
                     }
                  }
               }

               return broken > 0;
            }
         }
      }
   }

   private static boolean isLogOrWood(BlockState state) {
      return state.is(BlockTags.LOGS);
   }

   private static boolean isLeaf(BlockState state) {
      return state.is(BlockTags.LEAVES);
   }

   private static boolean isNaturalLeaf(BlockState state) {
      return isLeaf(state) && state.hasProperty(LeavesBlock.PERSISTENT) && !(Boolean)state.getValue(LeavesBlock.PERSISTENT);
   }

   private static boolean isBreakableTreeBlock(Level level, BlockPos pos, BlockState state) {
      BlockEntity be = level.getBlockEntity(pos);
      if (be != null) {
         return false;
      } else {
         return isLogOrWood(state) ? true : isNaturalLeaf(state);
      }
   }

   private static boolean hasNaturalLeafNearby(Level level, BlockPos center, int radius) {
      MutableBlockPos mp = new MutableBlockPos();
      int r = radius;

      for (int dx = -radius; dx <= r; dx++) {
         for (int dy = -r; dy <= r; dy++) {
            for (int dz = -r; dz <= r; dz++) {
               mp.set(center.getX() + dx, center.getY() + dy, center.getZ() + dz);
               BlockState s = level.getBlockState(mp);
               if (isNaturalLeaf(s)) {
                  return true;
               }
            }
         }
      }

      return false;
   }

   public void appendHoverText(ItemStack itemstack, Level level, List<Component> list, TooltipFlag flag) {
      super.appendHoverText(itemstack, level, list, flag);
      list.add(Component.translatable("item.thedulling.plangent_axe.description_0"));
   }
}

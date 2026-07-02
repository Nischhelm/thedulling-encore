package net.mcreator.thedulling.item;

import java.util.List;
import net.mcreator.thedulling.init.ThedullingModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.HoeItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.NetherWartBlock;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.IntegerProperty;

public class PlangentHoeItem extends HoeItem {
   public PlangentHoeItem() {
      super(new Tier() {
         public int getUses() {
            return 3900;
         }

         public float getSpeed() {
            return 13.0F;
         }

         public float getAttackDamageBonus() {
            return 0.0F;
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
      }, 0, -1.0F, new Properties());
   }

   public InteractionResult useOn(UseOnContext ctx) {
      Level level = ctx.getLevel();
      BlockPos clicked = ctx.getClickedPos();
      Player player = ctx.getPlayer();
      if (player == null) {
         return InteractionResult.PASS;
      } else if (ctx.getClickedFace() != Direction.UP) {
         return InteractionResult.PASS;
      } else {
         int tilled = 0;

         for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
               BlockPos pos = clicked.offset(dx, 0, dz);
               if (this.tillOne(level, pos)) {
                  tilled++;
                  if (!player.isCreative()) {
                     ctx.getItemInHand().hurtAndBreak(1, player, p -> p.broadcastBreakEvent(ctx.getHand()));
                  }
               }
            }
         }

         if (tilled > 0) {
            level.playSound(player, clicked, SoundEvents.HOE_TILL, SoundSource.PLAYERS, 1.0F, 1.0F);
            return InteractionResult.sidedSuccess(level.isClientSide);
         } else {
            return InteractionResult.PASS;
         }
      }
   }

   private boolean tillOne(Level level, BlockPos pos) {
      BlockState state = level.getBlockState(pos);
      BlockPos abovePos = pos.above();
      BlockState above = level.getBlockState(abovePos);
      boolean spaceAbove = level.isEmptyBlock(abovePos) || above.getBlock() instanceof SnowLayerBlock || above.getBlock() instanceof BushBlock;
      if (!spaceAbove) {
         return false;
      } else if (state.is(Blocks.COARSE_DIRT)) {
         if (!level.isClientSide) {
            level.setBlock(pos, Blocks.DIRT.defaultBlockState(), 11);
         }

         return true;
      } else {
         boolean isTillable = state.is(Blocks.GRASS_BLOCK)
            || state.is(Blocks.DIRT)
            || state.is(Blocks.DIRT_PATH)
            || state.is(Blocks.ROOTED_DIRT)
            || state.is(BlockTags.DIRT);
         if (!isTillable) {
            return false;
         } else {
            if (!level.isClientSide) {
               BlockState farmland = (BlockState)Blocks.FARMLAND.defaultBlockState().setValue(FarmBlock.MOISTURE, 7);
               level.setBlock(pos, farmland, 11);
            }

            return true;
         }
      }
   }

   public boolean onBlockStartBreak(ItemStack stack, BlockPos pos, Player player) {
      Level level = player.level();
      if (level.isClientSide) {
         return false;
      } else {
         BlockState state = level.getBlockState(pos);
         Block block = state.getBlock();
         if (!level.getBlockState(pos.below()).is(Blocks.FARMLAND)) {
            return false;
         } else if (block instanceof CropBlock crop) {
            if (!crop.isMaxAge(state)) {
               return false;
            } else {
               ItemStack seedStack = crop.getCloneItemStack(level, pos, state);
               if (seedStack.isEmpty()) {
                  return false;
               } else if (!this.consumeOneSeed(player, seedStack.getItem())) {
                  return false;
               } else {
                  Block.dropResources(state, level, pos, null, player, stack);
                  BlockState replanted = crop.getStateForAge(0);
                  level.setBlock(pos, replanted, 11);
                  stack.hurtAndBreak(1, player, p -> p.broadcastBreakEvent(player.getUsedItemHand()));
                  level.playSound(null, pos, SoundEvents.CROP_PLANTED, SoundSource.PLAYERS, 0.8F, 1.0F);
                  return true;
               }
            }
         } else if (block instanceof NetherWartBlock) {
            IntegerProperty AGE = NetherWartBlock.AGE;
            int max = 3;
            int age = (Integer)state.getValue(AGE);
            if (age < max) {
               return false;
            } else if (!this.consumeOneSeed(player, Items.NETHER_WART)) {
               return false;
            } else {
               Block.dropResources(state, level, pos, null, player, stack);
               level.setBlock(pos, (BlockState)Blocks.NETHER_WART.defaultBlockState().setValue(AGE, 0), 11);
               stack.hurtAndBreak(1, player, p -> p.broadcastBreakEvent(player.getUsedItemHand()));
               level.playSound(null, pos, SoundEvents.CROP_PLANTED, SoundSource.PLAYERS, 0.8F, 1.0F);
               return true;
            }
         } else {
            return false;
         }
      }
   }

   private boolean consumeOneSeed(Player player, Item seedItem) {
      Inventory inv = player.getInventory();

      for (int i = 0; i < inv.getContainerSize(); i++) {
         ItemStack st = inv.getItem(i);
         if (!st.isEmpty() && st.getItem() == seedItem) {
            st.shrink(1);
            return true;
         }
      }

      return false;
   }

   public void appendHoverText(ItemStack itemstack, Level level, List<Component> list, TooltipFlag flag) {
      super.appendHoverText(itemstack, level, list, flag);
      list.add(Component.translatable("item.thedulling.plangent_hoe.description_0"));
   }
}

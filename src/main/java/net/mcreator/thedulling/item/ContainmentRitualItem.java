package net.mcreator.thedulling.item;

import java.util.List;
import net.mcreator.thedulling.block.RitualCoreBlock;
import net.mcreator.thedulling.entity.DullchestEntity;
import net.mcreator.thedulling.init.ThedullingModBlocks;
import net.mcreator.thedulling.init.ThedullingModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

public class ContainmentRitualItem extends Item {
   public ContainmentRitualItem() {
      super(new Properties().stacksTo(16).rarity(Rarity.UNCOMMON));
   }

   public void appendHoverText(ItemStack itemstack, Level level, List<Component> list, TooltipFlag flag) {
      super.appendHoverText(itemstack, level, list, flag);
      list.add(Component.translatable("item.thedulling.containment_ritual.description_0"));
   }

   public InteractionResult useOn(UseOnContext ctx) {
      Level level = ctx.getLevel();
      if (level.isClientSide) {
         return InteractionResult.SUCCESS;
      } else if (level instanceof ServerLevel sl) {
         Player player = ctx.getPlayer();
         if (player == null) {
            return InteractionResult.PASS;
         } else {
            BlockPos corePos = ctx.getClickedPos();
            BlockState coreState = level.getBlockState(corePos);
            if (!(coreState.getBlock() instanceof RitualCoreBlock)) {
               return InteractionResult.PASS;
            } else if (coreState.hasProperty(RitualCoreBlock.RITUALREADY) && (Boolean)coreState.getValue(RitualCoreBlock.RITUALREADY)) {
               BlockPos sacrificePos = corePos.above();
               BlockState sacrificeState = level.getBlockState(sacrificePos);
               if (!sacrificeState.is((Block)ThedullingModBlocks.CONTAINMENT_SACRIFICE.get())) {
                  return InteractionResult.PASS;
               } else {
                  ItemStack ritualStack = ctx.getItemInHand();
                  if (!player.getAbilities().instabuild) {
                     ritualStack.shrink(1);
                  }

                  level.destroyBlock(sacrificePos, false);
                  BlockPos spawnPos = corePos.above();
                  DullchestEntity mob = (DullchestEntity)((EntityType)ThedullingModEntities.DULLCHEST.get()).create(sl);
                  if (mob != null) {
                     mob.moveTo((double)spawnPos.getX() + 0.5, (double)spawnPos.getY(), (double)spawnPos.getZ() + 0.5, sl.random.nextFloat() * 360.0F, 0.0F);
                     mob.finalizeSpawn(sl, sl.getCurrentDifficultyAt(spawnPos), MobSpawnType.TRIGGERED, null, null);
                     sl.addFreshEntity(mob);
                  }

                  return InteractionResult.CONSUME;
               }
            } else {
               return InteractionResult.PASS;
            }
         }
      } else {
         return InteractionResult.PASS;
      }
   }
}

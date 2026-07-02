package net.mcreator.thedulling.item;

import java.util.List;
import net.mcreator.thedulling.block.RitualCoreBlock;
import net.mcreator.thedulling.init.ThedullingModBlocks;
import net.mcreator.thedulling.init.ThedullingModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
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

public class DivineRitualItem extends Item {
   public DivineRitualItem() {
      super(new Properties().stacksTo(16).rarity(Rarity.EPIC));
   }

   public void appendHoverText(ItemStack itemstack, Level level, List<Component> list, TooltipFlag flag) {
      super.appendHoverText(itemstack, level, list, flag);
      list.add(Component.translatable("item.thedulling.divine_ritual.description_0"));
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
               if (!sacrificeState.is((Block)ThedullingModBlocks.DIVINE_SACRIFICE.get())) {
                  return InteractionResult.PASS;
               } else {
                  ItemStack stack = ctx.getItemInHand();
                  if (!player.getAbilities().instabuild) {
                     stack.shrink(1);
                  }

                  level.destroyBlock(sacrificePos, false);
                  LightningBolt bolt = (LightningBolt)EntityType.LIGHTNING_BOLT.create(sl);
                  if (bolt != null) {
                     bolt.moveTo((double)corePos.getX() + 0.5, (double)corePos.getY() + 1.0, (double)corePos.getZ() + 0.5);
                     sl.addFreshEntity(bolt);
                  }

                  sl.playSound(
                     null,
                     (double)corePos.getX() + 0.5,
                     (double)corePos.getY() + 0.5,
                     (double)corePos.getZ() + 0.5,
                     SoundEvents.WITHER_SPAWN,
                     SoundSource.HOSTILE,
                     2.0F,
                     0.2F
                  );
                  Entity divineVoid = ((EntityType)ThedullingModEntities.DIVINE_VOID.get()).create(sl);
                  if (divineVoid != null) {
                     divineVoid.moveTo(
                        (double)sacrificePos.getX() + 0.5,
                        (double)sacrificePos.getY(),
                        (double)sacrificePos.getZ() + 0.5,
                        sl.getRandom().nextFloat() * 360.0F,
                        0.0F
                     );
                     sl.addFreshEntity(divineVoid);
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
